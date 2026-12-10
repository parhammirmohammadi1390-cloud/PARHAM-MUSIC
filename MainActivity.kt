package com.parham.music

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class Song(val id: Long, val title: String, val artist: String, val uri: Uri)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent {
            ParhamMusicApp(
                songsProvider = { loadSongs() },
                onPlaySong = { songs, index ->
                    val p = player ?: return@ParhamMusicApp
                    p.setMediaItems(songs.map { MediaItem.fromUri(it.uri) }, index, 0L)
                    p.prepare()
                    p.play()
                },
                onToggle = {
                    player?.let { if (it.isPlaying) it.pause() else it.play() }
                },
                onNext = { player?.seekToNextMediaItem() },
                onPrevious = { player?.seekToPreviousMediaItem() },
                isPlaying = { player?.isPlaying == true }
            )
        }
    }

    private fun loadSongs(): List<Song> {
        val list = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        contentResolver.query(
            collection, projection, selection, null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: "Unknown title"
                val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "هنرمند ناشناس"
                list += Song(id, title, artist, ContentUris.withAppendedId(collection, id))
            }
        }
        return list
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

@Composable
fun ParhamMusicApp(
    songsProvider: () -> List<Song>,
    onPlaySong: (List<Song>, Int) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    isPlaying: () -> Boolean
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var selected by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val permission = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    fun refresh() { songs = songsProvider() }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) refresh() }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            refresh()
        } else {
            launcher.launch(permission)
        }
    }

    val filtered = songs.filter {
        it.title.contains(query, true) || it.artist.contains(query, true)
    }
    val current = songs.getOrNull(selected)

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFB69CFF),
            secondary = Color(0xFF65D6E8),
            background = Color(0xFF090B14),
            surface = Color(0xFF151827)
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF202044), Color(0xFF0B0D18), Color(0xFF080A11)))
            )
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("PARHAM", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("M U S I C", color = Color(0xFFB69CFF), fontSize = 12.sp, letterSpacing = 5.sp)
                    }
                    Surface(shape = CircleShape, color = Color(0xFF292542)) {
                        Icon(Icons.Default.GraphicEq, null, tint = Color(0xFFB69CFF), modifier = Modifier.padding(12.dp).size(25.dp))
                    }
                }
                Spacer(Modifier.height(22.dp))
                Text("کتابخانه موسیقی تو", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("${songs.size} آهنگ در دستگاه", color = Color(0xFF9CA3B8), fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("جست‌وجوی آهنگ یا خواننده...", color = Color(0xFF8990A6)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFFB69CFF)) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF9C82F5),
                        unfocusedBorderColor = Color(0xFF34384B),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("همه آهنگ‌ها", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { refresh() }) {
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("به‌روزرسانی")
                    }
                }
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
                    itemsIndexed(filtered) { _, song ->
                        val realIndex = songs.indexOf(song)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp)
                                .background(if (realIndex == selected) Color(0x443F3470) else Color(0x221B2032), RoundedCornerShape(16.dp))
                                .clickable {
                                    selected = realIndex
                                    onPlaySong(songs, realIndex)
                                    playing = true
                                }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF302B50)) {
                                Icon(Icons.Default.MusicNote, null, tint = Color(0xFFB69CFF), modifier = Modifier.padding(12.dp).size(23.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(song.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, color = Color(0xFF9CA3B8), fontSize = 12.sp, maxLines = 1)
                            }
                            if (realIndex == selected) Icon(Icons.Default.Equalizer, null, tint = Color(0xFFB69CFF))
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.LibraryMusic, null, tint = Color(0xFF777D95), modifier = Modifier.size(42.dp))
                                Spacer(Modifier.height(10.dp))
                                Text(if (songs.isEmpty()) "هنوز آهنگی پیدا نشده" else "نتیجه‌ای پیدا نشد", color = Color.White)
                                Text("مجوز دسترسی به فایل‌های صوتی را بررسی کن.", color = Color(0xFF9CA3B8), fontSize = 12.sp)
                            }
                        }
                    }
                }
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    color = Color(0xFF20243A),
                    shape = RoundedCornerShape(22.dp),
                    tonalElevation = 6.dp
                ) {
                    Column(Modifier.padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF39315F)) {
                                Icon(Icons.Default.Album, null, tint = Color(0xFFB69CFF), modifier = Modifier.padding(11.dp).size(25.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(current?.title ?: "هنوز آهنگی انتخاب نشده", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(current?.artist ?: "یک آهنگ از کتابخانه انتخاب کن", color = Color(0xFF9CA3B8), fontSize = 12.sp)
                            }
                            Icon(Icons.Default.FavoriteBorder, null, tint = Color(0xFFB69CFF))
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { 0f },
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = Color(0xFFB69CFF),
                            trackColor = Color(0xFF41445A)
                        )
                        Spacer(Modifier.height(7.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                            Surface(shape = CircleShape, color = Color(0xFFB69CFF)) {
                                IconButton(onClick = {
                                    if (selected >= 0) {
                                        onToggle()
                                        playing = !playing
                                    }
                                }) {
                                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color(0xFF111322), modifier = Modifier.size(32.dp))
                                }
                            }
                            IconButton(onClick = {
                                if (selected < songs.lastIndex) {
                                    selected++
                                    onPlaySong(songs, selected)
                                    playing = true
                                } else onNext()
                            }) { Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
                        }
                    }
                }
            }
        }
    }
}
