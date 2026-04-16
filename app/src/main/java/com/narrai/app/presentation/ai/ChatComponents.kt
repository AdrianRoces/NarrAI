package com.narrai.app.presentation.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

private val BubbleGreen = Color(0xFFD8E5E3)

@Composable
fun ImageFileCard(
    fileName: String,
    fileMeta: String,
    modifier: Modifier = Modifier,
    showClose: Boolean = false,
    onClose: () -> Unit = {}
) {
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(BubbleGreen)
                .border(1.dp, Color(0xFFC5D6D4), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier         = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Description,
                    null,
                    tint     = Color(0xFF384A47),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    fileName.take(20) + if (fileName.length > 20) "..." else "",
                    fontFamily = Inter,
                    fontWeight = FontWeight.SemiBold,
                    fontSize   = 14.sp,
                    color      = TextDark
                )
                if (fileMeta.isNotEmpty()) {
                    Text(
                        fileMeta,
                        fontFamily = Inter,
                        fontSize   = 12.sp,
                        color      = TextDark.copy(alpha = 0.5f)
                    )
                }
            }
        }
        if (showClose) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF384A47))
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    null,
                    tint     = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

// ── User text bubble ──────────────────────────────────────────────────────────
@Composable
fun UserTextBubble(
    text: String,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit = {},
    onEdit: () -> Unit = {}
) {
    Column(
        modifier            = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart    = 16.dp,
                        topEnd      = 4.dp,
                        bottomStart = 16.dp,
                        bottomEnd   = 16.dp
                    )
                )
                .background(BubbleGreen)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .widthIn(max = 280.dp)
        ) {
            Text(
                text,
                fontFamily = Inter,
                fontSize   = 14.sp,
                color      = TextDark,
                lineHeight = 20.sp
            )
        }

        Row(
            modifier              = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onEdit() }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    Icons.Outlined.Edit,
                    "Edit",
                    tint     = TextDark.copy(alpha = 0.4f),
                    modifier = Modifier.size(12.dp)
                )
                Text("Edit", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onCopy() }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    Icons.Outlined.ContentCopy,
                    "Copy",
                    tint     = TextDark.copy(alpha = 0.4f),
                    modifier = Modifier.size(12.dp)
                )
                Text("Copy", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
            }
        }
    }
}

// ── AI text bubble ────────────────────────────────────────────────────────────
@Composable
fun AiTextBubble(
    text: String,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit = {}
) {
    Column(
        modifier            = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier              = Modifier.padding(bottom = 4.dp)
        ) {
            Box(
                modifier         = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF384A47)),
                contentAlignment = Alignment.Center
            ) {
                Text("✦", fontSize = 8.sp, color = Color.White)
            }
            Text(
                "Narra",
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize   = 11.sp,
                color      = Color(0xFF384A47).copy(alpha = 0.7f)
            )
        }

        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart    = 4.dp,
                        topEnd      = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd   = 16.dp
                    )
                )
                .background(Color.White)
                .border(
                    1.dp,
                    Color(0xFFE8E4DE),
                    RoundedCornerShape(
                        topStart    = 4.dp,
                        topEnd      = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd   = 16.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .widthIn(max = 300.dp)
        ) {
            Text(
                text,
                fontFamily = Inter,
                fontSize   = 14.sp,
                color      = TextDark,
                lineHeight = 22.sp
            )
        }

        Row(
            modifier = Modifier
                .padding(top = 4.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable { onCopy() }
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                Icons.Outlined.ContentCopy,
                "Copy",
                tint     = TextDark.copy(alpha = 0.4f),
                modifier = Modifier.size(12.dp)
            )
            Text("Copy", fontFamily = Inter, fontSize = 11.sp, color = TextDark.copy(alpha = 0.4f))
        }
    }
}