package com.jfeng2048.memorandum.di

import com.jfeng2048.memorandum.data.repository.LocalEntryPhotos
import com.jfeng2048.memorandum.data.local.prefs.AppPreferences
import com.jfeng2048.memorandum.data.repository.RemoteAnswers
import com.jfeng2048.memorandum.data.repository.LocalJournal
import com.jfeng2048.memorandum.data.repository.LocalMedia
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import com.jfeng2048.memorandum.domain.repository.Journal
import com.jfeng2048.memorandum.domain.repository.AnswerRepository
import com.jfeng2048.memorandum.domain.repository.ReadingSettings
import com.jfeng2048.memorandum.data.backup.LocalBackups
import com.jfeng2048.memorandum.domain.repository.BackupRepository
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import com.jfeng2048.memorandum.data.local.prefs.FloatingSettingsImpl
import com.jfeng2048.memorandum.data.repository.PersonRepositoryImpl
import com.jfeng2048.memorandum.domain.repository.FloatingSettings
import com.jfeng2048.memorandum.domain.repository.PersonRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindEntryMedia(impl: LocalMedia): EntryMedia

    @Binds
    abstract fun bindJournal(impl: LocalJournal): Journal

    @Binds
    abstract fun bindAnswers(impl: RemoteAnswers): AnswerRepository

    @Binds
    abstract fun bindReadingSettings(impl: AppPreferences): ReadingSettings

    @Binds
    @Singleton
    abstract fun bindBackups(impl: LocalBackups): BackupRepository
    @Binds
    abstract fun bindPhotos(impl: LocalEntryPhotos): EntryPhotos

    @Binds
    @Singleton
    abstract fun bindPersonRepository(impl: PersonRepositoryImpl): PersonRepository

    @Binds
    @Singleton
    abstract fun bindFloatingSettings(impl: FloatingSettingsImpl): FloatingSettings
}
