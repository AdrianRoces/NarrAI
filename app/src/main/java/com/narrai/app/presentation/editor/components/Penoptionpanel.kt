package com.narrai.app.presentation.editor.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.narrai.app.ui.theme.Inter
import com.narrai.app.ui.theme.TextDark

val penColors = listOf(
    Color.Black,
    Color(0xFF384A47),
    Color(0xFF1565C0),
    Color(0xFFC62828),
    Color(0xFF2E7D32),
    Color(0xFF6A1B9A),
    Color(0xFFE65100),
    Color(0xFF795548),
    Color(0xFFFFD600),
    Color(0xFFFFFFFF),
)

@Composable
fun PenOptionsPanel(
    selectedColor: Color,
    strokeWidth: Float,
    onColorSelected: (Color) -> Unit,
    onStrokeWidthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Compact floating card — sits at the bottom, minimal height
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.97f))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Color row + stroke preview dot in one line
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Colors
                penColors.forEach { color ->
                    val isSelected = color == selectedColor
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 30.dp else 24.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (isSelected) 2.5.dp else 0.8.dp,
                                color = if (isSelected) Color(0xFF2196F3)
                                else Color(0xFFCCC8C0),
                                shape = CircleShape
                            )
                            .clickable { onColorSelected(color) }
                    )
                }

                Spacer(Modifier.weight(1f))

                // Live stroke width preview
                Box(
                    modifier = Modifier
                        .size(strokeWidth.dp.coerceIn(6.dp, 24.dp))
                        .clip(CircleShape)
                        .background(
                            if (selectedColor == Color.White) Color.LightGray
                            else selectedColor
                        )
                )
            }

            Spacer(Modifier.height(6.dp))

            // Stroke width slider — compact
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Size",
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    color = TextDark.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = strokeWidth,
                    onValueChange = onStrokeWidthChanged,
                    valueRange = 2f..24f,
                    modifier = Modifier.weight(1f).height(28.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFF384A47),
                        activeTrackColor = Color(0xFF384A47),
                        inactiveTrackColor = Color(0xFFDDD8D0)
                    )
                )
                Text(
                    "${strokeWidth.toInt()}",
                    fontFamily = Inter,
                    fontSize = 11.sp,
                    color = TextDark.copy(alpha = 0.6f),
                    modifier = Modifier.width(20.dp)
                )
            }
        }
    }
}