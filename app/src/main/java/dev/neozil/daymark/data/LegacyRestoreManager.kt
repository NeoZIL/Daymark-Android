package dev.neozil.daymark.data

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipFile

data class RestoreDatabasePreview(
    val fileName: String,
    val schemaVersion: Int,
    val tableCount: Int,
    val recordCount: Long,
    val sha256: String
)

data class BackupRestorePreview(
    val createdAt: String,
    val appVersionName: String,
    val databaseCount: Int,
    val tableCount: Int,
    val recordCount: Long,
    val databases: List<RestoreDatabasePreview>
)

data class BackupRestoreSummary(
    val preview: BackupRestorePreview,
    val restoredAtMillis: Long
)

/**
 * Validates and restores a user-selected v1 .daymarkbackup archive.
 * Replace is the only mode in this release; there is no implicit merge.
 *
 * Callers MUST close every SQLiteOpenHelper before preview/restore. Invoke
 * recoverInterruptedRestore before opening any live database on startup.
 */
object LegacyRestoreManager {
    private const val FORMAT_ID = "daymark-legacy-backup"
    private const val FORMAT_VERSION = 1
    private const val PREFERENCES_ENTRY = "preferences/daymark_preferences.json"
    private const val MAX_ARCHIVE_BYTES = 512L * 1024L * 1024L
    private const val MAX_MANIFEST_BYTES = 1L * 1024L * 1024L
    private const val MAX_DATABASE_BYTES = 256L * 1024L * 1024L
    private const val ROLLBACK_DIRECTORY = "daymark_restore_rollback"
    private const val ROLLBACK_ARCHIVE = "previous.daymarkbackup"
    private const val RESTORE_MARKER = "IN_PROGRESS"

    private val databaseNames = listOf(
        "daymark.db",
        "daymark_sleep.db",
        "daymark_activity_sessions.db",
        "daymark_wellness.db"
    )

    private val schemaRanges = mapOf(
        "daymark.db" to 1..4,
        "daymark_sleep.db" to 1..3,
        "daymark_activity_sessions.db" to 1..1,
        "daymark_wellness.db" to 1..1
    )

    private data class StagedBackup(
        val directory: File,
        val preview: BackupRestorePreview,
        val preferenceValues: Map<String, Any?>
    ) {
        fun databaseFile(name: String) = File(directory, name)
    }

    /** Read-only preview. No live database or preference is changed. */
    @Throws(IOException::class)
    fun preview(context: Context, source: Uri): BackupRestorePreview {
        val staged = stageFromUri(context.applicationContext, source)
        return try {
            staged.preview
        } finally {
            staged.directory.deleteRecursively()
        }
    }

    /**
     * Makes a verified pre-restore archive, stages every selected file, then
     * performs a checked replacement. The rollback archive is retained until
     * post-restore database and preference checks have passed.
     */
    @Throws(IOException::class)
    fun restoreReplace(context: Context, source: Uri): BackupRestoreSummary {
        val app = context.applicationContext
        val staged = stageFromUri(app, source)
        val rollbackDirectory = File(app.filesDir, ROLLBACK_DIRECTORY)
        val rollbackArchive = File(rollbackDirectory, ROLLBACK_ARCHIVE)
        val marker = File(rollbackDirectory, RESTORE_MARKER)

        try {
            if (!rollbackDirectory.exists() && !rollbackDirectory.mkdirs()) {
                throw IOException("Could not create a protected rollback location.")
            }
            rollbackArchive.delete()
            marker.delete()

            // The caller has closed all live helpers before this verified snapshot.
            val currentArchive = LegacyBackupManager.createVerifiedArchive(app)
            try {
                FileInputStream(currentArchive).use { input ->
                    FileOutputStream(rollbackArchive).use { output -> input.copyTo(output) }
                }
            } finally {
                currentArchive.delete()
            }
            if (!rollbackArchive.isFile || rollbackArchive.length() <= 0L) {
                throw IOException("The pre-restore safety archive could not be retained.")
            }
            marker.writeText("Daymark restore in progress")

            replaceDatabases(app, staged)
            applyPreferences(app, staged.preferenceValues)
            verifyInstalledDatabases(app, staged.preview)
            verifyPreferences(app, staged.preferenceValues)

            marker.delete()
            rollbackArchive.delete()
            rollbackDirectory.deleteRecursively()
            return BackupRestoreSummary(staged.preview, System.currentTimeMillis())
        } catch (error: Exception) {
            if (marker.exists()) {
                try {
                    restoreRollbackArchive(app, rollbackArchive)
                    rollbackDirectory.deleteRecursively()
                } catch (rollbackError: Exception) {
                    throw IOException(
                        "Restore failed and automatic rollback could not finish. The protected rollback archive was kept for recovery.",
                        rollbackError
                    ).also { it.addSuppressed(error) }
                }
            }
            if (error is IOException) throw error
            throw IOException("Daymark could not restore this backup. Existing data was rolled back.", error)
        } finally {
            staged.directory.deleteRecursively()
        }
    }

