package com.wanderwildwood.jimeikin.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SongEntity::class,
        AlbumEntity::class,
        ArtistEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        RadioStationEntity::class,
        NameOverrideEntity::class,
        HeartedSongEntity::class,
        AlbumCollectionEntity::class,
        CollectionAlbumEntity::class,
    ],
    version = 14,
    exportSchema = false,
)
abstract class CalmMusicDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao
    abstract fun albumDao(): AlbumDao
    abstract fun artistDao(): ArtistDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun radioStationDao(): RadioStationDao
    abstract fun nameOverrideDao(): NameOverrideDao
    abstract fun heartedSongDao(): HeartedSongDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        @Volatile
        private var INSTANCE: CalmMusicDatabase? = null

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN discNumber INTEGER")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN releaseYear INTEGER")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN localLastModifiedMillis INTEGER")
                db.execSQL("ALTER TABLE songs ADD COLUMN localFileSizeBytes INTEGER")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS radio_stations (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "title TEXT NOT NULL, " +
                        "place TEXT NOT NULL, " +
                        "country TEXT NOT NULL, " +
                        "streamUrl TEXT NOT NULL, " +
                        "keptAtMillis INTEGER NOT NULL)",
                )
            }
        }

        // Two new tables and nothing else touched: names the reader gave things, and hearts.
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS name_overrides (" +
                        "kind TEXT NOT NULL, " +
                        "targetId TEXT NOT NULL, " +
                        "name TEXT, " +
                        "artist TEXT, " +
                        "originalName TEXT, " +
                        "PRIMARY KEY(kind, targetId))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS hearted_songs (" +
                        "songId TEXT NOT NULL PRIMARY KEY, " +
                        "title TEXT NOT NULL, " +
                        "artist TEXT NOT NULL, " +
                        "album TEXT, " +
                        "sourceType TEXT NOT NULL, " +
                        "audioUri TEXT, " +
                        "durationMillis INTEGER, " +
                        "heartedAtMillis INTEGER NOT NULL)",
                )
            }
        }

        // The kinds stored for the online catalogue got neutral names (see LegacyKinds, which holds
        // the old ones in the full app only).
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) = LegacyKinds.migrate(db)
        }

        // Favourite stations can be kept in folders: one column, "" for none.
        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE radio_stations ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
            }
        }

        // Collections of albums: two new tables and nothing else touched.
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS album_collections (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS collection_albums (" +
                        "collectionId TEXT NOT NULL, " +
                        "albumId TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "artist TEXT, " +
                        "addedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(collectionId, albumId), " +
                        "FOREIGN KEY(collectionId) REFERENCES album_collections(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
            }
        }

        fun getDatabase(context: Context): CalmMusicDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CalmMusicDatabase::class.java,
                    "calmmusic.db",
                )
                    .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
                    // Only a database from before the migrations began may be rebuilt. The
                    // blanket fallback this was would also have erased every playlist the first
                    // time a version went out without its migration; now that refuses to open,
                    // loudly, instead.
                    .fallbackToDestructiveMigrationFrom(true, 1, 2, 3, 4, 5)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
