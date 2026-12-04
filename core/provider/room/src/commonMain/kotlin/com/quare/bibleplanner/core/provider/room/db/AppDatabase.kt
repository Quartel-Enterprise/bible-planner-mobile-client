package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.quare.bibleplanner.core.provider.room.converter.BibleVersionDownloadStatusConverter
import com.quare.bibleplanner.core.provider.room.dao.AnnotatedVersionDao
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.dao.BookDao
import com.quare.bibleplanner.core.provider.room.dao.ChapterDao
import com.quare.bibleplanner.core.provider.room.dao.ChapterStudyDao
import com.quare.bibleplanner.core.provider.room.dao.ChatDao
import com.quare.bibleplanner.core.provider.room.dao.ChatDraftDao
import com.quare.bibleplanner.core.provider.room.dao.DayDao
import com.quare.bibleplanner.core.provider.room.dao.DayStudyDao
import com.quare.bibleplanner.core.provider.room.dao.HighlightPaletteColorDao
import com.quare.bibleplanner.core.provider.room.dao.ProfileDao
import com.quare.bibleplanner.core.provider.room.dao.ReleaseNotesDao
import com.quare.bibleplanner.core.provider.room.dao.SavedVerseDao
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceDao
import com.quare.bibleplanner.core.provider.room.dao.UserDeviceDao
import com.quare.bibleplanner.core.provider.room.dao.VerseDao
import com.quare.bibleplanner.core.provider.room.dao.VerseHighlightDao
import com.quare.bibleplanner.core.provider.room.dao.VerseNoteDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterStudyCrossReferenceEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterStudyEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterStudyNameEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterStudyOutlineSectionEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterStudyQuestionEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatConversationEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatDraftEntity
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.core.provider.room.entity.DayEntity
import com.quare.bibleplanner.core.provider.room.entity.DayStudyChapterSummaryEntity
import com.quare.bibleplanner.core.provider.room.entity.DayStudyEntity
import com.quare.bibleplanner.core.provider.room.entity.DayStudyFactEntity
import com.quare.bibleplanner.core.provider.room.entity.DayStudyQuestionEntity
import com.quare.bibleplanner.core.provider.room.entity.DayStudyTakeawayEntity
import com.quare.bibleplanner.core.provider.room.entity.HighlightPaletteColorEntity
import com.quare.bibleplanner.core.provider.room.entity.ProfileEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.ReleaseNotesReleaseEntity
import com.quare.bibleplanner.core.provider.room.entity.SavedVerseEntity
import com.quare.bibleplanner.core.provider.room.entity.SyncedPreferenceEntity
import com.quare.bibleplanner.core.provider.room.entity.UserDeviceEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseNoteVerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        VerseEntity::class,
        VerseTextEntity::class,
        DayEntity::class,
        BibleVersionEntity::class,
        SyncedPreferenceEntity::class,
        DayStudyEntity::class,
        DayStudyChapterSummaryEntity::class,
        DayStudyTakeawayEntity::class,
        DayStudyFactEntity::class,
        DayStudyQuestionEntity::class,
        UserDeviceEntity::class,
        ProfileEntity::class,
        ChatConversationEntity::class,
        ChatMessageEntity::class,
        ChatDraftEntity::class,
        VerseHighlightEntity::class,
        SavedVerseEntity::class,
        VerseNoteEntity::class,
        VerseNoteVerseEntity::class,
        HighlightPaletteColorEntity::class,
        ChapterStudyEntity::class,
        ChapterStudyOutlineSectionEntity::class,
        ChapterStudyNameEntity::class,
        ChapterStudyCrossReferenceEntity::class,
        ChapterStudyQuestionEntity::class,
        ReleaseNotesReleaseEntity::class,
        ReleaseNotesNoteEntity::class,
    ],
    version = 20,
    autoMigrations = [
        AutoMigration(
            from = 5,
            to = 6,
        ),
        AutoMigration(
            from = 6,
            to = 7,
        ),
        AutoMigration(
            from = 7,
            to = 8,
            spec = Migration7To8Spec::class,
        ),
        AutoMigration(
            from = 8,
            to = 9,
            spec = Migration8To9Spec::class,
        ),
        AutoMigration(
            from = 9,
            to = 10,
        ),
        AutoMigration(
            from = 10,
            to = 11,
        ),
        AutoMigration(
            from = 11,
            to = 12,
        ),
        AutoMigration(
            from = 12,
            to = 13,
        ),
        AutoMigration(
            from = 13,
            to = 14,
        ),
        AutoMigration(
            from = 14,
            to = 15,
        ),
        AutoMigration(
            from = 15,
            to = 16,
        ),
        /*
         * Why: 17 is skipped on purpose: schemas/17.json is a dev-only schema that never shipped, and a
         * device still on it must fall back to a fresh database instead of passing for this one.
         */
        AutoMigration(
            from = 16,
            to = 18,
            spec = Migration16To18Spec::class,
        ),
        AutoMigration(
            from = 18,
            to = 19,
        ),
        AutoMigration(
            from = 19,
            to = 20,
        ),
    ],
    exportSchema = true,
)
@ColumnTypeConverters(BibleVersionDownloadStatusConverter::class)
@ConstructedBy(DatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun chapterDao(): ChapterDao

    abstract fun verseDao(): VerseDao

    abstract fun dayDao(): DayDao

    abstract fun bibleVersionDao(): BibleVersionDao

    abstract fun syncedPreferenceDao(): SyncedPreferenceDao

    abstract fun dayStudyDao(): DayStudyDao

    abstract fun chapterStudyDao(): ChapterStudyDao

    abstract fun userDeviceDao(): UserDeviceDao

    abstract fun profileDao(): ProfileDao

    abstract fun chatDao(): ChatDao

    abstract fun chatDraftDao(): ChatDraftDao

    abstract fun verseHighlightDao(): VerseHighlightDao

    abstract fun savedVerseDao(): SavedVerseDao

    abstract fun verseNoteDao(): VerseNoteDao

    abstract fun highlightPaletteColorDao(): HighlightPaletteColorDao

    abstract fun annotatedVersionDao(): AnnotatedVersionDao

    abstract fun releaseNotesDao(): ReleaseNotesDao
}
