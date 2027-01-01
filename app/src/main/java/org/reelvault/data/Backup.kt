package org.reelvault.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val JSON_ENTRY = "backup.json"
private const val POSTER_DIR = "posters/"
private const val MAX_JSON = 20 * 1024 * 1024
private const val MAX_POSTER = 10 * 1024 * 1024

class Backup(val json: String, val posters: Map<String, File>)

// A backup is a zip: backup.json plus the poster pictures.
fun writeBackup(out: OutputStream, json: String, posters: List<File>) {
    ZipOutputStream(out).use { zip ->
        zip.putNextEntry(ZipEntry(JSON_ENTRY))
        zip.write(json.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
        posters.filter { it.isFile }.distinctBy { it.name }.forEach { file ->
            zip.putNextEntry(ZipEntry(POSTER_DIR + file.name))
            file.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}

private fun InputStream.readLimited(max: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val n = read(buffer)
        if (n < 0) break
        require(out.size() + n <= max) { "A file in the backup is too large" }
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

// Reads a zip backup, or an older plain JSON one. Posters are unpacked into tempDir.
fun readBackup(input: InputStream, tempDir: File): Backup {
    val stream = input.buffered()
    stream.mark(2)
    val isZip = stream.read() == 'P'.code && stream.read() == 'K'.code
    stream.reset()
    if (!isZip) return Backup(stream.readLimited(MAX_JSON).toString(Charsets.UTF_8), emptyMap())

    var json: String? = null
    val posters = mutableMapOf<String, File>()
    tempDir.mkdirs()
    ZipInputStream(stream).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name == JSON_ENTRY) {
                json = zip.readLimited(MAX_JSON).toString(Charsets.UTF_8)
            } else if (!entry.isDirectory && entry.name.startsWith(POSTER_DIR)) {
                // The name inside the zip is only a lookup key, never a path on disk.
                val file = File(tempDir, "${posters.size}.jpg")
                file.writeBytes(zip.readLimited(MAX_POSTER))
                posters[entry.name.removePrefix(POSTER_DIR)] = file
            }
        }
    }
    return Backup(requireNotNull(json) { "Not a Reelvault backup" }, posters)
}
