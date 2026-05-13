package com.example.upload

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.DragData
import androidx.compose.ui.draganddrop.dragData
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.awt.Desktop
import java.io.File
import java.net.URI

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DocxUploadPage() {
    var isDragging by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("先拖 docx 上传图片，再拖 html 替换图片地址") }
    var isSuccess by remember { mutableStateOf<Boolean?>(null) }
    var imageMappings by remember { mutableStateOf<List<ImageUploadMapping>>(emptyList()) }
    var outputHtmlFile by remember { mutableStateOf<File?>(null) }

    val scope = rememberCoroutineScope()

    fun processFiles(files: List<File>) {
        val docxFiles = files.filter { it.extension.equals("docx", ignoreCase = true) }
        val htmlFiles = files.filter { it.extension.lowercase() in setOf("html", "htm") }

        if (docxFiles.isEmpty() && htmlFiles.isEmpty()) {
            statusText = "没有找到 docx 或 html 文件"
            isSuccess = false
            return
        }

        scope.launch {
            runCatching {
                if (docxFiles.isNotEmpty()) {
                    imageMappings = uploadDocxImages(docxFiles) { status ->
                        statusText = status
                    }
                    outputHtmlFile = null
                }

                if (htmlFiles.isNotEmpty()) {
                    if (imageMappings.isEmpty()) {
                        throw IllegalStateException("请先拖入 docx，上传图片后再拖 html")
                    }

                    for (htmlFile in htmlFiles) {
                        statusText = "正在替换 ${htmlFile.name} 的图片地址..."
                        val result = HtmlImageSrcRewriter.rewrite(htmlFile, imageMappings)
                        outputHtmlFile = result.outputFile
                        statusText = buildString {
                            append("已生成 ${result.outputFile.name}，替换 ${result.replacedCount} 处")
                            if (result.unresolvedSources.isNotEmpty()) {
                                append("，${result.unresolvedSources.size} 处未匹配")
                            }
                        }
                    }
                }
            }.onSuccess {
                isSuccess = true
                if (htmlFiles.isEmpty() && docxFiles.isNotEmpty()) {
                    statusText = "图片上传完成，共 ${imageMappings.size} 张。继续拖入 html 自动替换。"
                }
            }.onFailure { throwable ->
                isSuccess = false
                statusText = throwable.message ?: "处理失败"
            }
        }
    }

    val target = remember {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                isDragging = true
                isSuccess = null
            }

            override fun onEnded(event: DragAndDropEvent) {
                isDragging = false
            }

            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragging = false
                val dragData = event.dragData()
                if (dragData is DragData.FilesList) {
                    val files = dragData.readFiles().map {
                        File(URI.create(it))
                    }
                    processFiles(files)
                } else {
                    statusText = "无法识别拖入的数据"
                    isSuccess = false
                }
                return true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dragAndDropTarget(
                shouldStartDragAndDrop = { true },
                target = target,
            )
            .background(
                when {
                    isDragging -> Color(0xFFE8F5E9)
                    isSuccess == true -> Color(0xFFF5F5F5)
                    isSuccess == false -> Color(0xFFFFEBEE)
                    else -> Color(0xFFFAFAFA)
                }
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .border(
                    width = 2.dp,
                    color = if (isDragging) Color(0xFF2E7D32) else Color(0xFFBDBDBD),
                    shape = RoundedCornerShape(12.dp),
                )
                .background(
                    color = if (isDragging) Color(0xFFC8E6C9) else Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "\uD83D\uDCC4",
                    fontSize = 48.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isDragging) "释放以处理文件" else "拖拽 docx / html 到此处",
                    fontSize = 18.sp,
                    color = if (isDragging) Color(0xFF2E7D32) else Color(0xFF757575),
                    fontWeight = if (isDragging) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = statusText,
            fontSize = 14.sp,
            color = when (isSuccess) {
                true -> Color(0xFF2E7D32)
                false -> Color(0xFFC62828)
                null -> Color(0xFF757575)
            },
            textAlign = TextAlign.Center,
        )

        if (imageMappings.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "当前已上传 ${imageMappings.size} 张图片",
                fontSize = 12.sp,
                color = Color(0xFF757575),
            )
        }

        outputHtmlFile?.let { file ->
            Spacer(Modifier.height(16.dp))
            Text(
                text = file.absolutePath,
                fontSize = 12.sp,
                color = Color(0xFF1565C0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        runCatching { Desktop.getDesktop().open(file.parentFile) }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                ) {
                    Text("打开所在目录", fontSize = 14.sp)
                }
            }
        }
    }
}

private suspend fun uploadDocxImages(
    docxFiles: List<File>,
    onStatusChange: (String) -> Unit,
): List<ImageUploadMapping> {
    val mappings = mutableListOf<ImageUploadMapping>()

    for (docxFile in docxFiles) {
        onStatusChange("正在解析 ${docxFile.name}...")
        val images = DocxImageExtractor.extract(docxFile)
        if (images.isEmpty()) {
            onStatusChange("${docxFile.name} 中没有找到图片")
            continue
        }

        for ((index, imageFile) in images.withIndex()) {
            onStatusChange("正在上传 ${docxFile.name} 的图片 ${index + 1}/${images.size}...")
            val sha256 = ImageStore.sha256(imageFile)
            val cachedEntry = ImageStore.findBySha256(sha256)
            val url = if (cachedEntry != null) {
                onStatusChange("已复用 ${docxFile.name} 的图片 ${index + 1}/${images.size}")
                cachedEntry.url
            } else {
                val uploadedUrl = UploadService.upload(imageFile)
                ImageStore.addImage(imageFile, uploadedUrl, sha256)
                uploadedUrl
            }
            mappings.add(ImageUploadMapping(imageFile.name, url))
        }
    }

    return mappings
}
