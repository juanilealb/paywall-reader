package com.juani.paywallreader.data.local

import android.content.ContentValues
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [SourceEntity::class, ReadingItemEntity::class, HistoryEntity::class, FolderEntity::class],
    version = 12,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }

        private fun buildDatabase(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "paywall_reader.db")
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                )
                .addCallback(DefaultSourcesCallback())
                .build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM sources WHERE isDefault = 1")
                DEFAULT_SOURCES.forEach { source ->
                    db.insert("sources", 0, source.toContentValues())
                }
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sources ADD COLUMN folderName TEXT NOT NULL DEFAULT 'News'")
                db.execSQL("UPDATE sources SET isDefault = 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reading_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        url TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_reading_items_url ON reading_items(url)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS history_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        url TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        visitedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_history_items_url ON history_items(url)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS folders (
                        name TEXT PRIMARY KEY NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO folders(name, createdAt)
                    SELECT DISTINCT folderName, MIN(createdAt)
                    FROM sources
                    GROUP BY folderName
                    """.trimIndent(),
                )
                db.execSQL("INSERT OR IGNORE INTO folders(name, createdAt) VALUES ('News', 1)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("INSERT OR IGNORE INTO folders(name, createdAt) VALUES ('$BLOGS_FOLDER', 2)")
                db.execSQL(
                    """
                    INSERT INTO sources(name, url, isDefault, folderName, createdAt)
                    SELECT '${MEDIUM_SOURCE.name}', '${MEDIUM_SOURCE.url}', 0, '$BLOGS_FOLDER', ${MEDIUM_SOURCE.createdAt}
                    WHERE NOT EXISTS (SELECT 1 FROM sources WHERE url = '${MEDIUM_SOURCE.url}')
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("INSERT OR IGNORE INTO folders(name, createdAt) VALUES ('$BLOGS_FOLDER', 2)")
                db.execSQL(
                    """
                    INSERT INTO sources(name, url, isDefault, folderName, createdAt)
                    SELECT '${SUBSTACK_SOURCE.name}', '${SUBSTACK_SOURCE.url}', 0, '$BLOGS_FOLDER', ${SUBSTACK_SOURCE.createdAt}
                    WHERE NOT EXISTS (SELECT 1 FROM sources WHERE url = '${SUBSTACK_SOURCE.url}')
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reading_items ADD COLUMN resolvedUrl TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN author TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN excerpt TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN html TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN text TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN markdown TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN imageUrl TEXT")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN readingProgress REAL NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reading_items ADD COLUMN folderName TEXT NOT NULL DEFAULT 'Sin carpeta'")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN isRead INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN readAt INTEGER")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN archivedAt INTEGER")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN captureStatus TEXT NOT NULL DEFAULT 'ready'")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reading_items ADD COLUMN captureAttemptCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN captureLastAttemptAt INTEGER")
                db.execSQL("ALTER TABLE reading_items ADD COLUMN captureLastError TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reading_items ADD COLUMN captureProvider TEXT NOT NULL DEFAULT 'original'")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders RENAME TO folders_legacy")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS folders (
                        name TEXT NOT NULL,
                        type TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        PRIMARY KEY(name, type)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO folders(name, type, createdAt)
                    SELECT name, 'source', createdAt
                    FROM folders_legacy
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO folders(name, type, createdAt)
                    SELECT folderName, 'reading', MIN(addedAt)
                    FROM reading_items
                    WHERE isArchived = 0
                    GROUP BY folderName
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE folders_legacy")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    DELETE FROM sources
                    WHERE id NOT IN (
                        SELECT MIN(id)
                        FROM sources
                        GROUP BY url
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sources_url ON sources(url)")
            }
        }
    }
}

private class DefaultSourcesCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        db.insert("folders", 0, "News".toContentValues(type = FOLDER_TYPE_SOURCE, createdAt = 1))
        db.insert("folders", 0, BLOGS_FOLDER.toContentValues(type = FOLDER_TYPE_SOURCE, createdAt = 2))
        DEFAULT_SOURCES.forEach { source ->
            db.insert("sources", 0, source.toContentValues())
        }
    }
}

private const val BLOGS_FOLDER = "Blogs"

private val MEDIUM_SOURCE = SourceEntity(
    name = "Medium",
    url = "https://medium.com",
    isDefault = false,
    folderName = BLOGS_FOLDER,
    createdAt = 6,
)

private val SUBSTACK_SOURCE = SourceEntity(
    name = "Substack",
    url = "https://substack.com",
    isDefault = false,
    folderName = BLOGS_FOLDER,
    createdAt = 7,
)

private val DEFAULT_SOURCES = listOf(
    SourceEntity(
        name = "Clarín",
        url = "https://www.clarin.com",
        isDefault = false,
        folderName = "News",
        createdAt = 1,
    ),
    SourceEntity(
        name = "The Verge",
        url = "https://www.theverge.com",
        isDefault = false,
        folderName = "News",
        createdAt = 2,
    ),
    SourceEntity(
        name = "The New York Times",
        url = "https://www.nytimes.com",
        isDefault = false,
        folderName = "News",
        createdAt = 3,
    ),
    SourceEntity(
        name = "WIRED",
        url = "https://www.wired.com",
        isDefault = false,
        folderName = "News",
        createdAt = 4,
    ),
    SourceEntity(
        name = "The Economist",
        url = "https://www.economist.com",
        isDefault = false,
        folderName = "News",
        createdAt = 5,
    ),
    MEDIUM_SOURCE,
    SUBSTACK_SOURCE,
)

private fun SourceEntity.toContentValues(): ContentValues =
    ContentValues().apply {
        put("name", name)
        put("url", url)
        put("isDefault", isDefault)
        put("folderName", folderName)
        put("createdAt", createdAt)
    }

private fun String.toContentValues(type: String = FOLDER_TYPE_SOURCE, createdAt: Long): ContentValues =
    ContentValues().apply {
        put("name", this@toContentValues)
        put("type", type)
        put("createdAt", createdAt)
    }