    /**
     * Run before creating live SQLite helpers. If Android stopped the process
     * during replacement, restore the retained pre-restore archive first.
     */
    @Throws(IOException::class)
    fun recoverInterruptedRestore(context: Context) {
        val app = context.applicationContext
        val rollbackDirectory = File(app.filesDir, ROLLBACK_DIRECTORY)
        val marker = File(rollbackDirectory, RESTORE_MARKER)
        if (!marker.exists()) {
            if (rollbackDirectory.exists()) rollbackDirectory.deleteRecursively()
            return
        }
        val rollbackArchive = File(rollbackDirectory, ROLLBACK_ARCHIVE)
        if (!rollbackArchive.isFile || rollbackArchive.length() <= 0L) {
            throw IOException(
                "An interrupted restore was detected, but its rollback archive is missing. Daymark has blocked database startup to avoid opening a partial restore."
            )
        }
        restoreRollbackArchive(app, rollbackArchive)
        rollbackDirectory.deleteRecursively()
    }

    private fun stageFromUri(context: Context, source: Uri): StagedBackup {
        val directory = File(context.cacheDir, "daymark-restore-stage-${UUID.randomUUID()}")
        if (!directory.mkdirs()) throw IOException("Could not create a temporary restore staging folder.")
        try {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    source,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val archive = File(directory, "selected.daymarkbackup")
            val input = context.contentResolver.openInputStream(source)
                ?: throw IOException("The selected backup file cannot be opened.")
            input.use { stream ->
                FileOutputStream(archive).use { output ->
                    copyBounded(stream, output, MAX_ARCHIVE_BYTES, "Selected backup archive")
                }
            }
            if (archive.length() <= 0L || archive.length() > MAX_ARCHIVE_BYTES) {
                throw IOException("The selected backup is empty or larger than the supported 512 MB limit.")
            }
            return validateAndExtract(context, directory, archive)
        } catch (error: Exception) {
            directory.deleteRecursively()
            if (error is IOException) throw error
            throw IOException("The selected backup could not be staged safely.", error)
        }
    }

    private fun stageFromFile(context: Context, archive: File): StagedBackup {
        val directory = File(context.cacheDir, "daymark-rollback-stage-${UUID.randomUUID()}")
        if (!directory.mkdirs()) throw IOException("Could not create a rollback staging folder.")
        try {
            return validateAndExtract(context, directory, archive)
        } catch (error: Exception) {
            directory.deleteRecursively()
            if (error is IOException) throw error
            throw IOException("The rollback archive could not be validated.", error)
        }
    }

