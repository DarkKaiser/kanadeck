package com.darkkaiser.kanadeck.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.RoomDatabase
import com.darkkaiser.kanadeck.data.local.db.KanaDeckDatabase
import com.darkkaiser.kanadeck.data.local.db.KanaProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.kanaDeckDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kanadeck_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): KanaDeckDatabase = Room.databaseBuilder(
        context,
        KanaDeckDatabase::class.java,
        "kanadeck.db"
    )
        .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
        .build()

    @Provides
    @Singleton
    fun provideKanaProgressDao(database: KanaDeckDatabase): KanaProgressDao =
        database.kanaProgressDao()

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> = context.kanaDeckDataStore
}
