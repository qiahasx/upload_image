package com.example.upload

import java.io.File
import java.util.UUID
import java.util.zip.ZipFile

object DocxImageExtractor {
    fun extract(docxFile: File): List<File> {
        val outputDir = File(
            System.getProperty("java.io.tmpdir"),
            "upload_image_docx_${UUID.randomUUID()}",
        )
        outputDir.mkdirs()

        ZipFile(docxFile).use { zip ->
            return zip.entries()
                .asSequence()
                .filter { entry ->
                    !entry.isDirectory && entry.name.startsWith("word/media/")
                }
                .mapIndexed { index, entry ->
                    val originalName = File(entry.name).name
                    val fallbackName = "image_${index + 1}"
                    val outputName = originalName.ifBlank { fallbackName }
                    val outputFile = File(outputDir, outputName)
                    zip.getInputStream(entry).use { input ->
                        outputFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    outputFile
                }
                .toList()
        }
    }
}
