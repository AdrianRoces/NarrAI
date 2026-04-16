package com.narrai.app.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.narrai.app.Screen
import com.narrai.app.ui.theme.*
import androidx.compose.foundation.layout.systemBarsPadding

data class MenuItem(
    val icon: ImageVector,
    val label: String,
    val route: String
)

@Composable
fun MenuScreen(navController: NavController) {
    val menuItems = listOf(
        MenuItem(Icons.Outlined.Settings, "Settings", Screen.Settings.route),
        MenuItem(Icons.Outlined.Palette, "Calendar", Screen.Calendar.route),
        MenuItem(Icons.Outlined.Lock, "Profile", Screen.Profile.route),
        MenuItem(Icons.Outlined.CloudSync, "Backup & Restore", Screen.Settings.route),
        MenuItem(Icons.Outlined.FileUpload, "Export & Import", Screen.Settings.route),
    )

    val backgroundGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xFFFFFFFF),
            0.59f to Color(0xFFD8E5E3),
            1.00f to Color(0xFFB7D9D4)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(brush = backgroundGradient)
    ) {

        // ── Top paper image (larger, with bottom shadow) ─────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)  // Increased height
                .align(Alignment.TopCenter)
                .offset(x = (-30).dp, y = (-200).dp)  // Pushed more left and up
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(0.dp),
                    clip = false,
                    spotColor = Color.Black.copy(alpha = 0.25f),
                    ambientColor = Color.Black.copy(alpha = 0.25f)
                )
        ) {
            Image(
                painter = painterResource(id = com.narrai.app.R.drawable.bgpic),
                contentDescription = "Background top",
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.3f)  // Scale up to overlap sides
                    .rotate(-8f)
                    .graphicsLayer(alpha = 0.85f),
                contentScale = ContentScale.Crop
            )
        }

        // ── Bottom paper image (larger, with top shadow) ─────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)  // Increased height
                .align(Alignment.BottomCenter)
                .offset(x = 30.dp, y = 200.dp)  // Pushed more right and down
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(0.dp),
                    clip = false,
                    spotColor = Color.Black.copy(alpha = 0.25f),
                    ambientColor = Color.Black.copy(alpha = 0.25f)
                )
        ) {
            Image(
                painter = painterResource(id = com.narrai.app.R.drawable.bgpic),
                contentDescription = "Background bottom",
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.3f)  // Scale up to overlap sides
                    .rotate(-8f)
                    .graphicsLayer(alpha = 0.85f),
                contentScale = ContentScale.Crop
            )
        }

        // ── Close Button ──────────────────────────────────────────────
        IconButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Close Menu",
                tint = TextDark.copy(alpha = 0.7f),
                modifier = Modifier.size(28.dp)
            )
        }

        // ── Main content ──────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 32.dp)
        ) {
            Spacer(modifier = Modifier.height(72.dp))

            Image(
                painter = painterResource(id = com.narrai.app.R.drawable.narraiword),
                contentDescription = "NarrAI Word Logo",
                modifier = Modifier.width(90.dp).height(30.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(60.dp))

            menuItems.forEach { item ->
                MenuItemRow(
                    item = item,
                    onClick = { navController.navigate(item.route) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun MenuItemRow(item: MenuItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = TextDark,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = item.label,
            fontFamily = Inter,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            color = TextDark
        )
    }
}