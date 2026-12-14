package com.example.splitsphere.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.splitsphere.data.local.converters.Converters
import com.example.splitsphere.data.local.dao.ExpenseDao
import com.example.splitsphere.data.local.dao.ExpenseItemDao
import com.example.splitsphere.data.local.dao.ExpenseSplitDao
import com.example.splitsphere.data.local.dao.GroupDao
import com.example.splitsphere.data.local.dao.MemberDao
import com.example.splitsphere.data.local.dao.SettlementDao
import com.example.splitsphere.data.local.entity.Expense
import com.example.splitsphere.data.local.entity.ExpenseItem
import com.example.splitsphere.data.local.entity.ExpenseSplit
import com.example.splitsphere.data.local.entity.Group
import com.example.splitsphere.data.local.entity.Member
import com.example.splitsphere.data.local.entity.Settlement

@Database(
    entities = [
        Group::class,
        Member::class,
        Expense::class,
        ExpenseSplit::class,
        ExpenseItem::class,
        Settlement::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SplitSphereDatabase : RoomDatabase() {
    abstract fun groupDao(): GroupDao
    abstract fun memberDao(): MemberDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseSplitDao(): ExpenseSplitDao
    abstract fun expenseItemDao(): ExpenseItemDao
    abstract fun settlementDao(): SettlementDao

    companion object {
        @Volatile
        private var INSTANCE: SplitSphereDatabase? = null

        fun getDatabase(context: Context): SplitSphereDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SplitSphereDatabase::class.java,
                    "splitsphere_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
