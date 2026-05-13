package com.example.upload

import java.io.File
import java.net.URLDecoder

data class HtmlRewriteResult(
    val outputFile: File,
    val replacedCount: Int,
    val unresolvedSources: List<String>,
)

data class ImageUploadMapping(
    val fileName: String,
    val url: String,
)

object HtmlImageSrcRewriter {
    private val imgSrcRegex = Regex(
        """(<img\b[^>]*?\bsrc\s*=\s*)(["'])(.*?)(\2)""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    fun rewrite(htmlFile: File, imageUrls: List<ImageUploadMapping>): HtmlRewriteResult {
        val html = htmlFile.readText(Charsets.UTF_8)
        val usedIndexes = mutableSetOf<Int>()
        val unresolvedSources = mutableListOf<String>()
        var imageIndex = 0
        var replacedCount = 0

        val rewritten = imgSrcRegex.replace(html) { match ->
            val prefix = match.groupValues[1]
            val quote = match.groupValues[2]
            val src = match.groupValues[3]
            val suffix = match.groupValues[4]

            if (src.isBlank() || src.isRemoteUrl() || src.startsWith("data:", ignoreCase = true)) {
                return@replace match.value
            }

            val matchedIndex = imageUrls.indexOfFirstUnusedMatch(src, usedIndexes)
            val fallbackIndex = if (matchedIndex == -1) {
                imageUrls.nextUnusedIndex(imageIndex, usedIndexes)
            } else {
                matchedIndex
            }

            if (fallbackIndex == -1) {
                unresolvedSources.add(src)
                return@replace match.value
            }

            usedIndexes.add(fallbackIndex)
            imageIndex = fallbackIndex + 1
            replacedCount += 1
            "$prefix$quote${imageUrls[fallbackIndex].url}$suffix"
        }

        val outputFile = htmlFile.uploadedOutputFile()
        outputFile.writeText(rewritten, Charsets.UTF_8)

        return HtmlRewriteResult(
            outputFile = outputFile,
            replacedCount = replacedCount,
            unresolvedSources = unresolvedSources,
        )
    }

    private fun List<ImageUploadMapping>.indexOfFirstUnusedMatch(src: String, usedIndexes: Set<Int>): Int {
        val sourceName = src.substringBefore('?')
            .substringBefore('#')
            .replace('\\', '/')
            .substringAfterLast('/')
            .decodeUrl()

        return withIndex().firstOrNull { (index, mapping) ->
            index !in usedIndexes && mapping.fileName.equals(sourceName, ignoreCase = true)
        }?.index ?: -1
    }

    private fun List<ImageUploadMapping>.nextUnusedIndex(startIndex: Int, usedIndexes: Set<Int>): Int {
        for (index in startIndex..lastIndex) {
            if (index !in usedIndexes) return index
        }
        return -1
    }

    private fun String.isRemoteUrl(): Boolean {
        return startsWith("http://", ignoreCase = true) || startsWith("https://", ignoreCase = true)
    }

    private fun String.decodeUrl(): String {
        return runCatching { URLDecoder.decode(this, Charsets.UTF_8.name()) }.getOrDefault(this)
    }

    private fun File.uploadedOutputFile(): File {
        val baseName = nameWithoutExtension.ifBlank { "document" }
        val extension = extension.ifBlank { "html" }
        return File(parentFile ?: File("."), "${baseName}_uploaded.$extension")
    }
}
