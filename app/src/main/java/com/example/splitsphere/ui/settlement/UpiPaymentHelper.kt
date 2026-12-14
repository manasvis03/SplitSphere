package com.example.splitsphere.ui.settlement

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.util.Locale

data class UpiAppInfo(
    val id: String,
    val name: String,
    val packageName: String?,
    val isInstalled: Boolean
)

object UpiPaymentHelper {

    val KNOWN_UPI_APPS = listOf(
        UpiAppInfo("phonepe", "PhonePe", "com.phonepe.app", false),
        UpiAppInfo("gpay", "Google Pay", "com.google.android.apps.nfc.phone", false),
        UpiAppInfo("paytm", "PayTM", "net.one97.paytm", false),
        UpiAppInfo("bhim", "BHIM", "in.org.npci.upiapp", false),
        UpiAppInfo("other", "Other UPI App", null, true)
    )

    fun buildUpiUri(
        payeeUpiId: String,
        payeeName: String,
        amount: Double,
        notes: String = "SplitSphere Settlement",
        currency: String = "INR"
    ): Uri {
        val cleanUpiId = payeeUpiId.trim()
        val cleanName = payeeName.trim().ifEmpty { "Payee" }
        val formattedAmount = String.format(Locale.US, "%.2f", amount)
        val cleanNotes = notes.trim().ifEmpty { "SplitSphere Settlement" }

        val uriString = "upi://pay" +
                "?pa=${Uri.encode(cleanUpiId)}" +
                "&pn=${Uri.encode(cleanName)}" +
                "&am=${Uri.encode(formattedAmount)}" +
                "&cu=${Uri.encode(currency)}" +
                "&tn=${Uri.encode(cleanNotes)}"

        return Uri.parse(uriString)
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun getUpiAppsStatus(context: Context): List<UpiAppInfo> {
        return KNOWN_UPI_APPS.map { app ->
            if (app.packageName != null) {
                app.copy(isInstalled = isPackageInstalled(context, app.packageName))
            } else {
                app.copy(isInstalled = true)
            }
        }
    }

    fun createUpiIntent(
        payeeUpiId: String,
        payeeName: String,
        amount: Double,
        notes: String = "SplitSphere Settlement",
        packageName: String? = null
    ): Intent {
        val uri = buildUpiUri(
            payeeUpiId = payeeUpiId,
            payeeName = payeeName,
            amount = amount,
            notes = notes
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        if (!packageName.isNullOrBlank()) {
            intent.setPackage(packageName)
        }
        return intent
    }

    fun launchUpiPayment(
        context: Context,
        payeeUpiId: String,
        payeeName: String,
        amount: Double,
        notes: String = "SplitSphere Settlement",
        packageName: String? = null
    ): Result<Unit> {
        return runCatching {
            val intent = createUpiIntent(payeeUpiId, payeeName, amount, notes, packageName)
            try {
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                // If specific package failed, attempt fallback to generic UPI handler
                if (packageName != null) {
                    val fallbackIntent = createUpiIntent(payeeUpiId, payeeName, amount, notes, packageName = null)
                    context.startActivity(fallbackIntent)
                } else {
                    throw e
                }
            }
        }
    }
}
