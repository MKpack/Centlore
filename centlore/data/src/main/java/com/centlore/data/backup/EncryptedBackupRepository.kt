package com.centlore.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.centlore.data.local.db.CentloreDatabase
import com.centlore.data.local.db.entity.AccountEntity
import com.centlore.data.local.db.entity.CategoryEntity
import com.centlore.data.local.db.entity.CustomEventIconEntity
import com.centlore.data.local.db.entity.LifeEventEntity
import com.centlore.data.local.db.entity.MerchantProductEntity
import com.centlore.data.local.db.entity.QuickTemplateEntity
import com.centlore.data.local.db.entity.TransactionAttachmentEntity
import com.centlore.data.local.db.entity.TransactionEntity
import com.centlore.data.local.db.entity.TransactionItemEntity
import com.centlore.domain.model.BackupLocalStats
import com.centlore.domain.model.BackupSummary
import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.BackupRepository
import com.centlore.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal class EncryptedBackupRepository(
    private val context: Context,
    private val database: CentloreDatabase,
    private val userPreferencesRepository: UserPreferencesRepository,
) : BackupRepository {

    override suspend fun getLocalStats(): BackupLocalStats = withContext(Dispatchers.IO) {
        val accounts = database.accountDao().count()
        val events = database.lifeEventDao().count()
        val txs = database.transactionDao().count()
        val mediaFiles = collectMediaFiles()
        BackupLocalStats(
            accountCount = accounts,
            eventCount = events,
            transactionCount = txs,
            mediaFileCount = mediaFiles.size,
            estimatedMediaBytes = mediaFiles.sumOf { it.second.length() },
        )
    }

    override suspend fun exportEncryptedBackup(
        outputStream: OutputStream,
        password: CharArray,
        includeMedia: Boolean,
        onProgress: (Float, String) -> Unit,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val effectivePass = if (password.isEmpty()) EMPTY_PASSWORD_KEY_MATERIAL.toCharArray() else password.copyOf()
        var derivedKey: ByteArray? = null
        try {
            onProgress(0.12f, "正在读取账本数据…")
            val exportedAt = System.currentTimeMillis()
            val accounts = database.accountDao().getAllSnapshot()
            val events = database.lifeEventDao().getAllSnapshot()
            val categories = database.categoryDao().getAllSnapshot()
            val products = database.merchantProductDao().getAllSnapshot()
            val transactions = database.transactionDao().getAllSnapshot()
            val items = database.transactionItemDao().getAllSnapshot()
            val attachments = database.transactionAttachmentDao().getAllSnapshot()
            val templates = database.quickTemplateDao().getAllSnapshot()
            val eventIcons = database.customEventIconDao().getAllSnapshot()

            val profile = userPreferencesRepository.observeUserProfile().first()
            val theme = userPreferencesRepository.observeThemeConfig().first()
            val mediaFiles = if (includeMedia) collectMediaFiles() else emptyList()

            onProgress(0.35f, "正在打包账单与设置…")
            val manifestJson = JSONObject().apply {
                put("schemaVersion", SCHEMA_VERSION)
                put("exportedAtEpochMs", exportedAt)
                put("accountCount", accounts.size)
                put("eventCount", events.size)
                put("categoryCount", categories.size)
                put("merchantProductCount", products.size)
                put("transactionCount", transactions.size)
                put("mediaFileCount", mediaFiles.size)
                put("includeMedia", includeMedia)
            }

            val dataJson = JSONObject().apply {
                put("accounts", encodeAccounts(accounts))
                put("life_events", encodeEvents(events))
                put("categories", encodeCategories(categories))
                put("merchant_products", encodeProducts(products))
                put("transactions", encodeTransactions(transactions))
                put("transaction_items", encodeItems(items))
                put("transaction_attachments", encodeAttachments(attachments))
                put("quick_templates", encodeQuickTemplates(templates))
                put("custom_event_icons", encodeCustomEventIcons(eventIcons))
            }

            val prefsJson = JSONObject().apply {
                put("profile", encodeProfile(profile))
                put("theme", encodeTheme(theme))
            }

            val zipBytes = ByteArrayOutputStream().use { baos ->
                ZipOutputStream(baos).use { zos ->
                    writeZipStringEntry(zos, "manifest.json", manifestJson.toString())
                    writeZipStringEntry(zos, "data/ledger_export.json", dataJson.toString())
                    writeZipStringEntry(zos, "prefs/user_prefs.json", prefsJson.toString())
                    val totalMedia = mediaFiles.size.coerceAtLeast(1)
                    mediaFiles.forEachIndexed { idx, (relPath, file) ->
                        if (file.exists() && file.isFile) {
                            onProgress(
                                0.40f + 0.35f * ((idx + 1).toFloat() / totalMedia.toFloat()),
                                "正在打包影像（${idx + 1}/${mediaFiles.size}）…",
                            )
                            zos.putNextEntry(ZipEntry("media/$relPath"))
                            file.inputStream().use { input -> input.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }
                baos.toByteArray()
            }

            onProgress(0.84f, "正在加密并写入文件…")
            val random = SecureRandom()
            val salt = ByteArray(SALT_LEN).also(random::nextBytes)
            val iv = ByteArray(IV_LEN).also(random::nextBytes)
            val header = buildHeader(KDF_ITERATIONS, salt, iv)

            derivedKey = deriveAesKey(effectivePass, salt, KDF_ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
                updateAAD(header)
            }
            val encryptedPayload = cipher.doFinal(zipBytes)

            outputStream.write(header)
            outputStream.write(encryptedPayload)
            outputStream.flush()

            onProgress(1.0f, "导出完成")
            Result.success(
                BackupSummary(
                    schemaVersion = SCHEMA_VERSION,
                    exportedAtEpochMs = exportedAt,
                    accountCount = accounts.size,
                    eventCount = events.size,
                    categoryCount = categories.size,
                    merchantProductCount = products.size,
                    transactionCount = transactions.size,
                    mediaFileCount = mediaFiles.size,
                    includeMedia = includeMedia,
                    archiveSizeBytes = (header.size + encryptedPayload.size).toLong(),
                ),
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            effectivePass.fill('\u0000')
            derivedKey?.fill(0)
        }
    }

    override suspend fun inspectEncryptedBackup(
        inputStream: InputStream,
        password: CharArray,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        decryptBackupZip(inputStream, password).mapCatching { (zipBytes, archiveSize) ->
            var manifestText: String? = null
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json") {
                        manifestText = zis.readBytes().toString(Charsets.UTF_8)
                        break
                    }
                    entry = zis.nextEntry
                }
            }
            val manifest = JSONObject(manifestText ?: error("备份文件缺少清单 manifest.json"))
            parseSummary(manifest, archiveSize)
        }
    }

    override suspend fun restoreEncryptedBackup(
        inputStream: InputStream,
        password: CharArray,
        onProgress: (Float, String) -> Unit,
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        onProgress(0.15f, "正在校验与解密备份…")
        decryptBackupZip(inputStream, password).mapCatching { (zipBytes, archiveSize) ->
            val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                onProgress(0.38f, "正在解包账本与影像…")
                var manifestText: String? = null
                var dataText: String? = null
                var prefsText: String? = null
                val extractedMedia = mutableListOf<Pair<String, File>>()

                ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory && !name.contains("..")) {
                            when {
                                name == "manifest.json" -> manifestText = zis.readBytes().toString(Charsets.UTF_8)
                                name == "data/ledger_export.json" -> dataText = zis.readBytes().toString(Charsets.UTF_8)
                                name == "prefs/user_prefs.json" -> prefsText = zis.readBytes().toString(Charsets.UTF_8)
                                name.startsWith("media/") -> {
                                    val rel = name.removePrefix("media/")
                                    if (rel.isNotBlank() && !rel.startsWith("/")) {
                                        val outFile = File(stagingDir, rel)
                                        outFile.parentFile?.mkdirs()
                                        outFile.outputStream().use { out -> zis.copyTo(out) }
                                        extractedMedia.add(rel to outFile)
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }

                val manifest = JSONObject(manifestText ?: error("备份文件不完整：缺少清单"))
                val dataObj = JSONObject(dataText ?: error("备份文件不完整：缺少账本数据"))
                val prefsObj = prefsText?.let { JSONObject(it) }

                onProgress(0.62f, "正在恢复账本数据库…")
                val accounts = decodeAccounts(dataObj.optJSONArray("accounts") ?: JSONArray())
                val events = decodeEvents(dataObj.optJSONArray("life_events") ?: JSONArray())
                val categories = decodeCategories(dataObj.optJSONArray("categories") ?: JSONArray())
                val products = decodeProducts(dataObj.optJSONArray("merchant_products") ?: JSONArray())
                val transactions = decodeTransactions(dataObj.optJSONArray("transactions") ?: JSONArray())
                val items = decodeItems(dataObj.optJSONArray("transaction_items") ?: JSONArray())
                val attachments = decodeAttachments(dataObj.optJSONArray("transaction_attachments") ?: JSONArray())
                val templates = decodeQuickTemplates(dataObj.optJSONArray("quick_templates") ?: JSONArray())
                val eventIcons = decodeCustomEventIcons(dataObj.optJSONArray("custom_event_icons") ?: JSONArray())

                // 单一 Room 事务原子替换全部 9 张表（严格遵循外键先子后父删除、先父后子写入顺序）
                database.withTransaction {
                    database.transactionAttachmentDao().deleteAll()
                    database.transactionItemDao().deleteAll()
                    database.transactionDao().deleteAll()
                    database.merchantProductDao().deleteAll()
                    database.categoryDao().deleteAll()
                    database.lifeEventDao().deleteAll()
                    database.accountDao().deleteAll()
                    database.quickTemplateDao().deleteAll()
                    database.customEventIconDao().deleteAll()

                    if (accounts.isNotEmpty()) database.accountDao().upsertAll(accounts)
                    if (events.isNotEmpty()) database.lifeEventDao().upsertAll(events)
                    if (categories.isNotEmpty()) database.categoryDao().upsertAll(categories)
                    if (products.isNotEmpty()) database.merchantProductDao().upsertAll(products)
                    if (transactions.isNotEmpty()) database.transactionDao().insertAll(transactions)
                    if (items.isNotEmpty()) database.transactionItemDao().insertAll(items)
                    if (attachments.isNotEmpty()) database.transactionAttachmentDao().insertAll(attachments)
                    if (templates.isNotEmpty()) database.quickTemplateDao().upsertAll(templates)
                    if (eventIcons.isNotEmpty()) database.customEventIconDao().upsertAll(eventIcons)
                }

                // 恢复媒体文件至 App 私有目录
                onProgress(0.84f, "正在恢复本地影像…")
                val filesRootCanonical = context.filesDir.canonicalFile
                extractedMedia.forEach { (rel, stagedFile) ->
                    val dest = File(filesRootCanonical, rel).canonicalFile
                    if (dest.path.startsWith(filesRootCanonical.path + File.separator)) {
                        dest.parentFile?.mkdirs()
                        stagedFile.copyTo(dest, overwrite = true)
                    }
                }

                // 恢复用户偏好与主题设置，并将 onboardingCompleted 置为 true 直达首页
                onProgress(0.95f, "正在同步偏好设置…")
                if (prefsObj != null) {
                    val rawProfile = decodeProfile(prefsObj.optJSONObject("profile"))
                    val normalizedAvatar = normalizeRestoredAvatarUri(rawProfile.avatarUri, filesRootCanonical)
                    val restoredProfile = rawProfile.copy(
                        avatarUri = normalizedAvatar,
                        onboardingCompleted = true,
                    )
                    val restoredTheme = decodeTheme(prefsObj.optJSONObject("theme"))
                    userPreferencesRepository.replaceProfileAndTheme(restoredProfile, restoredTheme)
                } else {
                    userPreferencesRepository.setOnboardingCompleted(true)
                }

                onProgress(1.0f, "导入完成")
                parseSummary(manifest, archiveSize)
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    private fun decryptBackupZip(
        inputStream: InputStream,
        password: CharArray,
    ): Result<Pair<ByteArray, Long>> {
        val effectivePass = if (password.isEmpty()) EMPTY_PASSWORD_KEY_MATERIAL.toCharArray() else password.copyOf()
        var derivedKey: ByteArray? = null
        return try {
            val allBytes = inputStream.readBytes()
            if (allBytes.size < HEADER_LEN + 16) {
                return Result.failure(IllegalArgumentException("所选文件不是有效的 Centlore 备份文件"))
            }
            val header = allBytes.copyOfRange(0, HEADER_LEN)
            val magic = String(header, 0, 8, Charsets.US_ASCII)
            if (magic != MAGIC) {
                return Result.failure(IllegalArgumentException("文件格式不匹配，请选择 .centlore 备份文件"))
            }
            val buf = ByteBuffer.wrap(header, 8, HEADER_LEN - 8)
            val version = buf.short.toInt() and 0xFFFF
            if (version != PROTOCOL_VERSION) {
                return Result.failure(IllegalArgumentException("不支持的备份协议版本：v$version"))
            }
            val iterations = buf.int.coerceIn(10_000, 1_000_000)
            val salt = ByteArray(SALT_LEN).also { buf.get(it) }
            val iv = ByteArray(IV_LEN).also { buf.get(it) }

            derivedKey = deriveAesKey(effectivePass, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
                updateAAD(header)
            }
            val cipherBytes = allBytes.copyOfRange(HEADER_LEN, allBytes.size)
            val plainZip = try {
                cipher.doFinal(cipherBytes)
            } catch (_: AEADBadTagException) {
                return Result.failure(IllegalArgumentException("备份密钥不正确或文件已损坏，请核对后重试"))
            }
            Result.success(plainZip to allBytes.size.toLong())
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            effectivePass.fill('\u0000')
            derivedKey?.fill(0)
        }
    }

    private fun buildHeader(iterations: Int, salt: ByteArray, iv: ByteArray): ByteArray {
        val buf = ByteBuffer.allocate(HEADER_LEN)
        buf.put(MAGIC.toByteArray(Charsets.US_ASCII))
        buf.putShort(PROTOCOL_VERSION.toShort())
        buf.putInt(iterations)
        buf.put(salt)
        buf.put(iv)
        return buf.array()
    }

    private fun deriveAesKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun collectMediaFiles(): List<Pair<String, File>> {
        val root = context.filesDir
        val out = mutableListOf<Pair<String, File>>()
        MEDIA_SUBDIRS.forEach { dirName ->
            val dir = File(root, dirName)
            if (dir.exists() && dir.isDirectory) {
                dir.walkTopDown().filter { it.isFile && it.length() > 0L }.forEach { f ->
                    val rel = f.relativeTo(root).path.replace(File.separatorChar, '/')
                    out.add(rel to f)
                }
            }
        }
        // 同步扫描头像文件（若直接保存在 filesDir 下）
        root.listFiles()?.filter { it.isFile && it.name.startsWith("avatar_") && it.length() > 0L }?.forEach { f ->
            out.add(f.name to f)
        }
        return out
    }

    private fun normalizeRestoredAvatarUri(rawUri: String?, filesRoot: File): String? {
        if (rawUri.isNullOrBlank()) return null
        val fileName = rawUri.substringAfterLast('/')
        if (fileName.isBlank()) return rawUri
        val candidateInDir = File(File(filesRoot, "avatars"), fileName)
        if (candidateInDir.exists()) return "file://${candidateInDir.absolutePath}"
        val candidateRoot = File(filesRoot, fileName)
        if (candidateRoot.exists()) return "file://${candidateRoot.absolutePath}"
        return rawUri
    }

    private fun writeZipStringEntry(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun parseSummary(manifest: JSONObject, archiveSize: Long) = BackupSummary(
        schemaVersion = manifest.optInt("schemaVersion", SCHEMA_VERSION),
        exportedAtEpochMs = manifest.optLong("exportedAtEpochMs", 0L),
        accountCount = manifest.optInt("accountCount", 0),
        eventCount = manifest.optInt("eventCount", 0),
        categoryCount = manifest.optInt("categoryCount", 0),
        merchantProductCount = manifest.optInt("merchantProductCount", 0),
        transactionCount = manifest.optInt("transactionCount", 0),
        mediaFileCount = manifest.optInt("mediaFileCount", 0),
        includeMedia = manifest.optBoolean("includeMedia", false),
        archiveSizeBytes = archiveSize,
    )

    // --- JSON 编解码（9 张业务表 + Profile/Theme）---

    private fun encodeAccounts(list: List<AccountEntity>) = JSONArray().apply {
        list.forEach { a ->
            put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("onboardingName", a.onboardingName)
                    put("subtitle", a.subtitle)
                    put("glyphKey", a.glyphKey)
                    put("toneKey", a.toneKey)
                    put("balanceCents", a.balanceCents)
                    put("onboardingBalanceCents", a.onboardingBalanceCents)
                    put("isCreditCard", a.isCreditCard)
                    put("showInOnboarding", a.showInOnboarding)
                    put("sortOrder", a.sortOrder)
                    put("createdAtEpochMs", a.createdAtEpochMs)
                },
            )
        }
    }

    private fun decodeAccounts(arr: JSONArray): List<AccountEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        AccountEntity(
            id = o.getString("id"),
            name = o.optString("name", ""),
            onboardingName = o.optString("onboardingName", ""),
            subtitle = o.optString("subtitle", ""),
            glyphKey = o.optString("glyphKey", "BANK_HALL"),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            balanceCents = o.optLong("balanceCents", 0L),
            onboardingBalanceCents = o.optLong("onboardingBalanceCents", 0L),
            isCreditCard = o.optBoolean("isCreditCard", false),
            showInOnboarding = o.optBoolean("showInOnboarding", true),
            sortOrder = o.optInt("sortOrder", i),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun encodeEvents(list: List<LifeEventEntity>) = JSONArray().apply {
        list.forEach { e ->
            put(
                JSONObject().apply {
                    put("id", e.id)
                    put("name", e.name)
                    put("isDefault", e.isDefault)
                    put("dateLocationSubtitle", e.dateLocationSubtitle)
                    put("glyphKey", e.glyphKey)
                    put("toneKey", e.toneKey)
                    put("budgetCents", e.budgetCents)
                    put("durationDays", e.durationDays)
                    put("createdAtEpochMs", e.createdAtEpochMs)
                    put("startDateIso", e.startDateIso ?: JSONObject.NULL)
                    put("endDateIso", e.endDateIso ?: JSONObject.NULL)
                    put("iconKind", e.iconKind)
                    put("iconValue", e.iconValue)
                },
            )
        }
    }

    private fun decodeEvents(arr: JSONArray): List<LifeEventEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        LifeEventEntity(
            id = o.getString("id"),
            name = o.optString("name", ""),
            isDefault = o.optBoolean("isDefault", false),
            dateLocationSubtitle = o.optString("dateLocationSubtitle", ""),
            glyphKey = o.optString("glyphKey", "SPARKLE_STAR"),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            budgetCents = o.optLong("budgetCents", 200_000L),
            durationDays = o.optInt("durationDays", 30),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
            startDateIso = o.optNullableString("startDateIso"),
            endDateIso = o.optNullableString("endDateIso"),
            iconKind = o.optString("iconKind", "GLYPH"),
            iconValue = o.optString("iconValue", ""),
        )
    }

    private fun encodeCategories(list: List<CategoryEntity>) = JSONArray().apply {
        list.forEach { c ->
            put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("kind", c.kind)
                    put("statsGroup", c.statsGroup)
                    put("glyphKey", c.glyphKey)
                    put("toneKey", c.toneKey)
                    put("isPreset", c.isPreset)
                    put("sortOrder", c.sortOrder)
                    put("isArchived", c.isArchived)
                    put("createdAtEpochMs", c.createdAtEpochMs)
                    put("parentId", c.parentId ?: JSONObject.NULL)
                    put("stickerKind", c.stickerKind)
                    put("stickerValue", c.stickerValue)
                    put("nodeType", c.nodeType)
                },
            )
        }
    }

    private fun decodeCategories(arr: JSONArray): List<CategoryEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        val parentId = o.optNullableString("parentId")
        CategoryEntity(
            id = o.getString("id"),
            name = o.optString("name", ""),
            kind = o.optString("kind", "EXPENSE"),
            statsGroup = o.optString("statsGroup", ""),
            glyphKey = o.optString("glyphKey", "MORE_DOTS"),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            isPreset = o.optBoolean("isPreset", false),
            sortOrder = o.optInt("sortOrder", i),
            isArchived = o.optBoolean("isArchived", false),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
            parentId = parentId,
            stickerKind = o.optString("stickerKind", "GLYPH"),
            stickerValue = o.optString("stickerValue", ""),
            nodeType = o.optString("nodeType", if (parentId.isNullOrBlank()) "CATEGORY" else "GENERIC"),
        )
    }

    private fun encodeProducts(list: List<MerchantProductEntity>) = JSONArray().apply {
        list.forEach { p ->
            put(
                JSONObject().apply {
                    put("id", p.id)
                    put("merchantCategoryId", p.merchantCategoryId)
                    put("name", p.name)
                    put("defaultPriceCents", p.defaultPriceCents ?: JSONObject.NULL)
                    put("stickerKind", p.stickerKind)
                    put("stickerValue", p.stickerValue)
                    put("usageCount", p.usageCount)
                    put("lastUsedAtEpochMs", p.lastUsedAtEpochMs)
                    put("isPreset", p.isPreset)
                    put("isArchived", p.isArchived)
                    put("createdAtEpochMs", p.createdAtEpochMs)
                },
            )
        }
    }

    private fun decodeProducts(arr: JSONArray): List<MerchantProductEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        MerchantProductEntity(
            id = o.getString("id"),
            merchantCategoryId = o.getString("merchantCategoryId"),
            name = o.optString("name", ""),
            defaultPriceCents = if (o.isNull("defaultPriceCents")) null else o.optLong("defaultPriceCents"),
            stickerKind = o.optString("stickerKind", "GLYPH"),
            stickerValue = o.optString("stickerValue", ""),
            usageCount = o.optInt("usageCount", 0),
            lastUsedAtEpochMs = o.optLong("lastUsedAtEpochMs", 0L),
            isPreset = o.optBoolean("isPreset", false),
            isArchived = o.optBoolean("isArchived", false),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun encodeTransactions(list: List<TransactionEntity>) = JSONArray().apply {
        list.forEach { t ->
            put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("kind", t.kind)
                    put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("categoryName", t.categoryName)
                    put("statsGroup", t.statsGroup)
                    put("glyphKey", t.glyphKey)
                    put("toneKey", t.toneKey)
                    put("accountId", t.accountId ?: JSONObject.NULL)
                    put("accountName", t.accountName)
                    put("targetAccountId", t.targetAccountId ?: JSONObject.NULL)
                    put("eventId", t.eventId ?: JSONObject.NULL)
                    put("amountCents", t.amountCents)
                    put("timestampEpochMs", t.timestampEpochMs)
                    put("timeOrDateLabel", t.timeOrDateLabel)
                    put("dateGroupLabel", t.dateGroupLabel)
                    put("isToday", t.isToday)
                    put("inCurrentMonth", t.inCurrentMonth)
                    put("note", t.note)
                    put("stickerKind", t.stickerKind)
                    put("stickerValue", t.stickerValue)
                },
            )
        }
    }

    private fun decodeTransactions(arr: JSONArray): List<TransactionEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        TransactionEntity(
            id = o.getString("id"),
            title = o.optString("title", ""),
            kind = o.optString("kind", "EXPENSE"),
            categoryId = o.optNullableString("categoryId"),
            categoryName = o.optString("categoryName", ""),
            statsGroup = o.optString("statsGroup", ""),
            glyphKey = o.optString("glyphKey", "MORE_DOTS"),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            accountId = o.optNullableString("accountId"),
            accountName = o.optString("accountName", ""),
            targetAccountId = o.optNullableString("targetAccountId"),
            eventId = o.optNullableString("eventId"),
            amountCents = o.optLong("amountCents", 0L),
            timestampEpochMs = o.optLong("timestampEpochMs", System.currentTimeMillis()),
            timeOrDateLabel = o.optString("timeOrDateLabel", ""),
            dateGroupLabel = o.optString("dateGroupLabel", ""),
            isToday = o.optBoolean("isToday", false),
            inCurrentMonth = o.optBoolean("inCurrentMonth", true),
            note = o.optString("note", ""),
            stickerKind = o.optString("stickerKind", "GLYPH"),
            stickerValue = o.optString("stickerValue", ""),
        )
    }

    private fun encodeItems(list: List<TransactionItemEntity>) = JSONArray().apply {
        list.forEach { itRec ->
            put(
                JSONObject().apply {
                    put("id", itRec.id)
                    put("transactionId", itRec.transactionId)
                    put("name", itRec.name)
                    put("quantity", itRec.quantity)
                    put("unitPriceCents", itRec.unitPriceCents)
                    put("subtotalCents", itRec.subtotalCents)
                    put("note", itRec.note)
                    put("sortOrder", itRec.sortOrder)
                    put("categoryId", itRec.categoryId)
                    put("categoryName", itRec.categoryName)
                    put("statsGroup", itRec.statsGroup)
                    put("glyphKey", itRec.glyphKey)
                    put("toneKey", itRec.toneKey)
                    put("stickerKind", itRec.stickerKind)
                    put("stickerValue", itRec.stickerValue)
                    put("productId", itRec.productId ?: JSONObject.NULL)
                },
            )
        }
    }

    private fun decodeItems(arr: JSONArray): List<TransactionItemEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        TransactionItemEntity(
            id = o.getString("id"),
            transactionId = o.getString("transactionId"),
            name = o.optString("name", ""),
            quantity = o.optInt("quantity", 1),
            unitPriceCents = o.optLong("unitPriceCents", 0L),
            subtotalCents = o.optLong("subtotalCents", 0L),
            note = o.optString("note", ""),
            sortOrder = o.optInt("sortOrder", i),
            categoryId = o.optString("categoryId", ""),
            categoryName = o.optString("categoryName", ""),
            statsGroup = o.optString("statsGroup", ""),
            glyphKey = o.optString("glyphKey", "SHOPPING_BAG"),
            toneKey = o.optString("toneKey", "SHOPPING_AMBER"),
            stickerKind = o.optString("stickerKind", "GLYPH"),
            stickerValue = o.optString("stickerValue", ""),
            productId = o.optNullableString("productId"),
        )
    }

    private fun encodeAttachments(list: List<TransactionAttachmentEntity>) = JSONArray().apply {
        list.forEach { a ->
            put(
                JSONObject().apply {
                    put("id", a.id)
                    put("transactionId", a.transactionId)
                    put("relativePath", a.relativePath)
                    put("caption", a.caption)
                    put("sortOrder", a.sortOrder)
                    put("createdAtEpochMs", a.createdAtEpochMs)
                },
            )
        }
    }

    private fun decodeAttachments(arr: JSONArray): List<TransactionAttachmentEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        TransactionAttachmentEntity(
            id = o.getString("id"),
            transactionId = o.getString("transactionId"),
            relativePath = o.getString("relativePath"),
            caption = o.optString("caption", ""),
            sortOrder = o.optInt("sortOrder", i),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun encodeQuickTemplates(list: List<QuickTemplateEntity>) = JSONArray().apply {
        list.forEach { q ->
            put(
                JSONObject().apply {
                    put("id", q.id)
                    put("title", q.title)
                    put("subtitle", q.subtitle)
                    put("categoryName", q.categoryName)
                    put("accountName", q.accountName)
                    put("amountCents", q.amountCents)
                    put("glyphKey", q.glyphKey)
                    put("toneKey", q.toneKey)
                    put("stickerKind", q.stickerKind)
                    put("stickerValue", q.stickerValue)
                    put("sortOrder", q.sortOrder)
                    put("createdAtEpochMs", q.createdAtEpochMs)
                },
            )
        }
    }

    private fun decodeQuickTemplates(arr: JSONArray): List<QuickTemplateEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        QuickTemplateEntity(
            id = o.getString("id"),
            title = o.optString("title", ""),
            subtitle = o.optString("subtitle", ""),
            categoryName = o.optString("categoryName", ""),
            accountName = o.optString("accountName", ""),
            amountCents = o.optLong("amountCents", 0L),
            glyphKey = o.optString("glyphKey", "MORE_DOTS"),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            stickerKind = o.optString("stickerKind", "GLYPH"),
            stickerValue = o.optString("stickerValue", ""),
            sortOrder = o.optInt("sortOrder", i),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun encodeCustomEventIcons(list: List<CustomEventIconEntity>) = JSONArray().apply {
        list.forEach { ic ->
            put(
                JSONObject().apply {
                    put("id", ic.id)
                    put("label", ic.label)
                    put("iconKind", ic.iconKind)
                    put("iconValue", ic.iconValue)
                    put("toneKey", ic.toneKey)
                    put("sortOrder", ic.sortOrder)
                    put("createdAtEpochMs", ic.createdAtEpochMs)
                },
            )
        }
    }

    private fun decodeCustomEventIcons(arr: JSONArray): List<CustomEventIconEntity> = (0 until arr.length()).map { i ->
        val o = arr.getJSONObject(i)
        CustomEventIconEntity(
            id = o.getString("id"),
            label = o.optString("label", ""),
            iconKind = o.optString("iconKind", "EMOJI_TEXT"),
            iconValue = o.optString("iconValue", ""),
            toneKey = o.optString("toneKey", "PRIMARY_CONTAINER"),
            sortOrder = o.optInt("sortOrder", i),
            createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
        )
    }

    private fun encodeProfile(p: UserProfileData) = JSONObject().apply {
        put("nickname", p.nickname)
        put("avatarUri", p.avatarUri ?: JSONObject.NULL)
        put("defaultEventName", p.defaultEventName)
        put("currencyCode", p.currencyCode)
        put("pendingLiabilityCents", p.pendingLiabilityCents)
        put("onboardingCompleted", p.onboardingCompleted)
        put("hideAssetsByDefault", p.hideAssetsByDefault)
        put("hideMonthlyExpenseByDefault", p.hideMonthlyExpenseByDefault)
    }

    private fun decodeProfile(o: JSONObject?): UserProfileData {
        if (o == null) return UserProfileData(onboardingCompleted = true)
        return UserProfileData(
            nickname = o.optString("nickname", ""),
            avatarUri = o.optNullableString("avatarUri"),
            defaultEventName = o.optString("defaultEventName", "我的日常"),
            currencyCode = o.optString("currencyCode", "CNY"),
            pendingLiabilityCents = o.optLong("pendingLiabilityCents", 0L),
            onboardingCompleted = true,
            hideAssetsByDefault = o.optBoolean("hideAssetsByDefault", true),
            hideMonthlyExpenseByDefault = o.optBoolean("hideMonthlyExpenseByDefault", false),
        )
    }

    private fun encodeTheme(t: ThemeConfigData) = JSONObject().apply {
        put("appearanceModeKey", t.appearanceModeKey)
        put("presetKey", t.presetKey)
        put("useCustomSeed", t.useCustomSeed)
        put("customHue", t.customHue.toDouble())
        put("useDynamicColor", t.useDynamicColor)
    }

    private fun decodeTheme(o: JSONObject?): ThemeConfigData {
        if (o == null) return ThemeConfigData()
        return ThemeConfigData(
            appearanceModeKey = o.optString("appearanceModeKey", "LIGHT"),
            presetKey = o.optString("presetKey", "NORDIC_TEAL"),
            useCustomSeed = o.optBoolean("useCustomSeed", false),
            customHue = o.optDouble("customHue", 186.0).toFloat(),
            useDynamicColor = o.optBoolean("useDynamicColor", false),
        )
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    companion object {
        private const val MAGIC = "CNTLBKP1"
        private const val PROTOCOL_VERSION = 1
        private const val SCHEMA_VERSION = 7
        private const val KDF_ITERATIONS = 210_000
        private const val SALT_LEN = 32
        private const val IV_LEN = 12
        private const val HEADER_LEN = 8 + 2 + 4 + SALT_LEN + IV_LEN // 58 bytes
        private const val GCM_TAG_BITS = 128
        private const val EMPTY_PASSWORD_KEY_MATERIAL = "centlore.no_passphrase.v1.static_key"
        private val MEDIA_SUBDIRS = listOf("attachments", "event_photos", "stickers", "avatars")
    }
}
