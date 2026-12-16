package com.example.androidtv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import androidx.tv.material3.Button

data class Title(
    val name: String,
    val subtitle: String,
    val accent: Color,
)

private val catalog = listOf(
    Title("Neon Horizon", "Original science fiction", Color(0xFF355C7D)),
    Title("Quiet Signals", "Mystery series", Color(0xFF6C5B7B)),
    Title("Beyond the Peak", "Nature documentary", Color(0xFF4A7C59)),
    Title("The Last Harbor", "Drama", Color(0xFF9A6F4A)),
    Title("Orbital Dawn", "Space adventure", Color(0xFF2A6F97)),
    Title("Wild Frequency", "Music documentary", Color(0xFF7D4F50)),
)

@OptIn(ExperimentalTvMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                HomeScreen()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeScreen() {
    var selectedTitle by remember { mutableStateOf(catalog.first()) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090E14))
    ) {
        NavigationRail()

        TvLazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentPadding = PaddingValues(bottom = 48.dp),
        ) {
            item {
                FeaturedArea(
                    title = selectedTitle,
                    onPlay = { /* Playback integration goes here. */ },
                )
            }
            item {
                Text(
                    text = "Popular now",
                    modifier = Modifier.padding(start = 32.dp, top = 28.dp, bottom = 14.dp),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(catalog) { title ->
                        CatalogCard(
                            title = title,
                            selected = selectedTitle == title,
                            onFocus = { selectedTitle = title },
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }
}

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
        listOf("Home", "Search", "Library", "Settings").forEachIndexed { index, label ->
            Text(
                text = if (index == 0) "●" else label.take(1),
                color = if (index == 0) Color(0xFF63B3FF) else Color(0xFF8C98A4),
                fontSize = if (index == 0) 16.sp else 22.sp,
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun FeaturedArea(title: Title, onPlay: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(390.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(title.accent, title.accent.copy(alpha = 0.35f), Color(0xFF090E14)),
                )
            )
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 32.dp, bottom = 48.dp)
                .fillMaxWidth(0.58f),
        ) {
            Text(
                text = title.name,
                fontSize = 46.sp,
                lineHeight = 50.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = title.subtitle,
                modifier = Modifier.padding(top = 8.dp),
                color = Color(0xFFE2E8F0),
                fontSize = 20.sp,
            )
            Text(
                text = "A clean-room streaming interface demo with keyboard and remote navigation.",
                modifier = Modifier.padding(top = 14.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = Color(0xFFCBD5DF),
            )
            Row(modifier = Modifier.padding(top = 20.dp)) {
                Button(onClick = onPlay) {
                    Text(text = "Play")
                }
                Spacer(modifier = Modifier.width(12.dp))
                androidx.tv.material3.OutlinedButton(onClick = {}) {
                    Text(text = "Details")
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CatalogCard(title: Title, selected: Boolean, onFocus: () -> Unit) {
    Card(
        onClick = onFocus,
        modifier = Modifier
            .width(210.dp)
            .height(118.dp),
        colors = CardDefaults.colors(
            containerColor = title.accent,
            focusedContainerColor = title.accent,
        ),
        border = CardDefaults.border(
            border = Border.None,
            focusedBorder = Border(
                border = androidx.compose.foundation.BorderStroke(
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
                .padding(14.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Text(
                text = title.name,
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
