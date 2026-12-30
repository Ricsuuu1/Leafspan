package com.leafspan.app.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private val dbName = "test_migration.db"
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    @After
    fun cleanup() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun testFreshInstallVersion2() = runBlocking {
        val db = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()

        val entity = ScanEntity(
            labelId = "sili_leaf_curl",
            timestamp = 1700000000000L,
            plant = "Chili (Sili)",
            label = "Leaf Curl Virus",
            confidencePercent = 88,
            severity = "High",
            isHealthy = false,
            photoPath = "/path/to/test.jpg",
        )

        db.scanDao().insert(entity)
        val scans = db.scanDao().observeAll().first()

        assertEquals(1, scans.size)
        val item = scans[0]
        assertEquals("sili_leaf_curl", item.labelId)
        assertEquals("Chili (Sili)", item.plant)
        assertEquals("Leaf Curl Virus", item.label)
        assertEquals(88, item.confidencePercent)

        db.close()
    }

    @Test
    fun testUpgradeFromVersion1ToVersion2() = runBlocking {
        // Step 1: Create a real version 1 SQLite database manually
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `scans` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `timestamp` INTEGER NOT NULL,
                            `plant` TEXT NOT NULL,
                            `label` TEXT NOT NULL,
                            `confidencePercent` INTEGER NOT NULL,
                            `severity` TEXT NOT NULL,
                            `isHealthy` INTEGER NOT NULL,
                            `photoPath` TEXT NOT NULL
                        )
                        """.trimIndent(),
                    )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) {}
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val v1Db = helper.writableDatabase

        // Step 2: Insert a sample row into v1 database
        v1Db.execSQL(
            """
            INSERT INTO `scans` (`id`, `timestamp`, `plant`, `label`, `confidencePercent`, `severity`, `isHealthy`, `photoPath`)
            VALUES (1, 1700000000000, 'Tomato (Kamatis)', 'Early Blight', 85, 'Moderate', 0, '/path/to/photo.jpg')
            """.trimIndent(),
        )
        v1Db.close()

        // Step 3: Open database with current AppDatabase (version 2) and AppDatabase.MIGRATION_1_2
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()

        // Step 4: Verify that the sample row survived the migration and has default labelId
        val scans = migratedDb.scanDao().observeAll().first()
        assertEquals("Expected 1 scan row to survive migration", 1, scans.size)

        val migratedRow = scans[0]
        assertEquals(1L, migratedRow.id)
        assertEquals(1700000000000L, migratedRow.timestamp)
        assertEquals("Tomato (Kamatis)", migratedRow.plant)
        assertEquals("Early Blight", migratedRow.label)
        assertEquals(85, migratedRow.confidencePercent)
        assertEquals("Moderate", migratedRow.severity)
        assertEquals(false, migratedRow.isHealthy)
        assertEquals("/path/to/photo.jpg", migratedRow.photoPath)
        assertEquals("", migratedRow.labelId)

        // Verify toResult() works properly on migrated entity
        val result = migratedRow.toResult()
        assertNotNull(result)
        assertEquals("Tomato (Kamatis)", result.plant)
        assertEquals("Early Blight", result.label)

        migratedDb.close()
    }
}
