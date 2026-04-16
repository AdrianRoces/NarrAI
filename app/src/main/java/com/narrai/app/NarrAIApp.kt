package com.narrai.app

import android.app.Application
import androidx.room.Room
import com.narrai.app.data.local.db.JournalEntryDao
import com.narrai.app.data.local.db.NarrAIDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@HiltAndroidApp
class NarrAIApp : Application()

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(app: Application): NarrAIDatabase =
        Room.databaseBuilder(app, NarrAIDatabase::class.java, "narrai_db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    @Singleton
    fun provideDao(db: NarrAIDatabase): JournalEntryDao = db.journalEntryDao()

    // ThemeManager removed - not needed
}