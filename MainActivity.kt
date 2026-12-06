package com.example.geurimjaryoham

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.geurimjaryoham.data.AppDatabase
import com.example.geurimjaryoham.data.Reference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { ReferenceHome(onImportIntent = { handleIncoming(intent) }) } }
        handleIncoming(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncoming(intent)
    }

    private fun handleIncoming(intent: Intent?) {
        if (intent == null) return
        val uri = if (android.os.Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri)
        }
        if (intent.action == Intent.ACTION_SEND && uri != null) {
            contentResolver.takePersistableUriPermissionSafe(uri)
            setContent { MaterialTheme { ReferenceHome(incomingUri = uri) } }
        }
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (intent.action == Intent.ACTION_SEND && text != null && (text.startsWith("http://") || text.startsWith("https://"))) {
            setContent { MaterialTheme { ReferenceHome(incomingUrl = text.trim()) } }
        }
    }

    private fun android.content.ContentResolver.takePersistableUriPermissionSafe(uri: Uri) {
        // Shared temporary URIs are copied immediately by the screen; persistent permission is not assumed.
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReferenceHome(incomingUri: Uri? = null, incomingUrl: String? = null, onImportIntent: () -> Unit = {}) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).referenceDao() }
    val scope = rememberCoroutineScope()
    val items by dao.observeAll().collectAsState(initial = emptyList())
    var category by remember { mutableStateOf("전체") }
    var urlDialog by remember { mutableStateOf(false) }
    var urlText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Reference?>(null) }
    var categoryDialogFor by remember { mutableStateOf<Reference?>(null) }
    var categoryText by remember { mutableStateOf("") }

    suspend fun saveUri(uri: Uri, source: String? = null) {
        try {
            val file = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "references").apply { mkdirs() }
                val name = "ref_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.img"
                val out = File(dir, name)
                context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use(input::copyTo) }
                    ?: error("이미지를 읽을 수 없어요.")
                out
            }
            dao.insert(Reference(fileName = file.name, sourceUrl = source))
            message = "자료를 저장했어."
        } catch (e: Exception) { message = "가져오지 못했어: ${e.message ?: "파일을 확인해 줘"}" }
    }

    suspend fun saveUrl(raw: String) {
        try {
            val parsed = raw.trim()
            require(parsed.startsWith("https://") || parsed.startsWith("http://")) { "http 또는 https 주소를 입력해 줘." }
            val file = withContext(Dispatchers.IO) {
                val conn = (URL(parsed).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000; readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                conn.connect()
                val type = conn.contentType ?: ""
                require(type.startsWith("image/")) { "이 주소는 이미지 파일이 아니야. 이미지 직접 주소를 넣어 줘." }
                require(conn.contentLengthLong <= 20L * 1024 * 1024 || conn.contentLengthLong < 0) { "이미지가 20MB보다 커." }
                val dir = File(context.filesDir, "references").apply { mkdirs() }
                val out = File(dir, "ref_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.img")
                conn.inputStream.use { input -> out.outputStream().use { output ->
                    val buffer = ByteArray(8192); var total = 0L
                    while (true) {
                        val n = input.read(buffer); if (n < 0) break
                        total += n; require(total <= 20L * 1024 * 1024) { "이미지가 20MB보다 커." }
                        output.write(buffer, 0, n)
                    }
                } }
                conn.disconnect()
                out
            }
            dao.insert(Reference(fileName = file.name, sourceUrl = parsed))
            message = "이미지를 저장했어."
        } catch (e: Exception) { message = "URL 저장 실패: ${e.message ?: "주소를 확인해 줘"}" }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) scope.launch { uris.forEach { saveUri(it) } }
    }

    LaunchedEffect(incomingUri) { incomingUri?.let { saveUri(it) } }
    LaunchedEffect(incomingUrl) { incomingUrl?.let { saveUrl(it) } }

    val visible = items.filter { category == "전체" || it.category == category }
    val categories = listOf("전체", "미분류", "인체", "손", "얼굴", "의상", "배경", "색감", "조명", "구도")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Column {
                    Text("그림자료함", fontWeight = FontWeight.Bold)
                    Text("나만의 레퍼런스 보관소", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } },
                actions = {
                    IconButton(onClick = { urlDialog = true }) { Icon(Icons.Rounded.Link, "URL로 가져오기") }
                    IconButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip: ClipData? = clipboard.primaryClip
                        val uri = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                        scope.launch {
                            when {
                                uri != null -> saveUri(uri)
                                !text.isNullOrBlank() && (text.startsWith("http://") || text.startsWith("https://")) -> saveUrl(text)
                                else -> message = "클립보드에 이미지나 이미지 URL이 없어."
                            }
                        }
                    }) { Icon(Icons.Rounded.ContentPaste, "붙여넣기") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { picker.launch("image/*") }) {
                Icon(Icons.Rounded.Add, "이미지 추가")
            }
        },
        snackbarHost = { SnackbarHost(hostState = remember { SnackbarHostState() }) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { name ->
                    FilterChip(selected = category == name, onClick = { category = name }, label = { Text(name) })
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (category == "전체") "모든 자료" else category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${visible.size}개", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (visible.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("아직 저장한 그림 자료가 없어.")
                        Text("브라우저 공유, 붙여넣기 또는 + 버튼으로 추가해 봐.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(145.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visible, key = { it.id }) { item ->
                        val imageFile = File(File(context.filesDir, "references"), item.fileName)
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column {
                                AsyncImage(
                                    model = imageFile,
                                    contentDescription = "저장한 그림 자료",
                                    modifier = Modifier.fillMaxWidth().height(170.dp).clickable { selected = item }.background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentScale = ContentScale.Crop
                                )
                                Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.category, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { categoryDialogFor = item; categoryText = item.category }) { Text("분류") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (urlDialog) {
        AlertDialog(
            onDismissRequest = { urlDialog = false },
            title = { Text("이미지 URL 가져오기") },
            text = { OutlinedTextField(value = urlText, onValueChange = { urlText = it }, label = { Text("이미지 주소") }, placeholder = { Text("https://...jpg") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { val value = urlText; urlDialog = false; urlText = ""; scope.launch { saveUrl(value) } }) { Text("저장") }
            },
            dismissButton = { TextButton(onClick = { urlDialog = false }) { Text("취소") } }
        )
    }

    categoryDialogFor?.let { item ->
        AlertDialog(
            onDismissRequest = { categoryDialogFor = null },
            title = { Text("자료 분류") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = categoryText, onValueChange = { categoryText = it }, label = { Text("폴더/분류 이름") }, singleLine = true)
                    Text("예: 인체, 손, 얼굴, 의상, 배경, 색감, 조명", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.update(item.copy(category = categoryText.trim().ifBlank { "미분류" })) }
                    categoryDialogFor = null
                }) { Text("적용") }
            },
            dismissButton = { TextButton(onClick = { categoryDialogFor = null }) { Text("취소") } }
        )
    }

    selected?.let { item ->
        val file = File(File(context.filesDir, "references"), item.fileName)
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(item.category) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(model = file, contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), contentScale = ContentScale.Fit)
                    item.sourceUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("닫기") } },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch {
                        dao.delete(item); file.delete()
                    }
                    selected = null
                }) { Text("삭제") }
            }
        )
    }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            message = null
        }
    }
}
