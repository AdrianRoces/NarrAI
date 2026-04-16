    package com.narrai.app.presentation.home

    import androidx.compose.foundation.Image
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.layout.*
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.items
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.foundation.text.BasicTextField
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.*
    import androidx.compose.material.icons.outlined.Close
    import androidx.compose.material.icons.outlined.Search
    import androidx.compose.material3.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.rotate
    import androidx.compose.ui.draw.scale
    import androidx.compose.ui.draw.shadow
    import androidx.compose.ui.geometry.Size
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Outline
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.Shape
    import androidx.compose.ui.graphics.SolidColor
    import com.narrai.app.presentation.editor.model.CanvasConstants
    import androidx.compose.ui.layout.ContentScale
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.text.TextStyle
    import androidx.compose.ui.text.font.FontStyle
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextAlign
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.Density
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.unit.LayoutDirection
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.unit.sp
    import androidx.compose.animation.*
    import com.narrai.app.data.local.prefs.MoodStyle
    import com.narrai.app.data.local.prefs.MoodStyleManager
    import androidx.compose.runtime.collectAsState
    import androidx.hilt.navigation.compose.hiltViewModel
    import androidx.navigation.NavController
    import coil.compose.AsyncImage
    import com.narrai.app.Screen
    import com.narrai.app.presentation.editor.components.transformMoodEmoji
    import com.narrai.app.presentation.editor.model.CanvasTheme
    import com.narrai.app.presentation.editor.model.CanvasWork
    import com.narrai.app.ui.theme.*
    import java.io.File
    import java.text.SimpleDateFormat
    import java.util.*

    // Daily rotating greetings
    private val dailyGreetings = listOf(
        "How are you today?",
        "What's on your mind?",
        "Ready to capture today?",
        "Tell me about your day.",
        "What made you smile today?",
        "Something worth remembering?",
        "How does today feel?",
        "Write it down, make it real.",
        "Your story starts here.",
        "What are you feeling right now?",
        "Document this moment.",
        "Every day is worth writing.",
        "What happened today?",
        "Let it all out here.",
        "How was your day, really?",
    )

    private fun getGreetingForToday(): String {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyGreetings[dayOfYear % dailyGreetings.size]
    }

    @Composable
    fun DashboardScreen(
        navController: NavController,
        viewModel: DashboardViewModel = hiltViewModel()
    ) {
        val context = LocalContext.current
        val moodStyleManager = remember { MoodStyleManager(context) }
        val currentMoodStyle by moodStyleManager.currentStyle.collectAsState()
        val works by viewModel.works.collectAsState()
        val listState = rememberLazyListState()

        var searchQuery by remember { mutableStateOf("") }
        var greeting by remember { mutableStateOf(getGreetingForToday()) }

        DisposableEffect(Unit) {
            greeting = getGreetingForToday()
            onDispose { }
        }

        val filteredWorks = remember(works, searchQuery) {
            if (searchQuery.isBlank()) works
            else works.filter { work ->
                work.title.contains(searchQuery, ignoreCase = true) ||
                        work.moodLabel.contains(searchQuery, ignoreCase = true) ||
                        SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
                            .format(Date(work.createdAt)).contains(searchQuery, ignoreCase = true) ||
                        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                            .format(Date(work.createdAt)).contains(searchQuery, ignoreCase = true)
            }
        }

        val grouped = filteredWorks.groupBy { work ->
            SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(work.createdAt))
        }
        val sortedGroups = grouped.entries
            .sortedByDescending { (_, monthWorks) -> monthWorks.maxOf { it.createdAt } }

        Box(modifier = Modifier.fillMaxSize().background(White)) {
            Column(modifier = Modifier.fillMaxSize()) {

// In DashboardScreen.kt, replace the top bar section with:

// Edge-to-edge top bar with subtle bottom depth
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                ) {
                    // Status bar spacing - seamless integration
                    Spacer(modifier = Modifier.height(40.dp))

                    // Logo
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.narrai.app.R.drawable.narraiword),
                            contentDescription = "NarrAI",
                            modifier = Modifier.width(75.dp).height(27.dp),
                            contentScale = ContentScale.Fit
                        )
                    }

                    // Search + menu row - full width
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = { navController.navigate(Screen.Menu.route) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Menu, "Menu", tint = TextDark)
                        }

                        AlwaysOnSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Subtle bottom depth - only a thin gradient line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF000000).copy(alpha = 0.15f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Scrollable content
                if (filteredWorks.isEmpty()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        item { BannerSection(greeting = greeting) }
                        item {
                            if (searchQuery.isNotBlank()) {
                                NoSearchResults(query = searchQuery)
                            } else {
                                EmptyState(modifier = Modifier.fillParentMaxHeight(0.6f))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        item(key = "banner") { BannerSection(greeting = greeting) }

                        sortedGroups.forEach { (monthLabel, monthWorks) ->
                            item(key = "header_$monthLabel") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = monthLabel,
                                        fontFamily = Inter,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = TextDark
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFE8F0EE))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "${monthWorks.size} ${if (monthWorks.size == 1) "entry" else "entries"}",
                                            fontFamily = Inter,
                                            fontSize = 11.sp,
                                            color = Color(0xFF384A47),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            val sorted = monthWorks.sortedByDescending { it.createdAt }
                            val rows = sorted.chunked(2)

                            items(rows, key = { row -> row.first().id }) { rowWorks ->
                                key(currentMoodStyle) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        rowWorks.forEach { work ->
                                            WorkThumbnailCard(
                                                work = work,
                                                moodStyle = currentMoodStyle,
                                                onClick = {
                                                    navController.navigate("work_detail/${work.id}")
                                                },
                                                onDelete = { viewModel.deleteWork(work.id) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowWorks.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
            }

// Bottom action bar with elevation on all buttons
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Calendar button with shadow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFF0EDE8))
                        .clickable { navController.navigate(Screen.Calendar.route) }
                ) {
                    Icon(Icons.Default.CalendarMonth, "Calendar", tint = TextDark, modifier = Modifier.size(26.dp))
                }

                // Add button (FAB already has elevation, keep as is)
                FloatingActionButton(
                    onClick = { navController.navigate(Screen.Editor.route) },
                    modifier = Modifier.size(64.dp),
                    containerColor = Color(0xFFD8E5E3),
                    contentColor = Color(0xFF384A47),
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                ) {
                    Icon(Icons.Default.Add, "New", modifier = Modifier.size(32.dp))
                }

                // Profile button with shadow
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFF0EDE8))
                        .clickable { navController.navigate(Screen.Profile.route) }
                ) {
                    Icon(Icons.Default.Person, "Profile", tint = TextDark, modifier = Modifier.size(26.dp))
                }
            }
        }
    }

    @Composable
    private fun AlwaysOnSearchBar(
        query: String,
        onQueryChange: (String) -> Unit,
        modifier: Modifier = Modifier
    ) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFF5F5F5),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.Search,
                    "Search",
                    tint = TextDark.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        fontFamily = Inter,
                        fontSize = 14.sp,
                        color = TextDark
                    ),
                    cursorBrush = SolidColor(TextDark),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        if (query.isEmpty()) {
                            Text(
                                "Search by title, mood, or date...",
                                fontFamily = Inter,
                                fontSize = 14.sp,
                                color = TextDark.copy(alpha = 0.4f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                )

                if (query.isNotEmpty()) {
                    TextButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            "Clear",
                            fontFamily = Inter,
                            fontSize = 13.sp,
                            color = Color(0xFF384A47),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun NoSearchResults(query: String) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("🔍", fontSize = 56.sp)
            Spacer(Modifier.height(16.dp))
            Text("No results found", fontFamily = DMSerifDisplay, fontSize = 20.sp, color = TextDark)
            Spacer(Modifier.height(8.dp))
            Text(
                "We couldn't find any entries matching \"$query\"",
                fontFamily = Inter,
                fontSize = 14.sp,
                color = TextDark.copy(alpha = 0.5f),
                textAlign = TextAlign.Center
            )
        }
    }

    @Composable
    private fun BannerSection(greeting: String) {
        val imageShape = remember {
            object : Shape {
                override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                    val slant = 60f
                    val path = Path().apply {
                        moveTo(0f, slant)
                        lineTo(size.width, 0f)
                        lineTo(size.width, size.height - slant)
                        lineTo(0f, size.height)
                        close()
                    }
                    return Outline.Generic(path)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(Color(0xFFF0EDE8))
        ) {
            Image(
                painter = painterResource(id = com.narrai.app.R.drawable.bgpic),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.4f)
                    .scale(scaleX = -1f, scaleY = 1f)
                    .rotate(8f)
                    .clip(imageShape),
                contentScale = ContentScale.Crop
            )

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        greeting,
                        fontFamily = DMSerifDisplay,
                        fontSize = 24.sp,
                        fontStyle = FontStyle.Italic,
                        color = TextDark.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(2.dp)
                            .background(
                                brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(
                                        TextDark.copy(alpha = 0.3f),
                                        TextDark.copy(alpha = 0.6f),
                                        TextDark.copy(alpha = 0.3f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }

    @Composable
    private fun WorkThumbnailCard(
        work: CanvasWork,
        moodStyle: MoodStyle,
        onClick: () -> Unit,
        onDelete: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val theme = runCatching { CanvasTheme.valueOf(work.theme) }.getOrDefault(CanvasTheme.GRID_BEIGE)
        val dayStr = SimpleDateFormat("d", Locale.getDefault()).format(Date(work.createdAt))
        val displayMood = if (work.moodEmoji.isNotEmpty()) transformMoodEmoji(work.moodEmoji, moodStyle) else ""

        Card(
            modifier = modifier
                .aspectRatio(CanvasConstants.ASPECT_RATIO)
                .clickable { onClick() },
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = theme.backgroundColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (work.thumbnailPath.isNotEmpty() && File(work.thumbnailPath).exists()) {
                    AsyncImage(
                        model = File(work.thumbnailPath),
                        contentDescription = "Canvas snapshot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = if (displayMood.isNotEmpty()) displayMood else "📄", fontSize = 32.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.30f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(dayStr, fontFamily = DMSerifDisplay, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }

                if (displayMood.isNotEmpty()) {
                    Text(displayMood, fontSize = 14.sp, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.30f))
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    Text(
                        work.title,
                        fontFamily = Inter,
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    @Composable
    private fun EmptyState(modifier: Modifier = Modifier) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("📝", fontSize = 48.sp)
            Spacer(Modifier.height(16.dp))
            Text("No entries yet", fontFamily = DMSerifDisplay, fontSize = 20.sp, color = TextDark)
            Spacer(Modifier.height(8.dp))
            Text("Tap + to create your first canvas", fontFamily = Inter, fontSize = 14.sp, color = TextDark.copy(alpha = 0.5f))
        }
    }