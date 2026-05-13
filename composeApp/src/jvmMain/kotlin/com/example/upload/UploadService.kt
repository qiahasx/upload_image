package com.example.upload

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone
import java.util.TreeMap
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object UploadService {
    private const val algorithm = "HMAC-SHA256"
    private const val accessKey = "eExOQP64LXaQkHJ9xgZc"
    private const val accessKeySecret = "c9b1d88a901e46c59d4710e64d81bd94"
    private const val baseUrl = "https://cn-openapi.narwaltech.com"

    private const val uploadPath = "/application-developer-manager-app-config-open-server/v1/dynamic/resource/create"

    suspend fun upload(file: File): String = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        val date = formatDate(timestamp)

        val params = TreeMap<String, Any?>()
        params["isPublic"] = "true"
        val resourceKey = "privacy_agreement_${file.nameWithoutExtension}"
        params["resourceKey"] = resourceKey
        params["resourceName"] = file.nameWithoutExtension
        params["timestamp"] = timestamp.toString()

        val jsonStr = toJsonString(params)
        val hashedPayload = sha256Hex(jsonStr)
        val stringToSign = "$algorithm\n$date\n$hashedPayload"
        val signature = hmacSha256Hex(accessKeySecret.toByteArray(Charsets.UTF_8), stringToSign)
        val authorization = "$algorithm Signature=$signature AccessKey=$accessKey Timestamp=$timestamp"
        val fullUrl = "$baseUrl$uploadPath"

        println("===== 上传请求 =====")
        println("baseUrl(来自系统属性): '$baseUrl'")
        println("URL: $fullUrl")
        println("Method: POST")
        println("Authorization: $authorization")
        println("Content-Type: multipart/form-data")
        println("文件: ${file.name} (${file.length()} bytes)")
        println("签名参数(JSON): $jsonStr")
        println("Date(UTC): $date")
        println("stringToSign:")
        println(stringToSign.lines().joinToString("\n") { "  $it" })
        println("hashedPayload(SHA-256): $hashedPayload")
        println("signature(HMAC-SHA256): $signature")
        println("form-data 字段:")
        println("  resourceName: ${file.nameWithoutExtension}")
        println("  resourceKey: $resourceKey")
        println("  isPublic: true")
        println("  timestamp: $timestamp")
        println("  resourceFile: ${file.name}")
        println("==================")

        val response = multipartUpload(fullUrl, file, authorization, timestamp, resourceKey)
        extractResourceUrl(response)
    }

    private fun multipartUpload(fullUrl: String, file: File, authorization: String, timestamp: Long, resourceKey: String): String {
        val boundary = "----" + UUID.randomUUID().toString()
        val lineEnd = "\r\n"
        val charset = "UTF-8"

        val url = URI(fullUrl).toURL()
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        conn.setRequestProperty("Authorization", authorization)

        DataOutputStream(conn.outputStream).use { out ->
            out.writeUtf8("--$boundary$lineEnd")
            out.writeUtf8("Content-Disposition: form-data; name=\"resourceName\"$lineEnd")
            out.writeUtf8("Content-Type: text/plain; charset=$charset$lineEnd")
            out.writeUtf8(lineEnd)
            out.writeUtf8(file.nameWithoutExtension)
            out.writeUtf8(lineEnd)

            out.writeUtf8("--$boundary$lineEnd")
            out.writeUtf8("Content-Disposition: form-data; name=\"resourceKey\"$lineEnd")
            out.writeUtf8("Content-Type: text/plain; charset=$charset$lineEnd")
            out.writeUtf8(lineEnd)
            out.writeUtf8(resourceKey)
            out.writeUtf8(lineEnd)

            out.writeUtf8("--$boundary$lineEnd")
            out.writeUtf8("Content-Disposition: form-data; name=\"isPublic\"$lineEnd")
            out.writeUtf8("Content-Type: text/plain; charset=$charset$lineEnd")
            out.writeUtf8(lineEnd)
            out.writeUtf8("true")
            out.writeUtf8(lineEnd)

            out.writeUtf8("--$boundary$lineEnd")
            out.writeUtf8("Content-Disposition: form-data; name=\"timestamp\"$lineEnd")
            out.writeUtf8("Content-Type: text/plain; charset=$charset$lineEnd")
            out.writeUtf8(lineEnd)
            out.writeUtf8(timestamp.toString())
            out.writeUtf8(lineEnd)

            out.writeUtf8("--$boundary$lineEnd")
            out.writeUtf8("Content-Disposition: form-data; name=\"resourceFile\"; filename=\"${file.name}\"$lineEnd")
            out.writeUtf8("Content-Type: application/octet-stream$lineEnd")
            out.writeUtf8(lineEnd)
            FileInputStream(file).use { input -> input.copyTo(out) }
            out.writeUtf8(lineEnd)

            out.writeUtf8("--$boundary--$lineEnd")
            out.flush()
        }

        val responseCode = conn.responseCode
        if (responseCode in 200..299) {
            return conn.inputStream.bufferedReader().readText()
        }
        val errorBody = conn.errorStream?.bufferedReader()?.readText() ?: ""
        throw RuntimeException("上传失败 (HTTP $responseCode): $errorBody")
    }

    private fun extractResourceUrl(response: String): String {
        val regex = """"resourceUrl"\s*:\s*"((?:[^"\\]|\\.)*)"""".toRegex()
        return regex.find(response)?.groupValues?.getOrNull(1)
            ?: throw RuntimeException("响应中未找到 resourceUrl: $response")
    }

    private fun toJsonString(params: TreeMap<String, Any?>): String {
        val sb = StringBuilder("{")
        var first = true
        for ((key, value) in params) {
            if (!first) sb.append(",")
            first = false
            sb.append("\"$key\":")
            when (value) {
                null -> sb.append("null")
                is String -> sb.append("\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
                is Boolean -> sb.append(value.toString())
                is Number -> sb.append(value.toString())
                else -> sb.append("\"$value\"")
            }
        }
        sb.append("}")
        return sb.toString()
    }

    private fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(timestamp))
    }

    private fun sha256Hex(s: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(s.toByteArray(Charsets.UTF_8)).toHex()
    }

    private fun hmacSha256Hex(key: ByteArray, msg: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(msg.toByteArray(Charsets.UTF_8)).toHex()
    }

    private fun DataOutputStream.writeUtf8(value: String) {
        write(value.toByteArray(Charsets.UTF_8))
    }

    private fun ByteArray.toHex(): String = buildString {
        for (b in this@toHex) append("%02x".format(b))
    }
}
