package com.example.splitsphere.di

import android.content.Context
import com.example.splitsphere.data.local.SplitSphereDatabase
import com.example.splitsphere.data.local.UserSessionManager
import com.example.splitsphere.data.repository.SplitSphereRepository
import com.example.splitsphere.data.repository.SplitSphereRepositoryImpl
import com.example.splitsphere.domain.receipt.ReceiptScannerService
import com.example.splitsphere.domain.receipt.ReceiptScannerServiceImpl

interface AppContainer {
    val repository: SplitSphereRepository
    val receiptScannerService: ReceiptScannerService
    val userSessionManager: UserSessionManager
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val repository: SplitSphereRepository by lazy {
        val database = SplitSphereDatabase.getDatabase(context)
        SplitSphereRepositoryImpl(database)
    }

    override val receiptScannerService: ReceiptScannerService by lazy {
        ReceiptScannerServiceImpl()
    }

    override val userSessionManager: UserSessionManager by lazy {
        UserSessionManager(context)
    }
}
