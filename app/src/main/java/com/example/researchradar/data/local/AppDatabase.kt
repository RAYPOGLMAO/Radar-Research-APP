package com.example.researchradar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.researchradar.data.local.dao.AlertDao
import com.example.researchradar.data.local.dao.BookmarkDao
import com.example.researchradar.data.local.dao.FollowDao
import com.example.researchradar.data.local.dao.PaperDao
import com.example.researchradar.data.local.dao.PaperSourceDao
import com.example.researchradar.data.local.dao.ProfileDao
import com.example.researchradar.data.local.dao.ProfilePaperDao
import com.example.researchradar.data.local.dao.QueryDao
import com.example.researchradar.data.local.entities.AlertEntity
import com.example.researchradar.data.local.entities.BookmarkEntity
import com.example.researchradar.data.local.entities.FollowEntity
import com.example.researchradar.data.local.entities.PaperEntity
import com.example.researchradar.data.local.entities.PaperSourceEntity
import com.example.researchradar.data.local.entities.ProfilePaperEntity
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import com.example.researchradar.data.local.entities.SearchQueryEntity

@Database(
    entities = [
        PaperEntity::class,
        PaperSourceEntity::class,
        ResearchProfileEntity::class,
        SearchQueryEntity::class,
        ProfilePaperEntity::class,
        BookmarkEntity::class,
        FollowEntity::class,
        AlertEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paperDao(): PaperDao
    abstract fun paperSourceDao(): PaperSourceDao
    abstract fun profileDao(): ProfileDao
    abstract fun queryDao(): QueryDao
    abstract fun profilePaperDao(): ProfilePaperDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun followDao(): FollowDao
    abstract fun alertDao(): AlertDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE papers ADD COLUMN titleHash TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_papers_titleHash ON papers(titleHash)")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_paper_sources_source_externalId " +
                        "ON paper_sources(source, externalId)"
                )
            }
        }

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "research_radar.db"
            )
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
        }
    }
}
