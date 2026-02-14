package dev.spikeysanju.expensetracker.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.spikeysanju.expensetracker.data.local.AppDatabase
import dev.spikeysanju.expensetracker.data.local.BillDao
import dev.spikeysanju.expensetracker.data.local.BudgetDao
import dev.spikeysanju.expensetracker.data.local.RecurringTransactionDao
import dev.spikeysanju.expensetracker.data.local.SavedSearchDao
import dev.spikeysanju.expensetracker.data.local.TransactionDao
import dev.spikeysanju.expensetracker.data.local.TransactionItemDao
import dev.spikeysanju.expensetracker.data.local.UserDao
import dev.spikeysanju.expensetracker.data.local.WalletDao
import dev.spikeysanju.expensetracker.data.local.datastore.UIModeDataStore
import dev.spikeysanju.expensetracker.data.local.datastore.UIModeImpl
import dev.spikeysanju.expensetracker.services.exportcsv.ExportCsvService
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
object AppModule {

    @Singleton
    @Provides
    fun providePreferenceManager(@ApplicationContext context: Context): UIModeImpl {
        return UIModeDataStore(context)
    }

    @Singleton
    @Provides
    fun provideNoteDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "transaction.db")
            .addMigrations(AppDatabase.MIGRATION_4_5)
            .build()
    }

    @Singleton
    @Provides
    fun provideTransactionDao(db: AppDatabase): TransactionDao {
        return db.getTransactionDao()
    }

    @Singleton
    @Provides
    fun provideTransactionItemDao(db: AppDatabase): TransactionItemDao {
        return db.getTransactionItemDao()
    }

    @Singleton
    @Provides
    fun provideUserDao(db: AppDatabase): UserDao {
        return db.getUserDao()
    }

    @Singleton
    @Provides
    fun provideWalletDao(db: AppDatabase): WalletDao {
        return db.getWalletDao()
    }

    @Singleton
    @Provides
    fun provideBudgetDao(db: AppDatabase): BudgetDao {
        return db.getBudgetDao()
    }

    @Singleton
    @Provides
    fun provideRecurringDao(db: AppDatabase): RecurringTransactionDao {
        return db.getRecurringTransactionDao()
    }

    @Singleton
    @Provides
    fun provideBillDao(db: AppDatabase): BillDao {
        return db.getBillDao()
    }

    @Singleton
    @Provides
    fun provideSavedSearchDao(db: AppDatabase): SavedSearchDao {
        return db.getSavedSearchDao()
    }

    @Singleton
    @Provides
    fun provideExportCSV(@ApplicationContext context: Context): ExportCsvService {
        return ExportCsvService(appContext = context)
    }

    @Singleton
    @Provides
    fun provideUserPreferences(@ApplicationContext context: Context): dev.spikeysanju.expensetracker.data.local.datastore.UserPreferences {
        return dev.spikeysanju.expensetracker.data.local.datastore.UserPreferences(context)
    }
}
