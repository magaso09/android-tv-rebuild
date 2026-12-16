package com.example.androidtv

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

data class Title(
    val id: String,
    val name: String,
    val subtitle: String,
    val accent: Color,
)

private val catalog = listOf(
    Title("slot-1", "Movie 1", "Video library", Color(0xFF355C7D)),
    Title("slot-2", "Movie 2", "Video library", Color(0xFF6C5B7B)),
    Title("slot-3", "Movie 3", "Video library", Color(0xFF4A7C59)),
    Title("slot-4", "Movie 4", "Video library", Color(0xFF9A6F4A)),
    Title("slot-5", "Movie 5", "Video library", Color(0xFF2A6F97)),
    Title("slot-6", "Movie 6", "Video library", Color(0xFF7D4F50)),
)

@OptIn(ExperimentalTvMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                StreamRebuildApp()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StreamRebuildApp() {
    var playerSource by rememberSaveable { mutableStateOf<String?>(null) }

    if (playerSource == null) {
        HomeScreen(onPlay = { playerSource = it })
    } else {
        PlayerScreen(
            source = playerSource.orEmpty(),
            onBack = { playerSource = null },
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeScreen(onPlay: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("movie_sources", android.content.Context.MODE_PRIVATE)
    }
    val phoneLayout = LocalConfiguration.current.screenWidthDp < 600
    var selectedTitleId by rememberSaveable { mutableStateOf(catalog.first().id) }
    val selectedTitle = catalog.firstOrNull { it.id == selectedTitleId } ?: catalog.first()
    var titleNames by remember {
        mutableStateOf(
            catalog.mapNotNull { title ->
                prefs.getString(titleKey(title), null)?.let { title.id to it }
            }.toMap()
        )
    }
    val selectedTitleName = titleNames[selectedTitle.id] ?: selectedTitle.name
    var sources by remember {
        mutableStateOf(
            catalog.mapNotNull { title ->
                prefs.getString(sourceKey(title), null)?.let { title.id to it }
            }.toMap()
        )
    }
    var showSourceDialog by rememberSaveable { mutableStateOf(false) }
    var urlDraft by rememberSaveable { mutableStateOf("") }
    var titleDraft by rememberSaveable { mutableStateOf(selectedTitleName) }
    var sourceError by rememberSaveable { mutableStateOf<String?>(null) }

    fun saveSource(source: String) {
        val savedTitle = titleDraft.trim().ifBlank { selectedTitleName }
        prefs.edit()
            .putString(sourceKey(selectedTitle), source)
            .putString(titleKey(selectedTitle), savedTitle)
            .apply()
        sources = sources + (selectedTitle.id to source)
        titleNames = titleNames + (selectedTitle.id to savedTitle)
        showSourceDialog = false
        sourceError = null
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                val fileName = context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
                if (!fileName.isNullOrBlank()) {
                    titleDraft = fileName.substringBeforeLast('.', fileName)
                }
                saveSource(uri.toString())
            } catch (_: SecurityException) {
                sourceError = "Android did not allow continued access to that file. Please choose it again."
                showSourceDialog = true
            }
        }
    }

    fun playSelected() {
        val source = sources[selectedTitle.id]
        if (source == null) {
            titleDraft = selectedTitleName
            urlDraft = ""
            sourceError = null
            showSourceDialog = true
        } else {
            onPlay(source)
        }
    }

    val content: @Composable () -> Unit = {
        Column {
            FeaturedArea(
                title = selectedTitleName,
                subtitle = selectedTitle.subtitle,
                accent = selectedTitle.accent,
                hasVideo = sources.containsKey(selectedTitle.id),
                phoneLayout = phoneLayout,
                onPlay = ::playSelected,
                onChooseVideo = {
                    titleDraft = selectedTitleName
                    urlDraft = ""
                    sourceError = null
                    showSourceDialog = true
                },
            )
            Text(
                text = "Your movies",
                modifier = Modifier.padding(
                    start = if (phoneLayout) 20.dp else 32.dp,
                    top = 24.dp,
                    bottom = 14.dp,
                ),
                fontSize = if (phoneLayout) 22.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF4F7FA),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (phoneLayout) 20.dp else 32.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(catalog) { title ->
                    CatalogCard(
                        title = titleNames[title.id] ?: title.name,
                        accent = title.accent,
                        selected = selectedTitle == title,
                        hasVideo = sources.containsKey(title.id),
                        phoneLayout = phoneLayout,
                        onSelect = { selectedTitleId = title.id },
                    )
                }
            }
            Text(
                text = "Choose a title, then select a video file on your phone or paste a direct HTTPS video URL.",
                modifier = Modifier.padding(
                    start = if (phoneLayout) 20.dp else 32.dp,
                    top = 18.dp,
                    end = 20.dp,
                    bottom = 28.dp,
                ),
                color = Color(0xFFB7C4D0),
                fontSize = 14.sp,
            )
        }
    }

    if (phoneLayout) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090E14)),
        ) {
            Text(
                text = "STREAM REBUILD",
                modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp),
                color = Color(0xFF63B3FF),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.4.sp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                content()
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090E14)),
        ) {
            NavigationRail()
            TvLazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(bottom = 48.dp),
            ) {
                item { content() }
            }
        }
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            title = { androidx.compose.material3.Text("Add a movie") },
            text = {
                Column {
                    androidx.compose.material3.Text(
                        "Choose a video stored on this device, or enter a direct HTTPS URL to a video you are allowed to watch."
                    )
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        label = { androidx.compose.material3.Text("Movie title") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            sourceError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        label = { androidx.compose.material3.Text("Video URL") },
                        placeholder = { androidx.compose.material3.Text("https://example.com/movie.mp4") },
                        singleLine = true,
                        isError = sourceError != null,
                    )
                    if (sourceError != null) {
                        androidx.compose.material3.Text(
                            text = sourceError.orEmpty(),
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        val uri = Uri.parse(urlDraft.trim())
                        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
                            sourceError = "Enter a valid HTTPS video URL."
                        } else {
                            saveSource(uri.toString())
                        }
                    }
                ) {
                    androidx.compose.material3.Text("Save URL")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showSourceDialog = false
                            videoPicker.launch(arrayOf("video/*"))
                        }
                    ) {
                        androidx.compose.material3.Text("Choose file")
                    }
                    TextButton(onClick = { showSourceDialog = false }) {
                        androidx.compose.material3.Text("Cancel")
                    }
                }
            },
        )
    }
}

