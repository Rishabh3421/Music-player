package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.model.Track
import com.example.player.MusicPlayerManager
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MusicViewModel

val LimeGreen = Color(0xFFD4FF59)
val DarkBackground = Color(0xFF0F0F13)
val SurfaceDark = Color(0xFF1C1C22)
val TextGrey = Color(0xFFA0A0A0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme(darkTheme = true) {
                MusicApp()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        MusicPlayerManager.release()
    }
}

@Composable
fun MusicApp(viewModel: MusicViewModel = viewModel()) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        MusicPlayerManager.initialize(context)
    }

    val tracks by viewModel.tracks.collectAsState()
    val likedTracks by viewModel.likedTracks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    val currentTrack by MusicPlayerManager.currentTrack.collectAsState()
    var showFullScreenPlayer by remember { mutableStateOf(false) }
    
    var selectedTab by remember { mutableStateOf("All") }
    var isSearchActive by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        if (!isSearchActive) {
            when (selectedTab) {
                "All" -> viewModel.loadTrending()
                "Liked Songs" -> { /* Handled locally */ }
                else -> viewModel.search(selectedTab)
            }
        }
    }

    val displayedTracks = if (selectedTab == "Liked Songs") likedTracks else tracks

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DarkBackground,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Nav Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { /* Handle back if needed */ },
                        modifier = Modifier
                            .size(40.dp)
                            .background(SurfaceDark, CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "My Music",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(
                        onClick = { isSearchActive = !isSearchActive },
                        modifier = Modifier
                            .size(40.dp)
                            .background(SurfaceDark, CircleShape)
                    ) {
                        Icon(if (isSearchActive) Icons.Default.Close else Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                    }
                }

                // Search Bar
                if (isSearchActive) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.search(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        placeholder = { Text("Search songs, artists...", color = TextGrey) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LimeGreen,
                            unfocusedBorderColor = SurfaceDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = LimeGreen
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp)
                    )
                }

                // Filter Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val tabs = listOf("All", "Liked Songs", "Hip Hop", "Electronic", "Lo-Fi", "Pop", "Rock")
                    items(tabs) { tab ->
                        val isSelected = tab == selectedTab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) LimeGreen else SurfaceDark)
                                .clickable { selectedTab = tab }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = tab,
                                color = if (isSelected) Color.Black else Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                if (isLoading && displayedTracks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = LimeGreen)
                    }
                } else if (error != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = error ?: "Unknown error", color = MaterialTheme.colorScheme.error)
                    }
                } else if (displayedTracks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "No tracks found.", color = TextGrey)
                    }
                } else {
                    if (selectedTab == "All" && !isSearchActive) {
                        val recentTracks by viewModel.recentlyPlayed.collectAsState()
                        val popularTracks by viewModel.popular.collectAsState()
                        
                        AllSectionContent(
                            tracks = tracks,
                            recentTracks = recentTracks,
                            popularTracks = popularTracks,
                            onSeeAllClick = { category -> selectedTab = category }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 120.dp, start = 24.dp, end = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(displayedTracks) { track ->
                                TrackListItem(
                                    track = track, 
                                    onClick = { MusicPlayerManager.playTrack(track, displayedTracks) }
                                )
                            }
                        }
                    }
                }
            }

            // Floating Mini Player
            if (currentTrack != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                ) {
                    MiniPlayer(
                        track = currentTrack!!,
                        onClick = { showFullScreenPlayer = true }
                    )
                }
            }
        }
    }

    if (showFullScreenPlayer && currentTrack != null) {
        FullScreenPlayerDialog(
            track = currentTrack!!,
            onDismiss = { showFullScreenPlayer = false },
            viewModel = viewModel
        )
    }
}

