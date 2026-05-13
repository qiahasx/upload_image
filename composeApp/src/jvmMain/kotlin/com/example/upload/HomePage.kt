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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomePage() {
    var isDragging by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("拖拽图片到此处上传") }
    var isSuccess by remember { mutableStateOf<Boolean?>(null) }
    var uploadedUrl by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    fun processFiles(files: List<File>) {
        val imageFiles = files.filter {
            it.extension.lowercase() in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
        }
        if (imageFiles.isEmpty()) {
            statusText = "没有找到图片文件（支持 jpg/png/gif/webp/bmp）"
            isSuccess = false
            return
        }

        scope.launch {
            for (f in imageFiles) {
                statusText = "正在上传 ${f.name}..."
                val url = UploadService.upload(f)
                ImageStore.addImage(f, url)
                uploadedUrl = url
                statusText = "上传成功"
                isSuccess = true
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
                    isDragging -> Color(0xFFE3F2FD)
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
                .height(200.dp)
                .border(
                    width = 2.dp,
                    color = if (isDragging) Color(0xFF1976D2) else Color(0xFFBDBDBD),
                    shape = RoundedCornerShape(12.dp),
                )
                .background(
                    color = if (isDragging) Color(0xFFBBDEFB) else Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "\uD83D\uDCF7",
                    fontSize = 48.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isDragging) "释放以上传" else "拖拽图片到此处",
                    fontSize = 18.sp,
                    color = if (isDragging) Color(0xFF1565C0) else Color(0xFF757575),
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

        if (isSuccess == true && uploadedUrl != null) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = uploadedUrl!!,
                fontSize = 12.sp,
                color = Color(0xFF1565C0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        val selection = StringSelection(uploadedUrl!!)
                        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, null)
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("复制 URL", fontSize = 14.sp)
                }

                Button(
                    onClick = {
                        try {
                            Desktop.getDesktop().browse(URI(uploadedUrl!!))
                        } catch (_: Exception) { }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2)),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("在浏览器中打开", fontSize = 14.sp)
                }
            }
        }
    }
}
