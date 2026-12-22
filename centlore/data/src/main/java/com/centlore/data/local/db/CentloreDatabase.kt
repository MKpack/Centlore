package com.centlore.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.centlore.data.crypto.DatabasePassphraseProvider
import com.centlore.data.local.db.dao.AccountDao
import com.centlore.data.local.db.dao.CategoryDao
import com.centlore.data.local.db.dao.LifeEventDao
import com.centlore.data.local.db.dao.TransactionAttachmentDao
import com.centlore.data.local.db.dao.TransactionDao
import com.centlore.data.local.db.dao.TransactionItemDao
import com.centlore.data.local.db.entity.AccountEntity
import com.centlore.data.local.db.entity.CategoryEntity
import com.centlore.data.local.db.entity.LifeEventEntity
import com.centlore.data.local.db.entity.TransactionAttachmentEntity
import com.centlore.data.local.db.entity.TransactionEntity
import com.centlore.data.local.db.entity.TransactionItemEntity
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

// 6 表整库 AES-256 加密数据库：
// 表1 accounts / 表2 life_events / 表3 categories / 表4 transactions / 表5 transaction_items / 表6 transaction_attachments
@Database(
    entities = [
        AccountEntity::class,
        LifeEventEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        TransactionAttachmentEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
internal abstract class CentloreDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun lifeEventDao(): LifeEventDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun transactionAttachmentDao(): TransactionAttachmentDao

    companion object {
        private const val DB_NAME = "centlore_encrypted.db"

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN isCreditCard INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN parentId TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE categories ADD COLUMN stickerKind TEXT NOT NULL DEFAULT 'GLYPH'")
                db.execSQL("ALTER TABLE categories ADD COLUMN stickerValue TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_parentId` ON `categories` (`parentId`)")
                db.execSQL("ALTER TABLE transactions ADD COLUMN stickerKind TEXT NOT NULL DEFAULT 'GLYPH'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN stickerValue TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN categoryId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN categoryName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN statsGroup TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN glyphKey TEXT NOT NULL DEFAULT 'SHOPPING_BAG'")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN toneKey TEXT NOT NULL DEFAULT 'SHOPPING_AMBER'")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN stickerKind TEXT NOT NULL DEFAULT 'GLYPH'")
                db.execSQL("ALTER TABLE transaction_items ADD COLUMN stickerValue TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE life_events ADD COLUMN startDateIso TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE life_events ADD COLUMN endDateIso TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE life_events ADD COLUMN iconKind TEXT NOT NULL DEFAULT 'GLYPH'")
                db.execSQL("ALTER TABLE life_events ADD COLUMN iconValue TEXT NOT NULL DEFAULT ''")
            }
        }

        fun createEncrypted(
            context: Context,
            passphraseProvider: DatabasePassphraseProvider,
        ): CentloreDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = passphraseProvider.getOrCreatePassphraseBlocking()
            val factory = SupportOpenHelperFactory(passphrase)
            passphrase.fill(0)

            return Room.databaseBuilder(
                context.applicationContext,
                CentloreDatabase::class.java,
                DB_NAME,
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
