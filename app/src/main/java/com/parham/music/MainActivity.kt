
package com.parham.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import android.net.Uri

data class Song(
    val title: String,
    val artist: String,
    val uri: Uri
)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)

        val player = ExoPlayer.Builder(this).build()

        setContent {
            ParhamMusic(player)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}

@Composable
fun ParhamMusic(player: ExoPlayer) {

    val context = androidx.compose.ui.platform.LocalContext.current

    var songs by remember { mutableStateOf(listOf<Song>()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var playing by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(false) }

    fun loadSongs() {
        val result = mutableListOf<Song>()

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} ASC"
        )?.use { cursor ->

            val idColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media._ID
            )

            val titleColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.TITLE
            )

            val artistColumn = cursor.getColumnIndexOrThrow(
                MediaStore.Audio.Media.ARTIST
            )

            while (cursor.moveToNext()) {

                val id = cursor.getLong(idColumn)

                val title = cursor.getString(titleColumn) ?: "Unknown"

                val artist = cursor.getString(artistColumn) ?: "Unknown Artist"

                val uri = Uri.withAppendedPath(
                    collection,
                    id.toString()
                )

                result.add(Song(title, artist, uri))
            }
        }

        songs = result
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            permissionGranted = granted
            if (granted) loadSongs()
        }

    LaunchedEffect(Unit) {

        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (
            ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            permissionGranted = true
            loadSongs()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFB388FF),
            background = Color(0xFF101018),
            surface = Color(0xFF1B1B29)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF101018))
                .padding(20.dp)
        ) {

            Text(
                "PARHAM MUSIC",
                color = Color.White,
                fontSize = 29.sp
            )

            Text(
                "YOUR MUSIC. YOUR WORLD.",
                color = Color(0xFFB388FF),
                fontSize = 12.sp
            )

            Spacer(Modifier.height(25.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF24243A)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFFB388FF),
                        modifier = Modifier.size(65.dp)
                    )

                    Text(
                        selectedSong?.title ?: "Nothing Playing",
                        color = Color.White,
                        fontSize = 19.sp
                    )

                    Text(
                        selectedSong?.artist ?: "Select a song",
                        color = Color.LightGray
                    )

                    Spacer(Modifier.height(18.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        IconButton(
                            onClick = {
                                if (player.isPlaying) {
                                    player.pause()
                                    playing = false
                                } else {
                                    player.play()
                                    playing = true
                                }
                            }
                        ) {
                            Icon(
                                if (playing) Icons.Default.Pause
                                else Icons.Default.PlayArrow,
                                contentDescription = "Play Pause",
                                tint = Color.White,
                                modifier = Modifier.size(48.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                player.seekTo(0)
                                player.play()
                                playing = true
                            }
                        ) {
                            Icon(
                                Icons.Default.Replay,
                                contentDescription = "Replay",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(25.dp))

            Text(
                "YOUR LIBRARY",
                color = Color(0xFFB388FF),
                fontSize = 18.sp
            )

            Spacer(Modifier.height(12.dp))

            if (!permissionGranted) {

                Text(
                    "Audio permission is required.",
                    color = Color.White
                )

            } else if (songs.isEmpty()) {

                Text(
                    "No music found on your device.",
                    color = Color.LightGray
                )

            } else {

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    items(songs) { song ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {

                                    selectedSong = song

                                    player.setMediaItem(
                                        MediaItem.fromUri(song.uri)
                                    )

                                    player.prepare()
                                    player.play()

                                    playing = true
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFF202032)
                            ),
                            shape = RoundedCornerShape(15.dp)
                        ) {

                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {

                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color(0xFFB388FF)
                                )

                                Spacer(Modifier.width(12.dp))

                                Column {
                                    Text(
                                        song.title,
                                        color = Color.White
                                    )

                                    Text(
                                        song.artist,
                                        color = Color.LightGray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
