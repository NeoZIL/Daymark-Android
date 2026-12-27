package dev.neozil.daymark.data

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class BackupExportSummary(
    val archiveBytes: Long,
    val archiveSha256: String,
    val databaseCount: Int,
    val tableCount: Int,
    val recordCount: Long,
    val verifiedAtMillis: Long,
    val persistentReadPermission: Boolean
)

/**
 * Export-only protection layer for the pre-Room databases.
 *
 * This class never changes, renames or deletes a source database. Callers must close
 * every SQLiteOpenHelper before invoking exportToUri so that no app write can race
 * the raw database-file snapshot. The resulting archive is checksum-verified in the
 * cache, written to the user-selected URI, and read back before success is returned.
 */
object LegacyBackupManager {
    private const val FORMAT_ID = "daymark-legacy-backup"
    private const val FORMAT_VERSION = 1
    private const val PREFERENCES_NAME = "daymark_preferences"
    private const val PREFERENCES_ENTRY = "preferences/daymark_preferences.json"
    private const val MAX_ARCHIVE_BYTES = 512L * 1024L * 1024L
    private const val MAX_MANIFEST_BYTES = 1L * 1024L * 1024L
    private const val MAX_DATABASE_BYTES = 256L * 1024L * 1024L
    private const val MAX_PREFERENCES_BYTES = 10L * 1024L * 1024L

    private val databaseNames = listOf(
        "daymark.db",
        "daymark_sleep.db",
        "daymark_activity_sessions.db",
        "daymark_wellness.db"
    )

    private data class Snapshot(
        val name: String,
        val file: File,
        val schemaVersion: Int,
        val tableCounts: Map<String, Long>,
        val sha256: String
    ) {
        val recordCount: Long get() = tableCounts.values.sum()
    }