@Composable
fun TrackListItem(track: Track, onClick: () -> Unit) {
    val isPlaying by MusicPlayerManager.isPlaying.collectAsState()
    val currentTrack by MusicPlayerManager.currentTrack.collectAsState()
    val isCurrent = currentTrack?.trackId == track.trackId

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = track.artworkUrlSmall,
            contentDescription = "Album Art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.trackName,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "By ${track.artistName} • 3:42",
                color = TextGrey,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(SurfaceDark, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCurrent && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MiniPlayer(track: Track, onClick: () -> Unit) {
    val isPlaying by MusicPlayerManager.isPlaying.collectAsState()
    
    Row(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .background(SurfaceDark.copy(alpha = 0.95f), RoundedCornerShape(32.dp))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(32.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = track.artworkUrlSmall,
            contentDescription = "Album Art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.DarkGray)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.trackName,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artistName,
                color = TextGrey,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        
        IconButton(onClick = { MusicPlayerManager.togglePlayPause() }) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Play/Pause",
                tint = Color.White
            )
        }
        IconButton(onClick = { MusicPlayerManager.nextTrack() }) {
            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
        }
    }
}

@Composable
fun FullScreenPlayerDialog(track: Track, onDismiss: () -> Unit, viewModel: MusicViewModel) {
    val isPlaying by MusicPlayerManager.isPlaying.collectAsState()
    val progress by MusicPlayerManager.progress.collectAsState()
    val isLooping by MusicPlayerManager.isLooping.collectAsState()
    val isShuffle by MusicPlayerManager.isShuffle.collectAsState()
    val likedTracks by viewModel.likedTracks.collectAsState()
    
    val isLiked = likedTracks.any { it.trackId == track.trackId }
    val currentPlaylist by MusicPlayerManager.currentPlaylist.collectAsState()
    var showQueue by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Blurred Background
            AsyncImage(
                model = track.artworkUrlLarge ?: track.artworkUrlSmall,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(50.dp)
            )
            
            // Gradient Overlay to darken background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.3f),
                                Color.Black.copy(alpha = 0.7f),
                                Color.Black.copy(alpha = 0.9f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    IconButton(
                        onClick = { viewModel.toggleLike(track) },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) LimeGreen else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(0.2f))

                if (showQueue) {
                    // Queue List
                    Text(
                        text = "Up Next",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 16.dp)
                    )
                    
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(currentPlaylist) { queueTrack ->
                            TrackListItem(
                                track = queueTrack,
                                onClick = { MusicPlayerManager.playTrack(queueTrack, currentPlaylist) }
                            )
                        }
                    }
                } else {
                    // Album Art
                    AsyncImage(
                        model = track.artworkUrlLarge ?: track.artworkUrlSmall,
                        contentDescription = "Album Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 40.dp)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                    )
                    
                    Spacer(modifier = Modifier.height(40.dp))
                    
                    Text(
                        text = track.trackName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 32.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = track.artistName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextGrey,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.weight(1f))
                }
                
                // Progress Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                ) {
                    Slider(
                        value = progress,
                        onValueChange = { MusicPlayerManager.seekTo(it) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = LimeGreen,
                            activeTrackColor = LimeGreen,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0:28", color = TextGrey, fontSize = 12.sp)
                        Text("-2:15", color = TextGrey, fontSize = 12.sp)
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { MusicPlayerManager.toggleShuffle() }) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) LimeGreen else Color.White
                        )
                    }
                    
                    IconButton(
                        onClick = { MusicPlayerManager.previousTrack() }, 
                        modifier = Modifier.size(48.dp).background(SurfaceDark.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                    }
                    
                    IconButton(
                        onClick = { MusicPlayerManager.togglePlayPause() },
                        modifier = Modifier
                            .size(72.dp)
                            .background(LimeGreen, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.Black,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    
                    IconButton(
                        onClick = { MusicPlayerManager.nextTrack() }, 
                        modifier = Modifier.size(48.dp).background(SurfaceDark.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
                    }
                    
                    IconButton(onClick = { showQueue = !showQueue }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic, 
                            contentDescription = "Queue", 
                            tint = if (showQueue) LimeGreen else Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

@Composable
fun AllSectionContent(
    tracks: List<Track>,
    recentTracks: List<Track>,
    popularTracks: List<Track>,
    onSeeAllClick: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        if (tracks.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                val featuredTracks = remember(tracks) { tracks.take(5) }
                AutoScrollingHeroCarousel(featuredTracks = featuredTracks)
            }
        }
        
        if (recentTracks.isNotEmpty()) {
            item {
                HorizontalTrackList(
                    title = "New Music",
                    tracks = recentTracks,
                    onTrackClick = { track -> MusicPlayerManager.playTrack(track, recentTracks) },
                    onSeeAllClick = { onSeeAllClick("Pop") }
                )
            }
        }
        
        if (popularTracks.isNotEmpty()) {
            item {
                HorizontalTrackList(
                    title = "New Album",
                    tracks = popularTracks,
                    onTrackClick = { track -> MusicPlayerManager.playTrack(track, popularTracks) },
                    onSeeAllClick = { onSeeAllClick("Hip Hop") }
                )
            }
        }

        if (tracks.size >= 10) {
            item {
                val chillTracks = remember(tracks) { tracks.shuffled().take(8) }
                HorizontalTrackList(
                    title = "Chill Vibes",
                    tracks = chillTracks,
                    onTrackClick = { track -> MusicPlayerManager.playTrack(track, chillTracks) },
                    onSeeAllClick = { onSeeAllClick("Lo-Fi") }
                )
            }
        }
        
        if (tracks.size >= 15) {
            item {
                val raveTracks = remember(tracks) { tracks.shuffled().take(8) }
                HorizontalTrackList(
                    title = "Rave Essentials",
                    tracks = raveTracks,
                    onTrackClick = { track -> MusicPlayerManager.playTrack(track, raveTracks) },
                    onSeeAllClick = { onSeeAllClick("Electronic") }
                )
            }
        }
    }
}

@Composable
fun AutoScrollingHeroCarousel(featuredTracks: List<Track>) {
    val pagerState = rememberPagerState(pageCount = { featuredTracks.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(3000)
            if (featuredTracks.isNotEmpty()) {
                val nextPage = (pagerState.currentPage + 1) % featuredTracks.size
                pagerState.animateScrollToPage(nextPage)
            }
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth()
    ) { page ->
        val track = featuredTracks[page]
        HeroBanner(track = track, onClick = { MusicPlayerManager.playTrack(track, featuredTracks) })
    }
}

@Composable
fun HeroBanner(track: Track, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(180.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF38902A))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = track.artworkUrlLarge ?: track.artworkUrlSmall,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.65f)
                .align(Alignment.CenterEnd)
        )
        // Gradient overlay from left to right (green to transparent)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF38902A),
                            Color(0xFF38902A).copy(alpha = 0.9f),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = Float.POSITIVE_INFINITY // Let it fade out automatically
                    )
                )
        )
        
        // Text and Play Button
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Text(
                    text = track.trackName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artistName,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color.White, CircleShape)
                    .align(Alignment.BottomEnd),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun HorizontalTrackList(title: String, tracks: List<Track>, onTrackClick: (Track) -> Unit, onSeeAllClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "See all",
                color = TextGrey,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onSeeAllClick)
                    .padding(4.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(tracks) { track ->
                HorizontalTrackItem(track = track, onClick = { onTrackClick(track) })
            }
        }
    }
}

@Composable
fun HorizontalTrackItem(track: Track, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = track.artworkUrlSmall,
            contentDescription = "Album Art",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.trackName,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artistName,
            color = TextGrey,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}