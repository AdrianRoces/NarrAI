package com.narrai.app.presentation.ai

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

@Composable
fun ChatInputBar(
    text: String,
    pendingImageUri: Uri?,
    pendingFileName: String,
    onTextChange: (String) -> Unit,
    onAttachClick: () -> Unit,
    onClearImage: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Color(0xFFCDD9D7))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Pending image preview card
        if (pendingImageUri != null) {
            ImageFileCard(
                fileName = pendingFileName,
                fileMeta = "",
                showClose = true,
                onClose = onClearImage,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Text field
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (text.isEmpty()) {
                    Text(
                        "Tell me more about this moment...",
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = TextDark
                    ),
                    cursorBrush = SolidColor(TextDark),
                    maxLines = 4
                )
            }

            // Attach button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onAttachClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.AttachFile,
                    "Attach",
                    tint = TextDark,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Send button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onSend() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Send,
                    "Send",
                    tint = TextDark,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}