    /**
     * Copies an untrusted stream without writing more than [maxBytes].
     * ZIP entry sizes are checked separately and are never trusted as the only limit.
     */
    internal fun copyBounded(
        input: InputStream,
        output: OutputStream,
        maxBytes: Long,
        sourceLabel: String
    ): Long {
        require(maxBytes >= 0L) { "The copy limit cannot be negative." }
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var copied = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            if (copied > maxBytes - read.toLong()) {
                throw IOException("$sourceLabel exceeds the supported size limit.")
            }
            output.write(buffer, 0, read)
            copied += read
        }
        return copied
    }

    private fun validateAndExtract(context: Context, directory: File, archive: File): StagedBackup {
        if (!archive.isFile || archive.length() <= 0L || archive.length() > MAX_ARCHIVE_BYTES) {
            throw IOException("Backup archive size is invalid.")
        }

        ZipFile(archive).use { zip ->
            val manifestEntry = zip.getEntry("manifest.json")
                ?: throw IOException("Backup manifest is missing.")
            if (manifestEntry.size <= 0L || manifestEntry.size > MAX_MANIFEST_BYTES) {
                throw IOException("Backup manifest is empty or exceeds the supported 1 MB limit.")
            }
            val manifestText = zip.getInputStream(manifestEntry).use { input ->
                ByteArrayOutputStream().use { output ->
                    val copied = copyBounded(input, output, MAX_MANIFEST_BYTES, "Backup manifest")
                    if (copied != manifestEntry.size) {
                        throw IOException("Backup manifest size does not match its ZIP entry.")
                    }
                    String(output.toByteArray(), Charsets.UTF_8)
                }
            }
            val manifest = JSONObject(manifestText)
            if (manifest.optString("format") != FORMAT_ID ||
                manifest.optInt("formatVersion") != FORMAT_VERSION
            ) throw IOException("This Daymark backup format is not supported.")
            if (manifest.optString("applicationId") != context.packageName) {
                throw IOException("This backup belongs to a different application.")
            }

            val databaseRows = manifest.optJSONArray("databases")
                ?: throw IOException("Backup database inventory is missing.")
            if (databaseRows.length() != databaseNames.size) {
                throw IOException("The backup does not contain all four required Daymark databases.")
            }

            val databaseMetadata = linkedMapOf<String, JSONObject>()
            for (index in 0 until databaseRows.length()) {
                val row = databaseRows.getJSONObject(index)
                val entryPath = row.optString("file")
                val name = entryPath.removePrefix("databases/")
                if (entryPath != "databases/$name" || name !in databaseNames ||
                    databaseMetadata.put(name, row) != null
                ) throw IOException("Backup contains an unknown or duplicate database entry.")
            }
            if (databaseMetadata.keys != databaseNames.toSet()) {
                throw IOException("Backup database inventory is incomplete.")
            }

            val preferencesMetadata = manifest.optJSONObject("preferences")
                ?: throw IOException("Backup preference inventory is missing.")
            if (preferencesMetadata.optString("file") != PREFERENCES_ENTRY) {
                throw IOException("Backup preference path is invalid.")
            }

            val expectedPaths = databaseNames.map { "databases/$it" }.toSet() +
                PREFERENCES_ENTRY + "manifest.json"
            val actualPaths = linkedSetOf<String>()
            val entries = zip.entries()
            var entryCount = 0
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                entryCount += 1
                if (entryCount > expectedPaths.size) {
                    throw IOException("Backup contains too many ZIP entries.")
                }
                if (entry.isDirectory || !actualPaths.add(entry.name)) {
                    throw IOException("Backup contains a directory entry or duplicate ZIP path.")
                }
            }
            if (actualPaths != expectedPaths) {
                throw IOException("Backup contains missing or unexpected files.")
            }

            val previews = mutableListOf<RestoreDatabasePreview>()
            for (name in databaseNames) {
                val metadata = databaseMetadata.getValue(name)
                val expectedBytes = metadata.optLong("bytes", -1L)
                if (expectedBytes <= 0L || expectedBytes > MAX_DATABASE_BYTES) {
                    throw IOException("Backup database $name has an invalid size.")
                }
                val zipEntry = zip.getEntry("databases/$name")
                    ?: throw IOException("Backup database $name is missing.")
                if (zipEntry.size != expectedBytes) {
                    throw IOException("Backup database $name has a size mismatch.")
                }
                val stagedDatabase = File(directory, name)
                val copiedDatabaseBytes = zip.getInputStream(zipEntry).use { input ->
                    FileOutputStream(stagedDatabase).use { output ->
                        copyBounded(input, output, expectedBytes, "Backup database $name")
                    }
                }
                if (copiedDatabaseBytes != expectedBytes) {
                    throw IOException("Backup database $name is truncated.")
                }
                val expectedHash = metadata.optString("sha256")
                if (expectedHash.isBlank() ||
                    !sha256(stagedDatabase).equals(expectedHash, ignoreCase = true)
                ) {
                    throw IOException("Backup checksum validation failed for $name.")
                }
                val inspected = inspectDatabase(stagedDatabase)
                val supported = schemaRanges[name]
                    ?: throw IOException("No supported schema range exists for $name.")
                if (inspected.first !in supported) {
                    throw IOException("Database $name uses unsupported schema ${inspected.first}.")
                }
                val expectedTables = metadata.optJSONObject("tables")
                    ?: throw IOException("Backup table inventory is missing for $name.")
                val expectedCounts = expectedTables.toMapOfLongs()
                if (inspected.second != expectedCounts) {
                    throw IOException("Backup table row counts do not match the manifest for $name.")
                }
                val recordCount = inspected.second.values.sum()
                if (recordCount != metadata.optLong("recordCount", -1L)) {
                    throw IOException("Backup record count does not match the manifest for $name.")
                }
                previews += RestoreDatabasePreview(
                    fileName = name,
                    schemaVersion = inspected.first,
                    tableCount = inspected.second.size,
                    recordCount = recordCount,
                    sha256 = expectedHash
                )
            }

            val preferenceEntry = zip.getEntry(PREFERENCES_ENTRY)
                ?: throw IOException("Backup preferences are missing.")
            val preferenceBytes = preferencesMetadata.optLong("bytes", -1L)
            if (preferenceBytes <= 0L || preferenceBytes > 10L * 1024L * 1024L ||
                preferenceEntry.size != preferenceBytes
            ) throw IOException("Backup preferences have an invalid size.")
            val preferenceFile = File(directory, "preferences.json")
            val copiedPreferenceBytes = zip.getInputStream(preferenceEntry).use { input ->
                FileOutputStream(preferenceFile).use { output ->
                    copyBounded(input, output, preferenceBytes, "Backup preferences")
                }
            }
            if (copiedPreferenceBytes != preferenceBytes) {
                throw IOException("Backup preferences are truncated.")
            }
            if (!sha256(preferenceFile).equals(preferencesMetadata.optString("sha256"), ignoreCase = true)) {
                throw IOException("Backup preferences checksum validation failed.")
            }
            val preferenceValues = decodePreferences(preferenceFile)
            val totalRecordCount = previews.sumOf { it.recordCount }
            if (totalRecordCount != manifest.optLong("recordCount", -1L)) {
                throw IOException("Backup total record count does not match its manifest.")
            }
            val tableCount = previews.sumOf { it.tableCount }
            if (tableCount != manifest.optInt("tableCount", -1)) {
                throw IOException("Backup total table count does not match its manifest.")
            }

            return StagedBackup(
                directory = directory,
                preview = BackupRestorePreview(
                    createdAt = manifest.optString("createdAt", "Unknown date"),
                    appVersionName = manifest.optString("appVersionName", "Unknown version"),
                    databaseCount = previews.size,
                    tableCount = tableCount,
                    recordCount = totalRecordCount,
                    databases = previews
                ),
                preferenceValues = preferenceValues
            )
        }
    }

    private fun restoreRollbackArchive(context: Context, archive: File) {
        val staged = stageFromFile(context, archive)
        try {
            replaceDatabases(context, staged)
            applyPreferences(context, staged.preferenceValues)
            verifyInstalledDatabases(context, staged.preview)
            verifyPreferences(context, staged.preferenceValues)
        } finally {
            staged.directory.deleteRecursively()
        }
    }

    private fun replaceDatabases(context: Context, staged: StagedBackup) {
        for (name in databaseNames) {
            val target = context.getDatabasePath(name)
            val parent = target.parentFile ?: throw IOException("Database directory is unavailable.")
            if (!parent.exists() && !parent.mkdirs()) {
                throw IOException("Could not prepare the Daymark database directory.")
            }
            deleteSidecars(target)
            val temporary = File(parent, target.name + ".restore-tmp")
            temporary.delete()
            staged.databaseFile(name).copyTo(temporary, overwrite = true)
            atomicReplace(temporary, target)
        }
    }

    private fun verifyInstalledDatabases(context: Context, preview: BackupRestorePreview) {
        for (expected in preview.databases) {
            val actual = inspectDatabase(context.getDatabasePath(expected.fileName))
            val installedFile = context.getDatabasePath(expected.fileName)
            if (actual.first != expected.schemaVersion ||
                actual.second.values.sum() != expected.recordCount ||
                actual.second.size != expected.tableCount ||
                !sha256(installedFile).equals(expected.sha256, ignoreCase = true)
            ) throw IOException("Post-restore verification failed for ${expected.fileName}.")
        }
    }

    private fun applyPreferences(context: Context, values: Map<String, Any?>) {
        val preferences = context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE)
        val editor = preferences.edit().clear()
        values.forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                null -> Unit
                else -> throw IOException("Unsupported restored preference value for $key.")
            }
        }
        if (!editor.commit()) throw IOException("Restored app preferences could not be committed.")
    }

    private fun verifyPreferences(context: Context, expected: Map<String, Any?>) {
        val actual = context.getSharedPreferences("daymark_preferences", Context.MODE_PRIVATE).all
        val normalizedActual = actual.filterKeys { !it.startsWith("data_last_verified_backup_") }
        if (normalizedActual != expected) {
            throw IOException("Post-restore app preference verification failed.")
        }
    }

    private fun decodePreferences(file: File): Map<String, Any?> {
        val root = JSONObject(file.readText())
        if (root.optString("format") != "daymark-preferences" || root.optInt("version") != 1) {
            throw IOException("Backup preference format is unsupported.")
        }
        val values = root.optJSONObject("values")
            ?: throw IOException("Backup preference values are missing.")
        val decoded = linkedMapOf<String, Any?>()
        val keys = values.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = values.optJSONObject(key)
                ?: throw IOException("Backup preference $key is malformed.")
            decoded[key] = when (item.optString("type")) {
                "string" -> item.getString("value")
                "boolean" -> item.getBoolean("value")
                "int" -> item.getInt("value")
                "long" -> item.getLong("value")
                "float" -> item.getDouble("value").toFloat()
                "string_set" -> {
                    val array = item.optJSONArray("value")
                        ?: throw IOException("Backup string set $key is malformed.")
                    buildSet {
                        for (index in 0 until array.length()) add(array.getString(index))
                    }
                }
                "null" -> null
                else -> throw IOException("Backup preference $key has an unknown value type.")
            }
        }
        return decoded
    }

    private fun inspectDatabase(file: File): Pair<Int, Map<String, Long>> {
        if (!file.isFile || file.length() <= 0L) {
            throw IOException("Database ${file.name} is missing or empty.")
        }
        val database = try {
            SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        } catch (error: Exception) {
            throw IOException("Database ${file.name} cannot be opened.", error)
        }
        database.use { db ->
            val integrity = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else "no result"
            }
            if (integrity != "ok") throw IOException("Database ${file.name} failed its integrity check.")
            val tables = mutableListOf<String>()
            db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata' ORDER BY name",
                null
            ).use { cursor -> while (cursor.moveToNext()) tables += cursor.getString(0) }
            val counts = linkedMapOf<String, Long>()
            for (table in tables) {
                val safeName = table.replace("\"", "\"\"")
                val count = db.rawQuery("SELECT COUNT(*) FROM \"$safeName\"", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) else 0L
                }
                counts[table] = count
            }
            return db.version to counts
        }
    }

    private fun JSONObject.toMapOfLongs(): Map<String, Long> {
        val result = linkedMapOf<String, Long>()
        val keys = keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = getLong(key)
        }
        return result
    }

    private fun deleteSidecars(database: File) {
        listOf("-wal", "-shm", "-journal").forEach { suffix ->
            val sidecar = File(database.parentFile, database.name + suffix)
            if (sidecar.exists() && !sidecar.delete()) {
                throw IOException("Could not clear database sidecar ${sidecar.name}.")
            }
        }
    }

    private fun atomicReplace(source: File, target: File) {
        try {
            Files.move(
                source.toPath(), target.toPath(),
                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
