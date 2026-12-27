package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.data.model.PdfMaterial
import com.example.data.model.PdfReadingProgress
import com.example.ui.theme.Amber500
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.SkyCyan400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.math.absoluteValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    pdf: PdfMaterial,
    savedProgress: PdfReadingProgress?,
    onSaveProgress: (PdfMaterial, Int, Int) -> Unit,
    onIncrementRead: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val renderMutex = remember { Mutex() }

    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var cachedPdfFile by remember { mutableStateOf<File?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(pdf.pageCount.toInt().coerceAtLeast(1)) }
    val pageBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }

    var isFullscreen by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var gotoInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchBar by remember { mutableStateOf(false) }
    var matchingPages by remember { mutableStateOf<List<Int>>(emptyList()) }
    var searchStatus by remember { mutableStateOf<String?>(null) }

    val initialPage = remember(pdf.id, savedProgress?.lastPage) {
        ((savedProgress?.lastPage ?: 1L).toInt() - 1).coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pageCount.coerceAtLeast(1) },
    )

    // SAF save-as launcher for Admin-enabled PDF downloads
    val downloadLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { destUri ->
        if (destUri != null && cachedPdfFile != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(destUri)?.use { out ->
                        cachedPdfFile!!.inputStream().use { it.copyTo(out) }
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "PDF saved successfully.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Download failed: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Load PDF file into ParcelFileDescriptor + PdfRenderer
    LaunchedEffect(pdf.id, pdf.pdfUrl) {
        onIncrementRead(pdf.id)
        isLoading = true
        loadError = null
        withContext(Dispatchers.IO) {
            try {
                val file: File = when {
                    pdf.pdfUrl.startsWith("https://") || pdf.pdfUrl.startsWith("http://") -> {
                        val cacheFile = File(context.cacheDir, "pdf_${pdf.id}.pdf")
                        if (!cacheFile.exists() || cacheFile.length() == 0L) {
                            val client = OkHttpClient()
                            val req = Request.Builder().url(pdf.pdfUrl).build()
                            client.newCall(req).execute().use { resp ->
                                if (!resp.isSuccessful) error("Server returned HTTP ${resp.code}")
                                val body = resp.body ?: error("Empty PDF response")
                                FileOutputStream(cacheFile).use { out -> body.byteStream().copyTo(out) }
                            }
                        }
                        cacheFile
                    }
                    pdf.pdfUrl.startsWith("content://") -> {
                        val cacheFile = File(context.cacheDir, "pdf_local_${pdf.id}.pdf")
                        context.contentResolver.openInputStream(Uri.parse(pdf.pdfUrl))?.use { input ->
                            FileOutputStream(cacheFile).use { out -> input.copyTo(out) }
                        } ?: error("Cannot open selected local PDF.")
                        cacheFile
                    }
                    else -> {
                        error(
                            if (pdf.driveFileId.isNotBlank()) {
                                "This PDF is linked to Google Drive (${pdf.driveFileId}). Configure the Drive backend endpoint in Admin Settings to stream protected PDFs."
                            } else {
                                "No PDF file URL attached to this study material."
                            }
                        )
                    }
                }

                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val pdfRenderer = PdfRenderer(descriptor)
                cachedPdfFile = file
                pfd = descriptor
                renderer = pdfRenderer
                pageCount = pdfRenderer.pageCount.coerceAtLeast(1)
                isLoading = false
            } catch (e: Exception) {
                loadError = e.localizedMessage ?: "Unable to open PDF."
                isLoading = false
            }
        }
    }

    // Cleanup renderer
    DisposableEffect(Unit) {
        onDispose {
            try { renderer?.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
        }
    }

    // Clamp & jump to saved last page after pageCount resolves
    LaunchedEffect(pageCount, initialPage) {
        if (renderer != null && initialPage in 0 until pageCount && pagerState.currentPage != initialPage) {
            pagerState.scrollToPage(initialPage)
        }
    }

    // Save reading progress on page change
    LaunchedEffect(pagerState.currentPage, pageCount, renderer) {
        if (renderer != null && pageCount > 0) {
            onSaveProgress(pdf, pagerState.currentPage + 1, pageCount)
        }
    }

    // Render current and neighbor pages with optional search highlight
    LaunchedEffect(renderer, pagerState.currentPage, searchQuery) {
        val activeRenderer = renderer ?: return@LaunchedEffect
        val pagesToRender = ((pagerState.currentPage - 1)..(pagerState.currentPage + 1))
            .filter { it in 0 until activeRenderer.pageCount }
        pagesToRender.forEach { pageIndex ->
            withContext(Dispatchers.IO) {
                renderMutex.withLock {
                    try {
                        val page = activeRenderer.openPage(pageIndex)
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            (page.width * scale).coerceAtLeast(1),
                            (page.height * scale).coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        val canvas = AndroidCanvas(bmp)
                        canvas.drawColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        // Native text highlight on Android 15+ (API 35+)
                        val q = searchQuery.trim()
                        if (q.isNotEmpty() && Build.VERSION.SDK_INT >= 35) {
                            try {
                                val matches = page.searchText(q)
                                val paint = Paint().apply {
                                    color = AndroidColor.argb(115, 255, 214, 10)
                                    style = Paint.Style.FILL
                                }
                                matches.forEach { match ->
                                    match.bounds.forEach { rect ->
                                        canvas.drawRect(
                                            rect.left * scale,
                                            rect.top * scale,
                                            rect.right * scale,
                                            rect.bottom * scale,
                                            paint,
                                        )
                                    }
                                }
                            } catch (_: Exception) {}
                        }
                        page.close()
                        pageBitmaps[pageIndex] = bmp
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun executeSearch() {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            matchingPages = emptyList()
            searchStatus = null
            return
        }
        val activeRenderer = renderer
        scope.launch(Dispatchers.IO) {
            val hits = mutableListOf<Int>()
            if (activeRenderer != null && Build.VERSION.SDK_INT >= 35) {
                renderMutex.withLock {
                    for (i in 0 until activeRenderer.pageCount) {
                        try {
                            val page = activeRenderer.openPage(i)
                            if (page.searchText(q).isNotEmpty()) hits.add(i)
                            page.close()
                        } catch (_: Exception) {}
                    }
                }
            } else {
                // Fallback: search PDF metadata/searchableText index on API < 35
                if (pdf.searchableText.contains(q, ignoreCase = true) ||
                    pdf.title.contains(q, ignoreCase = true) ||
                    pdf.description.contains(q, ignoreCase = true)
                ) {
                    hits.add(pagerState.currentPage)
                }
            }
            withContext(Dispatchers.Main) {
                matchingPages = hits
                if (hits.isNotEmpty()) {
                    searchStatus = if (Build.VERSION.SDK_INT >= 35) {
                        "${hits.size} page(s) match \"$q\""
                    } else {
                        "Found in material notes for \"$q\""
                    }
                    pagerState.animateScrollToPage(hits.first())
                } else {
                    searchStatus = "No matches found for \"$q\""
                }
            }
        }
    }

    fun jumpToPage() {
        val num = gotoInput.toIntOrNull()
        if (num != null && num in 1..pageCount) {
            scope.launch { pagerState.animateScrollToPage(num - 1) }
            gotoInput = ""
        } else {
            Toast.makeText(context, "Enter a page between 1 and $pageCount", Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler {
        if (isFullscreen) isFullscreen = false else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy950)
            .then(if (isFullscreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding()),
    ) {
        if (!isFullscreen) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = pdf.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Page ${pagerState.currentPage + 1} / $pageCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyCyan400,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pdf_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSearchBar = !showSearchBar },
                        modifier = Modifier.testTag("pdf_search_toggle"),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search inside PDF")
                    }
                    if (pdf.downloadEnabled && cachedPdfFile != null) {
                        IconButton(
                            onClick = {
                                val safeName = pdf.title.replace(Regex("[^a-zA-Z0-9_\\- ]"), "_") + ".pdf"
                                downloadLauncher.launch(safeName)
                            },
                            modifier = Modifier.testTag("pdf_download_button"),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Download PDF")
                        }
                    }
                    IconButton(onClick = { isFullscreen = true }) {
                        Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen reader")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy900,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        }

        if (showSearchBar && !isFullscreen) {
            Surface(color = Navy900, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search keyword...", color = Color.White.copy(alpha = 0.6f)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { executeSearch() }),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = ""; matchingPages = emptyList(); searchStatus = null }) {
                                        Icon(Icons.Default.Close, "Clear search", tint = Color.White)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("pdf_search_input"),
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { executeSearch() }, modifier = Modifier.testTag("pdf_search_go")) {
                            Text("Search")
                        }
                    }
                    if (!searchStatus.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = searchStatus!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = Amber500,
                            )
                            if (matchingPages.size > 1) {
                                Row {
                                    matchingPages.take(5).forEach { hitPage ->
                                        Text(
                                            text = " p.${hitPage + 1} ",
                                            color = SkyCyan400,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Book-Like Page-Turning Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Navy950, Color(0xFF0E2144), Navy950))
                ),
            contentAlignment = Alignment.Center,
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SkyCyan400)
                        Spacer(Modifier.height(12.dp))
                        Text("Opening study book...", color = Color.White)
                    }
                }
                loadError != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(28.dp),
                    ) {
                        Icon(Icons.Default.MenuBook, null, tint = SkyCyan400, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = loadError!!,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                else -> {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    zoomScale = (zoomScale * zoom).coerceIn(1f, 3.0f)
                                }
                            },
                    ) { pageIndex ->
                        val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                        val bmp = pageBitmaps[pageIndex]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = if (isFullscreen) 4.dp else 14.dp, vertical = 10.dp)
                                .graphicsLayer {
                                    // Realistic book page-turn curl effect
                                    cameraDistance = 18f * density
                                    rotationY = lerp(
                                        start = 0f,
                                        stop = -42f,
                                        fraction = pageOffset.coerceIn(-1f, 1f),
                                    )
                                    val absOff = pageOffset.absoluteValue.coerceIn(0f, 1f)
                                    alpha = lerp(1f, 0.55f, absOff)
                                    scaleX = zoomScale * lerp(1f, 0.94f, absOff)
                                    scaleY = zoomScale * lerp(1f, 0.96f, absOff)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                shadowElevation = 14.dp,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                if (bmp != null) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "PDF Page ${pageIndex + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(4.dp),
                                        )
                                        // Subtle book-spine shading on left edge
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color.Black.copy(alpha = 0.08f), Color.Transparent)
                                                    )
                                                ),
                                        )
                                    }
                                } else {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = Navy900)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isFullscreen) {
                IconButton(
                    onClick = { isFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 36.dp, end = 12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50)),
                ) {
                    Icon(Icons.Default.FullscreenExit, "Exit fullscreen", tint = Color.White)
                }
            }
        }

        // Bottom Reader Controls: Prev/Next, Goto Page, Zoom
        if (!isFullscreen) {
            Surface(color = Navy900, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            enabled = pagerState.currentPage > 0,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                            },
                            modifier = Modifier.testTag("pdf_prev_page"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.NavigateBefore,
                                "Previous page",
                                tint = if (pagerState.currentPage > 0) Color.White else Color.White.copy(alpha = 0.3f),
                            )
                        }

                        Text(
                            text = "Page ${pagerState.currentPage + 1} / $pageCount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )

                        IconButton(
                            enabled = pagerState.currentPage < pageCount - 1,
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pageCount - 1)) }
                            },
                            modifier = Modifier.testTag("pdf_next_page"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.NavigateNext,
                                "Next page",
                                tint = if (pagerState.currentPage < pageCount - 1) Color.White else Color.White.copy(alpha = 0.3f),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = gotoInput,
                            onValueChange = { ch -> gotoInput = ch.filter { it.isDigit() } },
                            placeholder = { Text("Goto page", color = Color.White.copy(alpha = 0.55f)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(onGo = { jumpToPage() }),
                            modifier = Modifier.weight(1f).testTag("pdf_goto_input"),
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { jumpToPage() },
                            modifier = Modifier.testTag("pdf_goto_button"),
                        ) {
                            Text("Go")
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                            Icon(Icons.Default.ZoomOut, "Zoom out", tint = Color.White)
                        }
                        IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                            Icon(Icons.Default.ZoomIn, "Zoom in", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