    /**
     * Creates a complete archive in app cache, writes it to [destination], then
     * reads the selected destination back and compares SHA-256 before returning.
     */
    @Throws(IOException::class)
    fun exportToUri(context: Context, destination: Uri): BackupExportSummary {
        val appContext = context.applicationContext
        val archive = createVerifiedArchive(appContext)
        val expectedHash = sha256(FileInputStream(archive))
        val byteCount = archive.length()
        try {
            if (byteCount <= 0L || byteCount > MAX_ARCHIVE_BYTES) {
                throw IOException("The generated backup is empty or exceeds the supported 512 MB limit.")
            }
            val output = appContext.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("The selected destination could not be opened for writing.")
            output.use { stream ->
                FileInputStream(archive).use { input ->
                    val copied = LegacyRestoreManager.copyBounded(
                        input, stream, MAX_ARCHIVE_BYTES, "Generated backup archive"
                    )
                    if (copied != byteCount) throw IOException("Generated backup size changed during export.")
                }
                stream.flush()
            }

            val input = appContext.contentResolver.openInputStream(destination)
                ?: throw IOException("The destination was written, but could not be reopened for verification.")
            val actualHash = input.use {
                sha256Bounded(it, byteCount, MAX_ARCHIVE_BYTES, "Saved backup destination")
            }
            if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                throw IOException("Backup verification failed: the saved file does not match the generated archive.")
            }

            val manifest = ZipFile(archive).use(::readManifest)
            val persistedReadPermission = runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    destination,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                true
            }.getOrDefault(false)
            val verifiedAt = System.currentTimeMillis()
            val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            val metadataSaved = preferences.edit()
                .putBoolean("data_last_verified_backup_uri_read_persisted", persistedReadPermission)
                .putLong("data_last_verified_backup_at", verifiedAt)
                .putString("data_last_verified_backup_source_fingerprint", manifest.getString("sourceFingerprint"))
                .putString("data_last_verified_backup_archive_sha256", actualHash)
                .putString("data_last_verified_backup_uri", destination.toString())
                .commit()
            if (!metadataSaved) {
                throw IOException("The backup file was verified, but the local backup verification record could not be saved.")
            }
            return BackupExportSummary(
                archiveBytes = byteCount,
                archiveSha256 = actualHash,
                databaseCount = manifest.getInt("databaseCount"),
                tableCount = manifest.getInt("tableCount"),
                recordCount = manifest.getLong("recordCount"),
                verifiedAtMillis = verifiedAt,
                persistentReadPermission = persistedReadPermission
            )
        } finally {
            archive.delete()
        }
    }

    /**
     * Reopens the user-selected backup at migration time. A saved success timestamp
     * alone is insufficient: the URI must still be readable, the whole archive must
     * pass entry/checksum validation, and its manifest fingerprint must match the
     * fingerprint recorded when the app verified the destination.
     */
    @Throws(IOException::class)
    internal fun verifyLastBackup(context: Context): JSONObject {
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val uriString = preferences.getString("data_last_verified_backup_uri", null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IOException("The last verified backup location is missing. Create a new backup before migration.")
        val expectedArchiveHash = preferences.getString("data_last_verified_backup_archive_sha256", null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IOException("The last verified backup checksum is missing. Create a new backup before migration.")
        val expectedSourceFingerprint = preferences.getString("data_last_verified_backup_source_fingerprint", null)
            ?.takeIf { it.isNotBlank() }
            ?: throw IOException("The last verified backup source fingerprint is missing. Create a new backup before migration.")
        if (!preferences.getBoolean("data_last_verified_backup_uri_read_persisted", false)) {
            throw IOException("The selected document provider did not grant persistent read access. Create a backup in a location that permits later verification before migration.")
        }

        val archive = File.createTempFile("daymark-backup-verify-", ".daymarkbackup", appContext.cacheDir)
        try {
            val uri = Uri.parse(uriString)
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IOException("The last backup file is no longer accessible. Select or create a readable backup before migration.")
            input.use { source ->
                FileOutputStream(archive).use { destination ->
                    LegacyRestoreManager.copyBounded(
                        source, destination, MAX_ARCHIVE_BYTES, "Previously verified backup archive"
                    )
                }
            }
            if (archive.length() <= 0L || archive.length() > MAX_ARCHIVE_BYTES) {
                throw IOException("The previously verified backup archive is empty or exceeds the supported 512 MB limit.")
            }

            val actualArchiveHash = sha256(FileInputStream(archive))
            if (!actualArchiveHash.equals(expectedArchiveHash, ignoreCase = true)) {
                throw IOException("The last backup file checksum has changed. Migration was blocked.")
            }

            verifyArchive(archive)
            val manifest = ZipFile(archive).use(::readManifest)
            if (manifest.optString("format") != FORMAT_ID ||
                manifest.optInt("formatVersion") != FORMAT_VERSION
            ) {
                throw IOException("The last backup format is not supported for migration.")
            }
            if (manifest.optString("applicationId") != appContext.packageName) {
                throw IOException("The selected backup belongs to a different application.")
            }
            val databaseEntries = manifest.optJSONArray("databases")
                ?: throw IOException("The backup manifest has no database inventory.")
            val actualDatabaseFiles = buildSet {
                for (index in 0 until databaseEntries.length()) {
                    add(databaseEntries.getJSONObject(index).optString("file"))
                }
            }
            val requiredDatabaseFiles = databaseNames.map { "databases/$it" }.toSet()
            if (databaseEntries.length() != databaseNames.size || actualDatabaseFiles != requiredDatabaseFiles) {
                throw IOException("The backup does not contain all four required Daymark databases.")
            }
            if (!manifest.optString("sourceFingerprint").equals(expectedSourceFingerprint, ignoreCase = true)) {
                throw IOException("The last backup manifest does not match the recorded source fingerprint.")
            }
            return manifest
        } finally {
            archive.delete()
        }
    }

    /**
     * Creates and independently verifies the ZIP in private cache. Exposed for
     * instrumentation tests; it never mutates the actual database files.
     */
    @Throws(IOException::class)
    internal fun createVerifiedArchive(context: Context): File {
        val appContext = context.applicationContext
        val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

        // Synchronize pending apply() writes before snapshotting user preferences.
        if (!preferences.edit().commit()) {
            throw IOException("Unable to flush app preferences before backup.")
        }
        val userPreferences = preferences.all.filterKeys { !it.startsWith("data_last_verified_backup_") }

        val snapshots = mutableListOf<Snapshot>()
        for (databaseName in databaseNames) {
            val source = appContext.getDatabasePath(databaseName)
            if (!source.exists()) {
                throw IOException("The required Daymark database $databaseName is missing. No partial backup was created.")
            }
            if (!source.isFile || source.length() <= 0L) {
                throw IOException("The local database $databaseName is empty or unreadable. No backup was created.")
            }

            val wal = File(source.parentFile, source.name + "-wal")
            val journal = File(source.parentFile, source.name + "-journal")
            if (journal.exists() && journal.length() > 0L) {
                throw IOException("The $databaseName database has an unfinished journal. Close Daymark and retry the backup.")
            }
            if (wal.exists() && wal.length() > 0L) {
                throw IOException("The $databaseName database still has a write-ahead log after database handles were closed. No partial snapshot was created.")
            }

            val schemaAndCounts = inspectDatabase(source)
            snapshots += Snapshot(
                name = databaseName,
                file = source,
                schemaVersion = schemaAndCounts.first,
                tableCounts = schemaAndCounts.second,
                sha256 = sha256(FileInputStream(source))
            )
        }

        if (snapshots.isEmpty()) {
            throw IOException("No Daymark databases were found. The app data was not changed.")
        }

        val preferencesBytes = encodePreferences(userPreferences).toByteArray(Charsets.UTF_8)
        val preferencesHash = sha256(preferencesBytes)
        val sourceFingerprint = buildSourceFingerprint(snapshots, preferencesHash)
        val totalTables = snapshots.sumOf { it.tableCounts.size }
        val totalRecords = snapshots.sumOf { it.recordCount }
        val manifest = JSONObject().apply {
            put("format", FORMAT_ID)
            put("formatVersion", FORMAT_VERSION)
            put("createdAt", Instant.now().toString())
            put("createdAtEpochMillis", System.currentTimeMillis())
            put("applicationId", appContext.packageName)
            val packageInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            put("appVersionName", packageInfo.versionName ?: "unknown")
            val versionCode = if (android.os.Build.VERSION.SDK_INT >= 28) {
                packageInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toLong()
            }
            put("appVersionCode", versionCode)
            put("databaseCount", snapshots.size)
            put("tableCount", totalTables)
            put("recordCount", totalRecords)
            put("preferencesEntryCount", userPreferences.size)
            put("sourceFingerprint", sourceFingerprint)
            put("checksumAlgorithm", "SHA-256")
            put("databases", JSONArray().apply {
                snapshots.forEach { snapshot ->
                    put(JSONObject().apply {
                        put("file", "databases/${snapshot.name}")
                        put("schemaVersion", snapshot.schemaVersion)
                        put("bytes", snapshot.file.length())
                        put("sha256", snapshot.sha256)
                        put("recordCount", snapshot.recordCount)
                        put("tables", JSONObject().apply {
                            snapshot.tableCounts.forEach { (table, count) -> put(table, count) }
                        })
                    })
                }
            })
            put("preferences", JSONObject().apply {
                put("file", "preferences/daymark_preferences.json")
                put("bytes", preferencesBytes.size)
                put("sha256", preferencesHash)
            })
        }

        val archive = File.createTempFile("daymark-backup-", ".daymarkbackup", appContext.cacheDir)
        try {
            ZipOutputStream(FileOutputStream(archive)).use { zip ->
                snapshots.forEach { snapshot ->
                    zip.putNextEntry(ZipEntry("databases/${snapshot.name}"))
                    FileInputStream(snapshot.file).use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                zip.putNextEntry(ZipEntry("preferences/daymark_preferences.json"))
                zip.write(preferencesBytes)
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            verifyArchive(archive)
            return archive
        } catch (error: Exception) {
            archive.delete()
            if (error is IOException) throw error
            throw IOException("The Daymark backup archive could not be created or verified.", error)
        }
    }

    /**
     * Recomputes the fingerprint after all legacy helpers have been closed.
     * Backup metadata keys are excluded so recording a verified backup cannot
     * invalidate its own source fingerprint.
     */
    internal fun currentSourceFingerprint(context: Context): String {
        val appContext = context.applicationContext
        val snapshots = databaseNames.map { name ->
            val file = appContext.getDatabasePath(name)
            if (!file.exists() || !file.isFile || file.length() <= 0L) {
                throw IOException("Required legacy database $name is missing.")
            }
            val wal = File(file.parentFile, file.name + "-wal")
            val journal = File(file.parentFile, file.name + "-journal")
            if ((wal.exists() && wal.length() > 0L) || (journal.exists() && journal.length() > 0L)) {
                throw IOException("Legacy database $name is not quiescent. Close the app's database handles before migration.")
            }
            val schemaAndCounts = inspectDatabase(file)
            Snapshot(
                name = name,
                file = file,
                schemaVersion = schemaAndCounts.first,
                tableCounts = schemaAndCounts.second,
                sha256 = sha256(FileInputStream(file))
            )
        }
        val preferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val userValues = preferences.all.filterKeys { !it.startsWith("data_last_verified_backup_") }
        val preferenceHash = sha256(encodePreferences(userValues).toByteArray(Charsets.UTF_8))
        return buildSourceFingerprint(snapshots, preferenceHash)
    }

    private fun buildSourceFingerprint(snapshots: List<Snapshot>, preferencesHash: String): String {
        val canonical = buildString {
            snapshots.sortedBy { it.name }.forEach { append(it.name).append(':').append(it.sha256).append('\n') }
            append("preferences:").append(preferencesHash)
        }
        return sha256(canonical.toByteArray(Charsets.UTF_8))
    }

    private fun inspectDatabase(file: File): Pair<Int, Map<String, Long>> {
        val database = try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } catch (error: Exception) {
            throw IOException("The local database ${file.name} could not be opened safely.", error)
        }
        database.use { db ->
            val integrity = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "no result"
            }
            if (!integrity.equals("ok", ignoreCase = true)) {
                throw IOException("The ${file.name} database failed its integrity check: $integrity. No backup was reported successful.")
            }

            val tables = mutableListOf<String>()
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata' ORDER BY name",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) tables += cursor.getString(0)
            }

            val counts = linkedMapOf<String, Long>()
            tables.forEach { table ->
                val quotedTable = "\"" + table.replace("\"", "\"\"") + "\""
                val count = db.rawQuery("SELECT COUNT(*) FROM $quotedTable", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                }
                counts[table] = count
            }
            return db.version to counts
        }
    }

    private fun encodePreferences(values: Map<String, *>): String {
        val payload = JSONObject()
        values.toSortedMap().forEach { (key, value) ->
            val encoded = when (value) {
                is String -> JSONObject().put("type", "string").put("value", value)
                is Boolean -> JSONObject().put("type", "boolean").put("value", value)
                is Int -> JSONObject().put("type", "int").put("value", value)
                is Long -> JSONObject().put("type", "long").put("value", value)
                is Float -> JSONObject().put("type", "float").put("value", value.toDouble())
                is Set<*> -> JSONObject().put(
                    "type", "string_set"
                ).put("value", JSONArray(value.filterIsInstance<String>().sorted()))
                null -> JSONObject().put("type", "null").put("value", JSONObject.NULL)
                else -> throw IOException("Unsupported preference value for key $key. The backup was not created.")
            }
            payload.put(key, encoded)
        }
        return JSONObject().put("format", "daymark-preferences").put("version", 1)
            .put("values", payload).toString(2)
    }

    private fun readManifest(zip: ZipFile): JSONObject {
        val entry = zip.getEntry("manifest.json")
            ?: throw IOException("Backup manifest is missing.")
        if (entry.size <= 0L || entry.size > MAX_MANIFEST_BYTES) {
            throw IOException("Backup manifest is empty or exceeds the supported 1 MB limit.")
        }
        val manifestText = zip.getInputStream(entry).use { input ->
            ByteArrayOutputStream().use { output ->
                val copied = LegacyRestoreManager.copyBounded(
                    input, output, MAX_MANIFEST_BYTES, "Backup manifest"
                )
                if (copied != entry.size) {
                    throw IOException("Backup manifest size does not match its ZIP entry.")
                }
                String(output.toByteArray(), Charsets.UTF_8)
            }
        }
        return JSONObject(manifestText)
    }

    private fun verifyArchive(archive: File) {
        if (!archive.isFile || archive.length() <= 0L || archive.length() > MAX_ARCHIVE_BYTES) {
            throw IOException("Backup archive is empty or exceeds the supported 512 MB limit.")
        }
        ZipFile(archive).use { zip ->
            val manifest = readManifest(zip)
            if (manifest.optString("format") != FORMAT_ID || manifest.optInt("formatVersion") != FORMAT_VERSION) {
                throw IOException("Backup archive format validation failed.")
            }

            val expectedFiles = mutableListOf<Pair<String, String>>()
            val databases = manifest.getJSONArray("databases")
            val databasePaths = linkedSetOf<String>()
            val requiredDatabasePaths = databaseNames.map { "databases/$it" }.toSet()
            for (index in 0 until databases.length()) {
                val entry = databases.getJSONObject(index)
                val file = entry.getString("file")
                if (file !in requiredDatabasePaths || !databasePaths.add(file)) {
                    throw IOException("Backup manifest contains an unknown or duplicate database path.")
                }
                expectedFiles += file to entry.getString("sha256")
            }
            if (databasePaths != requiredDatabasePaths || databases.length() != databaseNames.size) {
                throw IOException("Backup manifest does not contain all four required Daymark databases.")
            }
            val preferences = manifest.getJSONObject("preferences")
            if (preferences.optString("file") != PREFERENCES_ENTRY) {
                throw IOException("Backup preference path is invalid.")
            }
            expectedFiles += PREFERENCES_ENTRY to preferences.getString("sha256")

            val expectedNames = expectedFiles.map { it.first }.toSet() + "manifest.json"
            val actualNames = linkedSetOf<String>()
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !actualNames.add(entry.name)) {
                    throw IOException("Backup archive contains a directory or duplicate ZIP entry.")
                }
            }
            if (actualNames != expectedNames) {
                throw IOException("Backup archive contains missing or unexpected files.")
            }
            expectedFiles.forEach { (name, expectedHash) ->
                val entry = zip.getEntry(name) ?: throw IOException("Backup entry $name is missing.")
                val maximumBytes = if (name.startsWith("databases/")) MAX_DATABASE_BYTES else MAX_PREFERENCES_BYTES
                if (entry.size <= 0L || entry.size > maximumBytes) {
                    throw IOException("Backup entry $name is empty or exceeds its supported size limit.")
                }
                val actualHash = zip.getInputStream(entry).use {
                    sha256Bounded(it, entry.size, maximumBytes, name)
                }
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    throw IOException("Backup checksum validation failed for $name.")
                }
            }
        }
    }

    private fun sha256Bounded(
        input: InputStream,
        expectedBytes: Long,
        maxBytes: Long,
        sourceLabel: String
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                if (read == 0) continue
                if (copied > maxBytes - read.toLong()) {
                    throw IOException("$sourceLabel exceeds the supported size limit.")
                }
                digest.update(buffer, 0, read)
                copied += read
            }
        }
        if (copied != expectedBytes) {
            throw IOException("$sourceLabel size does not match its ZIP entry.")
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun sha256(file: File): String = FileInputStream(file).use(::sha256)

    private fun sha256(bytes: ByteArray): String = sha256(bytes.inputStream())

    private fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        input.use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
    }
}
