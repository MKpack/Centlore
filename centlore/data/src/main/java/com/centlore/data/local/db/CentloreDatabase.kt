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
import com.centlore.data.local.db.dao.CustomEventIconDao
import com.centlore.data.local.db.dao.LifeEventDao
import com.centlore.data.local.db.dao.MerchantProductDao
import com.centlore.data.local.db.dao.QuickTemplateDao
import com.centlore.data.local.db.dao.TransactionAttachmentDao
import com.centlore.data.local.db.dao.TransactionDao
import com.centlore.data.local.db.dao.TransactionItemDao
import com.centlore.data.local.db.entity.AccountEntity
import com.centlore.data.local.db.entity.CategoryEntity
import com.centlore.data.local.db.entity.CustomEventIconEntity
import com.centlore.data.local.db.entity.LifeEventEntity
import com.centlore.data.local.db.entity.MerchantProductEntity
import com.centlore.data.local.db.entity.QuickTemplateEntity
import com.centlore.data.local.db.entity.TransactionAttachmentEntity
import com.centlore.data.local.db.entity.TransactionEntity
import com.centlore.data.local.db.entity.TransactionItemEntity
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

// 9 表整库 AES-256 加密数据库：
// 表1 accounts / 表2 life_events / 表3 categories (CATEGORY|GENERIC|MERCHANT) /
// 表4 transactions / 表5 transaction_items / 表6 transaction_attachments /
// 表7 merchant_products / 表8 quick_templates / 表9 custom_event_icons
@Database(
    entities = [
        AccountEntity::class,
        LifeEventEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        TransactionItemEntity::class,
        TransactionAttachmentEntity::class,
        MerchantProductEntity::class,
        QuickTemplateEntity::class,
        CustomEventIconEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
internal abstract class CentloreDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun lifeEventDao(): LifeEventDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun transactionAttachmentDao(): TransactionAttachmentDao
    abstract fun merchantProductDao(): MerchantProductDao
    abstract fun quickTemplateDao(): QuickTemplateDao
    abstract fun customEventIconDao(): CustomEventIconDao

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

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1) categories 增加 nodeType（CATEGORY / GENERIC / MERCHANT）
                db.execSQL("ALTER TABLE categories ADD COLUMN nodeType TEXT NOT NULL DEFAULT 'CATEGORY'")
                db.execSQL("UPDATE categories SET nodeType = 'GENERIC' WHERE parentId IS NOT NULL AND parentId != ''")
                db.execSQL(
                    "UPDATE categories SET nodeType = 'MERCHANT' WHERE id IN (" +
                        "'cat_sub_mcd','cat_sub_kfc','cat_sub_burgerking','cat_sub_wallace','cat_sub_tastien','cat_sub_haidilao'," +
                        "'cat_sub_luckin','cat_sub_starbucks','cat_sub_cotti','cat_sub_heytea','cat_sub_alittle','cat_sub_mixue','cat_sub_guming','cat_sub_chabaidao'," +
                        "'cat_sub_haoxianglai','cat_sub_zhaoyiming','cat_sub_jd','cat_sub_taobao','cat_sub_pdd'" +
                        ")",
                )

                // 2) 表 7 merchant_products
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `merchant_products` (
                        `id` TEXT NOT NULL,
                        `merchantCategoryId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `defaultPriceCents` INTEGER,
                        `stickerKind` TEXT NOT NULL,
                        `stickerValue` TEXT NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAtEpochMs` INTEGER NOT NULL,
                        `isPreset` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`merchantCategoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_merchant_products_merchantCategoryId_isArchived_usageCount_lastUsedAtEpochMs` " +
                        "ON `merchant_products` (`merchantCategoryId`, `isArchived`, `usageCount`, `lastUsedAtEpochMs`)",
                )

                // 3) 表 5 transaction_items 增加 productId（重建以匹配 Room 外键校验）
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transaction_items_new` (
                        `id` TEXT NOT NULL,
                        `transactionId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `unitPriceCents` INTEGER NOT NULL,
                        `subtotalCents` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `statsGroup` TEXT NOT NULL,
                        `glyphKey` TEXT NOT NULL,
                        `toneKey` TEXT NOT NULL,
                        `stickerKind` TEXT NOT NULL,
                        `stickerValue` TEXT NOT NULL,
                        `productId` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`transactionId`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`productId`) REFERENCES `merchant_products`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `transaction_items_new` (
                        `id`,`transactionId`,`name`,`quantity`,`unitPriceCents`,`subtotalCents`,`note`,`sortOrder`,
                        `categoryId`,`categoryName`,`statsGroup`,`glyphKey`,`toneKey`,`stickerKind`,`stickerValue`,`productId`
                    )
                    SELECT
                        `id`,`transactionId`,`name`,`quantity`,`unitPriceCents`,`subtotalCents`,`note`,`sortOrder`,
                        `categoryId`,`categoryName`,`statsGroup`,`glyphKey`,`toneKey`,`stickerKind`,`stickerValue`,NULL
                    FROM `transaction_items`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `transaction_items`")
                db.execSQL("ALTER TABLE `transaction_items_new` RENAME TO `transaction_items`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_items_transactionId_sortOrder` ON `transaction_items` (`transactionId`, `sortOrder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transaction_items_productId` ON `transaction_items` (`productId`)")

                // 4) 表 8 quick_templates
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quick_templates` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `glyphKey` TEXT NOT NULL,
                        `toneKey` TEXT NOT NULL,
                        `stickerKind` TEXT NOT NULL,
                        `stickerValue` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_quick_templates_sortOrder_createdAtEpochMs` ON `quick_templates` (`sortOrder`, `createdAtEpochMs`)")

                // 5) 表 9 custom_event_icons
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_event_icons` (
                        `id` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `iconKind` TEXT NOT NULL,
                        `iconValue` TEXT NOT NULL,
                        `toneKey` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_event_icons_sortOrder_createdAtEpochMs` ON `custom_event_icons` (`sortOrder`, `createdAtEpochMs`)")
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
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
