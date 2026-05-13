package com.example.upload

import androidx.compose.runtime.mutableStateListOf
import com.example.Database
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class ImageEntry(
    val id: String,
    val localPath: String,
    val url: String,
    val originalName: String,
    val sha256: String?,
    val createdAt: Long,
)

object ImageStore {
    private val storageDir = File(System.getProperty("user.home"), ".upload_images")
    private val database = Database(DatabaseDriverFactory().create())
    val entries = mutableStateListOf<ImageEntry>()

    init {
        storageDir.mkdirs()
        loadEntries()
    }

    fun findBySha256(sha256: String): ImageEntry? {
        return database.imageEntryTableQueries.selectBySha256(sha256)
            .executeAsOneOrNull()
            ?.toImageEntry()
    }

    fun addImage(sourceFile: File, url: String, sha256: String = calculateSha256(sourceFile)): ImageEntry {
        val id = UUID.randomUUID().toString()
        val ext = sourceFile.extension.ifEmpty { "png" }
        val localFile = File(storageDir, "$id.$ext")
        sourceFile.copyTo(localFile, overwrite = true)
        val entry = ImageEntry(
            id = id,
            localPath = localFile.absolutePath,
            url = url,
            originalName = sourceFile.name,
            sha256 = sha256,
            createdAt = System.currentTimeMillis(),
        )
        database.imageEntryTableQueries.insert(
            id = entry.id,
            local_path = entry.localPath,
            url = entry.url,
            original_name = entry.originalName,
            sha256 = entry.sha256,
            created_at = entry.createdAt,
        )
        entries.add(0, entry)
        return entry
    }

    fun sha256(file: File): String = calculateSha256(file)

    private fun loadEntries() {
        entries.clear()
        entries.addAll(
            database.imageEntryTableQueries.selectAll()
                .executeAsList()
                .map { it.toImageEntry() }
        )
    }

    private fun com.example.Image_entry.toImageEntry(): ImageEntry {
        return ImageEntry(
            id = id,
            localPath = local_path,
            url = url,
            originalName = original_name,
            sha256 = sha256,
            createdAt = created_at,
        )
    }

    private fun calculateSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val bytesRead = input.read(buffer)
                if (bytesRead == -1) break
                digest.update(buffer, 0, bytesRead)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
