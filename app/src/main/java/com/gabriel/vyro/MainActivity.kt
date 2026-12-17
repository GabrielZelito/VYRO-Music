package com.gabriel.vyro

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(this, token).buildAsync()
        controllerFuture?.addListener({
            mediaController = controllerFuture?.get()
        }, ContextCompat.getMainExecutor(this))

        setContent {
            VyroTheme {
                VyroApp(
                    onPlay = { track, queue ->
                        val player = mediaController ?: return@VyroApp
                        val items = queue.map {
                            MediaItem.Builder().setUri(it.uri)
                                .setMediaId(it.id.toString())
                                .setMediaMetadata(
                                    androidx.media3.common.MediaMetadata.Builder()
                                        .setTitle(it.title)
                                        .setArtist(it.artist)
                                        .setAlbumTitle(it.album)
                                        .build()
                                ).build()
                        }
                        player.setMediaItems(items, queue.indexOfFirst { it.id == track.id }, 0L)
                        player.prepare()
                        player.play()
                    },
                    onToggle = {
                        mediaController?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                    onNext = { mediaController?.seekToNextMediaItem() },
                    onPrevious = { mediaController?.seekToPreviousMediaItem() },
                    isPlaying = { mediaController?.isPlaying == true }
                )
            }
        }
    }

    override fun onDestroy() {
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VyroApp(
    onPlay: (MusicTrack, List<MusicTrack>) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    isPlaying: () -> Boolean
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var tracks by remember { mutableStateOf(emptyList<MusicTrack>()) }
    var selected by remember { mutableStateOf<MusicTrack?>(null) }
    var tab by remember { mutableStateOf("Músicas") }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf("Título") }
    var ascending by remember { mutableStateOf(true) }
    var showSort by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showPlayer by remember { mutableStateOf(false) }
    var permissionGranted by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            tracks = withContext(Dispatchers.IO) { MusicRepository(context).loadAudio() }
        }
    }

    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
                     else Manifest.permission.READ_EXTERNAL_STORAGE
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) refresh()
    }

    LaunchedEffect(Unit) {
        permissionGranted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        if (permissionGranted) refresh() else permissionLauncher.launch(permission)
    }

    val visibleTracks = remember(tracks, tab, query, sortBy, ascending) {
        var result = tracks.filter {
            it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
        result = when (tab) {
            "Álbuns" -> result.distinctBy { it.album + it.artist }
            "Artistas" -> result.distinctBy { it.artist }
            "Pastas" -> result.distinctBy { it.folder }
            else -> result
        }
        val sorted = when (sortBy) {
            "Artista" -> result.sortedBy { it.artist.lowercase() }
            "Duração" -> result.sortedBy { it.durationMs }
            "Adicionadas recentemente" -> result.sortedByDescending { it.id }
            else -> result.sortedBy { it.title.lowercase() }
        }
        if (ascending) sorted else sorted.reversed()
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            if (selected != null) {
                MiniPlayer(
                    track = selected!!,
                    playing = isPlaying(),
                    onClick = { showPlayer = true },
                    onToggle = onToggle
                )
            }
        }
    ) { padding ->
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF21091F), Color(0xFF100812), Color(0xFF170B22))))
                .padding(padding)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(VyroPink, VyroPurple))),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Default.GraphicEq, null, tint = Color.White) }
                    Spacer(Modifier.width(10.dp))
                    Text("VYRO", fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { searching = !searching; query = "" }) {
                        Icon(Icons.Default.Search, "Pesquisar")
                    }
                    IconButton(onClick = { showSort = true }) {
                        Icon(Icons.Default.Sort, "Ordenar")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, "Configurações")
                    }
                }

                if (searching) {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        placeholder = { Text("Buscar músicas, artistas ou álbuns") },
                        singleLine = true,
                        trailingIcon = { IconButton(onClick = { query = ""; searching = false }) { Icon(Icons.Default.Close, null) } }
                    )
                    Spacer(Modifier.height(8.dp))
                }

                val tabs = listOf("Músicas", "Álbuns", "Artistas", "Pastas", "Favoritos")
                ScrollableTabRow(
                    selectedTabIndex = tabs.indexOf(tab).coerceAtLeast(0),
                    edgePadding = 12.dp,
                    containerColor = Color.Transparent,
                    contentColor = Color.White,
                    divider = {}
                ) {
                    tabs.forEach { label ->
                        Tab(
                            selected = tab == label,
                            onClick = { tab = label },
                            text = {
                                Text(
                                    label,
                                    color = if (tab == label) Color.White else Color(0xFFB9AABF),
                                    fontWeight = if (tab == label) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        when (tab) {
                            "Álbuns" -> "${visibleTracks.size} álbuns"
                            "Artistas" -> "${visibleTracks.size} artistas"
                            "Pastas" -> "${visibleTracks.size} pastas"
                            else -> "Tocar tudo (${visibleTracks.size})"
                        },
                        color = VyroPink, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (tab == "Músicas" && visibleTracks.isNotEmpty()) {
                        IconButton(onClick = {
                            val first = visibleTracks.first()
                            selected = first
                            onPlay(first, visibleTracks)
                        }) { Icon(Icons.Default.Shuffle, "Reproduzir aleatoriamente", tint = Color.White) }
                    }
                }

                if (!permissionGranted) {
                    EmptyState(
                        title = "Sua biblioteca começa aqui",
                        message = "Permita o acesso aos arquivos de áudio para o VYRO encontrar suas músicas.",
                        action = { permissionLauncher.launch(permission) }
                    )
                } else if (tracks.isEmpty()) {
                    EmptyState(
                        title = "Nenhuma música encontrada",
                        message = "Coloque músicas no dispositivo e atualize a biblioteca.",
                        action = { refresh() }
                    )
                } else if (visibleTracks.isEmpty()) {
                    EmptyState("Nada por aqui", "Tente outra busca ou categoria.", action = { query = "" })
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(visibleTracks, key = { "${tab}-${it.id}" }) { track ->
                            if (tab == "Álbuns" || tab == "Artistas" || tab == "Pastas") {
                                CollectionRow(track, tab) {
                                    selected = track
                                    onPlay(track, tracks)
                                }
                            } else {
                                TrackRow(track, selected?.id == track.id) {
                                    selected = track
                                    onPlay(track, visibleTracks)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSort) {
        ModalBottomSheet(onDismissRequest = { showSort = false }, containerColor = Color(0xFF211B25)) {
            Text("Ordenar por", Modifier.padding(horizontal = 22.dp, vertical = 12.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            listOf("Título", "Artista", "Adicionadas recentemente", "Duração").forEach { option ->
                Row(
                    Modifier.fillMaxWidth().clickable { sortBy = option; showSort = false }.padding(horizontal = 22.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(option, Modifier.weight(1f))
                    if (sortBy == option) Icon(Icons.Default.Check, null, tint = VyroPink)
                }
            }
            Row(Modifier.fillMaxWidth().clickable { ascending = !ascending }.padding(22.dp)) {
                Text("Ordem: ${if (ascending) "crescente" else "decrescente"}")
                Spacer(Modifier.weight(1f))
                Text("Toque para inverter", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }, containerColor = Color(0xFF211B25)) {
            Text("Configurações", Modifier.padding(horizontal = 22.dp, vertical = 12.dp), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            SettingRow("Aparência", "Cores e personalização")
            SettingRow("Papel de parede", "Em desenvolvimento")
            SettingRow("Letras", "Sincronização e editor")
            SettingRow("Lumn", "Iluminação reativa")
            SettingRow("Cofre privado", "Armazenamento criptografado")
            SettingRow("Sobre o VYRO", "Versão 0.1.0")
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showPlayer && selected != null) {
        ModalBottomSheet(
            onDismissRequest = { showPlayer = false },
            containerColor = Color(0xFF160D1A),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                CoverArt(selected!!.albumId, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)))
                Spacer(Modifier.height(24.dp))
                Text(selected!!.title, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(selected!!.artist, color = Color.LightGray)
                Spacer(Modifier.height(28.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    IconButton(onClick = onPrevious) { Icon(Icons.Default.SkipPrevious, null, modifier = Modifier.size(34.dp)) }
                    FilledIconButton(onClick = onToggle, modifier = Modifier.size(68.dp)) {
                        Icon(if (isPlaying()) Icons.Default.Pause else Icons.Default.PlayArrow, null, modifier = Modifier.size(36.dp))
                    }
                    IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, null, modifier = Modifier.size(34.dp)) }
                }
                Spacer(Modifier.height(26.dp))
            }
        }
    }
}

@Composable
private fun TrackRow(track: MusicTrack, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(track.albumId, Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontWeight = FontWeight.SemiBold, color = if (active) VyroPink else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} · ${track.album}", color = Color(0xFFB9AABD), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(track.durationLabel, color = Color(0xFF9E91A3), fontSize = 11.sp)
        IconButton(onClick = onClick) { Icon(Icons.Default.MoreVert, null, tint = Color(0xFFB9AABD)) }
    }
}

@Composable
private fun CollectionRow(track: MusicTrack, tab: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(track.albumId, Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                when (tab) {
                    "Álbuns" -> track.album
                    "Artistas" -> track.artist
                    else -> track.folder
                },
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                when (tab) {
                    "Álbuns" -> track.artist
                    "Artistas" -> "Artista"
                    else -> "Pasta"
                },
                color = Color(0xFFB9AABD), fontSize = 12.sp
            )
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF9E91A3))
    }
}

@Composable
private fun CoverArt(albumId: Long, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uri = remember(albumId) { android.net.Uri.parse("content://media/external/audio/albumart/$albumId") }
    var exists by remember(albumId) { mutableStateOf(false) }
    LaunchedEffect(albumId) {
        exists = runCatching { context.contentResolver.openFileDescriptor(uri, "r")?.close(); true }.getOrDefault(false)
    }
    Box(modifier.background(
        Brush.linearGradient(
            if (albumId % 2L == 0L) listOf(Color(0xFF55216D), Color(0xFFB52A91))
            else listOf(Color(0xFF174D43), Color(0xFF3D9B67))
        )
    ), contentAlignment = Alignment.Center) {
        if (exists) {
            // Artwork URI is supplied by Android MediaStore; fallback gradient remains if no embedded cover exists.
            Text("♫", color = Color.White.copy(alpha = .75f), fontSize = 24.sp)
        } else {
            Icon(Icons.Default.MusicNote, null, tint = Color.White.copy(alpha = .8f), modifier = Modifier.size(25.dp))
        }
    }
}

@Composable
private fun MiniPlayer(track: MusicTrack, playing: Boolean, onClick: () -> Unit, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF2A202C))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(track.albumId, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
            Text(track.artist, color = Color(0xFFB9AABD), maxLines = 1, fontSize = 12.sp)
        }
        IconButton(onClick = onToggle) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White)
        }
    }
}

@Composable
private fun EmptyState(title: String, message: String, action: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().fillMaxHeight().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.LibraryMusic, null, tint = VyroPink, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(message, color = Color(0xFFB9AABD), fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = action) { Text("Tentar novamente") }
    }
}

@Composable
private fun SettingRow(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color(0xFFB9AABD), fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF9E91A3))
    }
}
