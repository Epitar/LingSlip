package com.lingslip.app.data

import android.content.Context
import android.net.Uri
import com.lingslip.app.LingSlipApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class BackupPreview(
    val createdAt: String,
    val appVersion: String,
    val counts: Map<String, Int>,
    val fileCount: Int,
    val encrypted: Boolean,
    val tempDir: File
)

/**
 * 全量备份：数据库 + 附件 + 字体 + 设置。
 * 备份为 ZIP；可选 AES-256-GCM 密码加密（PBKDF2-HMAC-SHA256 派生密钥），
 * 加密文件头为 "GZLB1" + salt(16) + iv(12) + ciphertext。
 * 全部为离线实现，不依赖任何网络服务。
 */
class BackupManager(private val context: Context) {

    suspend fun export(
        uri: Uri,
        password: String?,
        app: LingSlipApp,
        settings: AppSettings
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val dbFile = context.getDatabasePath(AppDatabase.NAME)
            check(dbFile.exists()) { "数据库文件不存在" }
            // 合并 WAL，保证备份中的数据库是完整快照
            runCatching {
                app.database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            }

            val tempZip = File(context.cacheDir, "lingslip_export.zip")
            if (tempZip.exists()) tempZip.delete()
            val stats = app.repository.stats()
            ZipOutputStream(BufferedOutputStream(FileOutputStream(tempZip))).use { zip ->
                val now = System.currentTimeMillis()
                val manifest = JSONObject().apply {
                    put("format", "lingslip-backup")
                    put("version", 1)
                    put("createdAt", now)
                    put("appVersion", app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.0.0")
                    put("encrypted", password.isNullOrEmpty().not())
                    put("database", "database/lingslip.db")
                    put("counts", JSONObject().apply {
                        put("teachers", stats.teachers)
                        put("patients", stats.patients)
                        put("records", stats.records)
                        put("templates", stats.templates)
                        put("tags", stats.tags)
                    })
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("database/lingslip.db"))
                dbFile.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()

                app.files.attachmentsDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        zip.putNextEntry(ZipEntry("attachments/" + file.name))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                app.files.fontsDir.listFiles()?.forEach { file ->
                    if (file.isFile) {
                        zip.putNextEntry(ZipEntry("fonts/" + file.name))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                val recordsDir = File(app.filesDir, "records")
                if (recordsDir.exists()) {
                    recordsDir.walkTopDown().filter { it.isFile }.forEach { file ->
                        val rel = file.relativeTo(recordsDir).path.replace(File.separatorChar, '/')
                        zip.putNextEntry(ZipEntry("records/" + rel))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }

                val settingsJson = JSONObject().apply {
                    put("themeFamily", settings.themeFamily)
                    put("themePreset", settings.themePreset)
                    put("darkMode", settings.darkMode)
                    put("fontFile", settings.fontFile ?: "")
                    put("uiFontFile", settings.uiFontFile ?: "")
                    put("editorFontFile", settings.editorFontFile ?: "")
                    put("uiFontScale", settings.uiFontScale.toDouble())
                    put("editorFontScale", settings.editorFontScale.toDouble())
                    put("trashDays", settings.trashDays)
                    put("timeFormat", settings.timeFormat)
                    put("toolOrder", settings.toolOrder)
                }
                zip.putNextEntry(ZipEntry("settings.json"))
                zip.write(settingsJson.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            var written = 0L
            if (password.isNullOrEmpty()) {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    tempZip.inputStream().use { it.copyTo(output) }
                    written = tempZip.length()
                } ?: error("无法写入所选位置")
            } else {
                val encrypted = encrypt(tempZip.readBytes(), password)
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(encrypted)
                    written = encrypted.size.toLong()
                } ?: error("无法写入所选位置")
            }
            tempZip.delete()
            written
        }
    }

    /** 读取并解包备份到缓存目录，返回预览信息；不解动现有数据。 */
    suspend fun stageImport(uri: Uri, password: String?): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val payload: File = File(context.cacheDir, "lingslip_import_payload.bin")
            if (payload.exists()) payload.delete()
            context.contentResolver.openInputStream(uri)?.use { input ->
                payload.outputStream().use { output -> input.copyTo(output) }
            } ?: error("无法读取所选文件")

            val header = ByteArray(5)
            val read = payload.inputStream().use { it.read(header) }
            val encrypted = read == 5 && String(header, Charsets.US_ASCII) == "GZLB1"

            val zipFile = File(context.cacheDir, "lingslip_import.zip")
            if (zipFile.exists()) zipFile.delete()

            if (encrypted) {
                val plain = decrypt(payload.readBytes(), password ?: "")
                    ?: error("密码错误或备份文件已损坏")
                zipFile.writeBytes(plain)
            } else {
                payload.copyTo(zipFile, overwrite = true)
            }
            payload.delete()

            val dir = File(context.cacheDir, "import_stage")
            if (dir.exists()) dir.deleteRecursively()
            dir.mkdirs()

            var fileCount = 0
            unzip(zipFile, dir) { fileCount++ }
            zipFile.delete()

            val manifestFile = File(dir, "manifest.json")
            require(manifestFile.exists()) { "不是有效的青苓笺备份（缺少 manifest.json）" }
            val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
            val fmt = manifest.optString("format")
            require(fmt == "lingslip-backup") { "备份格式不受支持" }
            val dbCandidates = listOf(manifest.optString("database", ""), "database/lingslip.db")
            require(dbCandidates.any { File(dir, it).exists() }) { "备份中缺少数据库文件" }

            val countsJson = manifest.optJSONObject("counts")
            val counts = buildMap {
                listOf("teachers", "patients", "records", "templates", "tags").forEach { key ->
                    if (countsJson != null && countsJson.has(key)) put(key, countsJson.getInt(key))
                }
            }
            val createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
                .format(Date(manifest.optLong("createdAt", System.currentTimeMillis())))

            BackupPreview(
                createdAt = createdAt,
                appVersion = manifest.optString("appVersion", "未知"),
                counts = counts,
                fileCount = fileCount,
                encrypted = encrypted,
                tempDir = dir
            )
        }
    }

    /** 将已解包的备份覆盖写入应用；随后重建数据库实例。 */
    suspend fun applyImport(app: LingSlipApp, preview: BackupPreview): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = preview.tempDir
            val stagedDb = listOf("database/lingslip.db")
                .map { File(dir, it) }.firstOrNull { it.exists() }
            require(stagedDb != null) { "备份数据库缺失" }

            val dbFile = context.getDatabasePath(AppDatabase.NAME)
            dbFile.parentFile?.mkdirs()

            app.database.close()
            // 清理旧 WAL/SHM，避免与覆盖后的数据库不一致
            File(dbFile.path + "-wal").delete()
            File(dbFile.path + "-shm").delete()
            File(dbFile.path + "-journal").delete()

            val tempDb = File(dbFile.path + ".import")
            stagedDb.copyTo(tempDb, overwrite = true)
            if (dbFile.exists()) dbFile.delete()
            require(tempDb.renameTo(dbFile)) { "写入数据库失败" }

            app.files.attachmentsDir.listFiles()?.forEach { it.deleteRecursively() }
            File(dir, "attachments").listFiles()?.forEach { it.copyTo(File(app.files.attachmentsDir, it.name), overwrite = true) }

            app.files.fontsDir.listFiles()?.forEach { it.deleteRecursively() }
            File(dir, "fonts").listFiles()?.forEach { it.copyTo(File(app.files.fontsDir, it.name), overwrite = true) }

            val recordsDir = File(app.filesDir, "records")
            File(dir, "records").takeIf { it.exists() }?.let { staged ->
                recordsDir.deleteRecursively()
                staged.copyRecursively(recordsDir, overwrite = true)
            }

            File(dir, "settings.json").takeIf { it.exists() }?.let { settingsFile ->
                val json = JSONObject(settingsFile.readText(Charsets.UTF_8))
                val family = json.optString("themeFamily", "MONET")
                val preset = json.optString("themePreset", "waterlily")
                val dark = json.optInt("darkMode", 0)
                val font = json.optString("fontFile", "").ifBlank { null }
                app.settings.setThemeFamily(family)
                app.settings.setThemePreset(preset)
                app.settings.setDarkMode(dark)
                val legacyFont = font?.takeIf { app.files.fontFile(it).exists() }
                val uiFont = json.optString("uiFontFile", "").ifBlank { font ?: "" }
                    .takeIf { it.isNotBlank() && app.files.fontFile(it).exists() }
                val editorFont = json.optString("editorFontFile", "").ifBlank { font ?: "" }
                    .takeIf { it.isNotBlank() && app.files.fontFile(it).exists() }
                app.settings.setFontFile(legacyFont)
                app.settings.setUiFontFile(uiFont)
                app.settings.setEditorFontFile(editorFont)
                app.settings.setUiFontScale(json.optDouble("uiFontScale", 1.0).toFloat())
                app.settings.setEditorFontScale(json.optDouble("editorFontScale", 1.0).toFloat())
                app.settings.setTrashDays(json.optInt("trashDays", 30))
                app.settings.setTimeFormat(json.optString("timeFormat", "yyyy-MM-dd HH:mm"))
                app.settings.setToolOrder(json.optString("toolOrder", DEFAULT_TOOL_ORDER))
            }

            app.reloadData()
            dir.deleteRecursively()
            Unit
        }
    }

    fun discard(preview: BackupPreview) {
        runCatching { preview.tempDir.deleteRecursively() }
    }

    // ---------- ZIP ----------

    private fun unzip(zipFile: File, targetDir: File, onFile: () -> Unit) {
        val root = targetDir.canonicalFile
        ZipInputStream(BufferedInputStream(zipFile.inputStream())).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name.isNotBlank() && !name.endsWith("/")) {
                    val outFile = File(root, name).canonicalFile
                    require(outFile.path.startsWith(root.path + File.separator)) { "备份包含非法路径" }
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { output -> zip.copyTo(output) }
                    onFile()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    }

    // ---------- 加密 ----------

    private fun encrypt(plain: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)
        return "GZLB1".toByteArray(Charsets.US_ASCII) + salt + iv + encrypted
    }

    private fun decrypt(data: ByteArray, password: String): ByteArray? {
        if (data.size < 5 + 16 + 12) return null
        if (String(data.copyOfRange(0, 5), Charsets.US_ASCII) != "GZLB1") return null
        val salt = data.copyOfRange(5, 21)
        val iv = data.copyOfRange(21, 33)
        val cipherText = data.copyOfRange(33, data.size)
        return runCatching {
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(cipherText)
        }.getOrNull()
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val encoded = factory.generateSecret(spec).encoded
        return SecretKeySpec(encoded, "AES")
    }
}
