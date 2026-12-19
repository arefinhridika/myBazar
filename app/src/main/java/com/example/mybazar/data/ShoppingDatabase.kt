package com.example.mybazar.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ShoppingItem::class], version = 4, exportSchema = true)
abstract class ShoppingDatabase : RoomDatabase() {

    abstract fun shoppingDao(): ShoppingDao

    companion object {
        @Volatile
        private var INSTANCE: ShoppingDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE shopping_items_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    amountPaise INTEGER NOT NULL,
                    type TEXT NOT NULL,
                    timestamp INTEGER NOT NULL)""")
                db.execSQL("""INSERT INTO shopping_items_new (id, name, amountPaise, type, timestamp)
                    SELECT id, name, CAST(ROUND(taka * 100) AS INTEGER), 'EXPENSE', timestamp
                    FROM shopping_items""")
                db.execSQL("DROP TABLE shopping_items")
                db.execSQL("ALTER TABLE shopping_items_new RENAME TO shopping_items")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_shopping_items_timestamp ON shopping_items(timestamp)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE shopping_items ADD COLUMN cloudId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE shopping_items ADD COLUMN updatedAtMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_1 = object : Migration(3, 1) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_shopping_items_timestamp")
                db.execSQL("""CREATE TABLE shopping_items_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    taka REAL NOT NULL,
                    timestamp INTEGER NOT NULL)""")
                db.execSQL("""INSERT INTO shopping_items_new (id, name, taka, timestamp)
                    SELECT id, name, amountPaise / 100.0, timestamp
                    FROM shopping_items""")
                db.execSQL("DROP TABLE shopping_items")
                db.execSQL("ALTER TABLE shopping_items_new RENAME TO shopping_items")
            }
        }

        val MIGRATION_3_2 = object : Migration(3, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS index_shopping_items_timestamp")
            }
        }

        val MIGRATION_2_1 = object : Migration(2, 1) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE shopping_items_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    taka REAL NOT NULL,
                    timestamp INTEGER NOT NULL)""")
                db.execSQL("""INSERT INTO shopping_items_new (id, name, taka, timestamp)
                    SELECT id, name, amountPaise / 100.0, timestamp
                    FROM shopping_items""")
                db.execSQL("DROP TABLE shopping_items")
                db.execSQL("ALTER TABLE shopping_items_new RENAME TO shopping_items")
            }
        }

        fun getDatabase(context: Context): ShoppingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ShoppingDatabase::class.java,
                    "my_bazar_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_3_1,
                        MIGRATION_3_2,
                        MIGRATION_2_1
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