private fun sourceKey(title: Title): String = "video:${title.id}"

private fun titleKey(title: Title): String = "title:${title.id}"

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NavigationRail() {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(110.dp)
            .background(Color(0xFF101820))
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        listOf("Home", "Library").forEachIndexed { index, label ->
            Text(
                text = if (index == 0) "●" else "▣",
                color = if (index == 0) Color(0xFF63B3FF) else Color(0xFF8C98A4),
                fontSize = 22.sp,
            )
            Text(
                text = label,
                color = Color(0xFFB7C4D0),
                fontSize = 12.sp,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FeaturedArea(
    title: String,
    subtitle: String,
    accent: Color,
    hasVideo: Boolean,
    phoneLayout: Boolean,
    onPlay: () -> Unit,
    onChooseVideo: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (phoneLayout) 350.dp else 390.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(accent, accent.copy(alpha = 0.48f), Color(0xFF090E14)),
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = if (phoneLayout) 20.dp else 32.dp,
                    end = 20.dp,
                    bottom = if (phoneLayout) 28.dp else 48.dp,
                )
                .fillMaxWidth(if (phoneLayout) 1f else 0.64f),
        ) {
            Text(
                text = title,
                fontSize = if (phoneLayout) 34.sp else 46.sp,
                lineHeight = if (phoneLayout) 39.sp else 50.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
            Text(
                text = subtitle,
                modifier = Modifier.padding(top = 6.dp),
                color = Color(0xFFE2E8F0),
                fontSize = if (phoneLayout) 17.sp else 20.sp,
            )
            Text(
                text = if (hasVideo) "Ready to watch" else "Add a video file or stream URL to watch this title.",
                modifier = Modifier.padding(top = 10.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = Color(0xFFE2E8F0),
                fontSize = 14.sp,
            )
            Row(
                modifier = Modifier.padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = onPlay) {
                    Text(
                        text = if (hasVideo) "Play" else "Add video",
                        color = Color(0xFF07111B),
                    )
                }
                androidx.tv.material3.OutlinedButton(onClick = onChooseVideo) {
                    Text(
                        text = if (hasVideo) "Change video" else "Choose source",
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CatalogCard(
    title: String,
    accent: Color,
    selected: Boolean,
    hasVideo: Boolean,
    phoneLayout: Boolean,
    onSelect: () -> Unit,
) {
    Card(
        onClick = onSelect,
        modifier = Modifier
            .width(if (phoneLayout) 160.dp else 210.dp)
            .height(if (phoneLayout) 108.dp else 118.dp)
            .onFocusChanged { if (it.isFocused) onSelect() }
            .focusable(),
        colors = CardDefaults.colors(
            containerColor = accent,
            focusedContainerColor = accent,
        ),
        border = CardDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                border = BorderStroke(
                    width = 3.dp,
                    brush = Brush.linearGradient(listOf(Color.White, Color(0xFF63B3FF))),
                )
            ),
        ),
        scale = CardDefaults.scale(focusedScale = 1.03f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC090E14)),
                    )
                )
                .padding(12.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column {
                Text(
                    text = if (hasVideo) "VIDEO READY" else "ADD VIDEO",
                    color = Color(0xFFDCEBFA),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = title,
                    modifier = Modifier.padding(top = 4.dp),
                    fontSize = if (phoneLayout) 15.sp else 17.sp,
                    color = Color.White,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlayerScreen(source: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var playbackError by remember(source) { mutableStateOf<String?>(null) }
    val exoPlayer = remember(source) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(source))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: "This video could not be played."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    useController = true
                    player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { it.player = exoPlayer },
        )
        androidx.compose.material3.TextButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            androidx.compose.material3.Text("Back to movies")
        }
        if (playbackError != null) {
            androidx.compose.material3.Text(
                text = playbackError.orEmpty(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xCC101820))
                    .padding(18.dp),
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
    }
}
