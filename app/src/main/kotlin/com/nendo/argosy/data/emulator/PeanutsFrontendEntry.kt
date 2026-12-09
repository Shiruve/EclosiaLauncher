package com.nendo.argosy.data.emulator

import java.io.File

object PeanutsFrontendEntry {
    private const val MAX_BYTES = 512
    private val titleId = Regex("[0-9A-Fa-f]{16}")

    fun read(file: File): String? {
        return try {
            if (!file.extension.equals("nutshell", ignoreCase = true)) return null
            if (file.length() !in 1..MAX_BYTES.toLong()) return null
            file.inputStream().use { stream ->
                val bytes = ByteArray(MAX_BYTES + 1)
                var size = 0
                while (size < bytes.size) {
                    val read = stream.read(bytes, size, bytes.size - size)
                    if (read < 0) break
                    size += read
                }
                if (size > MAX_BYTES) null else parse(bytes.copyOf(size).toString(Charsets.UTF_8))
            }
        } catch (_: java.io.IOException) {
            null
        }
    }

    fun parse(text: String): String? {
        if (text.toByteArray(Charsets.UTF_8).size > MAX_BYTES) return null
        val lines = text.replace("\r", "").split("\n")
        if (lines.size < 2 || lines[0] != "Peanuts Native ${PeanutsNative.PACKAGE}") return null
        val id = lines[1].trim()
        return id.takeIf { titleId.matches(it) }?.let(NativeBuildApp.PEANUTS::applicationId)
    }
}
