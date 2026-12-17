package com.devzakaria.dharerhisab.di

import android.content.Context
import androidx.room.Room
import com.devzakaria.dharerhisab.data.backup.DocumentIO
import com.devzakaria.dharerhisab.data.backup.DocumentStore
import com.devzakaria.dharerhisab.data.db.DharerHisabDatabase
import com.devzakaria.dharerhisab.data.repository.RoomLedgerRepository
import com.devzakaria.dharerhisab.data.repository.RoomPersonRepository
import com.devzakaria.dharerhisab.data.repository.RoomReminderRepository
import com.devzakaria.dharerhisab.domain.ledger.SystemTimeProvider
import com.devzakaria.dharerhisab.reminders.ReminderSchedule
import com.devzakaria.dharerhisab.reminders.ReminderScheduler
import com.devzakaria.dharerhisab.domain.ledger.TimeProvider
import com.devzakaria.dharerhisab.domain.repository.LedgerRepository
import com.devzakaria.dharerhisab.domain.repository.PersonRepository
import com.devzakaria.dharerhisab.domain.repository.ReminderRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // No fallbackToDestructiveMigration(): a missing migration must fail loudly, never wipe records.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): DharerHisabDatabase =
        Room.databaseBuilder(context, DharerHisabDatabase::class.java, DharerHisabDatabase.NAME)
            .addMigrations(*DharerHisabDatabase.MIGRATIONS)
            .build()

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindPersonRepository(impl: RoomPersonRepository): PersonRepository

    @Binds
    abstract fun bindLedgerRepository(impl: RoomLedgerRepository): LedgerRepository

    @Binds
    abstract fun bindReminderRepository(impl: RoomReminderRepository): ReminderRepository

    @Binds
    abstract fun bindReminderSchedule(impl: ReminderScheduler): ReminderSchedule

    @Binds
    abstract fun bindDocumentStore(impl: DocumentIO): DocumentStore
}
