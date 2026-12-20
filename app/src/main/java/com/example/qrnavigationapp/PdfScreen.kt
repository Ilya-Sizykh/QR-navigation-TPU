package com.example.qrnavigationapp

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qrnavigationapp.data.Lab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Просмотрщик методички: вертикальная прокрутка страниц PDF,
 * счётчик страниц и нижняя панель с названием и кнопкой ИИ-ассистента.
 */
@Composable
fun PdfContent(
    lab: Lab?,
    container: AppContainer,
    contentPadding: PaddingValues,
    onOpenChat: () -> Unit
) {
    val catalog = container.catalog
    val scope = rememberCoroutineScope()

    var holder by remember(lab?.id) { mutableStateOf<PdfHolder?>(null) }
    var errorText by remember(lab?.id) { mutableStateOf("") }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(lab?.id, reloadKey) {
        holder?.close()
        holder = null
        errorText = ""
        if (lab == null) {
            errorText = "Методичка не найдена в библиотеке"
            return@LaunchedEffect
        }
        val file = catalog.pdfFile(lab.id)
        if (!file.exists() && lab.url != null) {
            // файла ещё нет (или его удалили) — качаем с университетского хранилища
            val ok = withContext(Dispatchers.IO) {
                runCatching { catalog.ensureDownloaded(lab) }.isSuccess
            }
            if (!ok && !file.exists()) {
                errorText = "Не удалось скачать методичку.\nПроверьте интернет-соединение и повторите."
                return@LaunchedEffect
            }
        }
        if (!file.exists()) {
            errorText = "Файл методички отсутствует"
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            runCatching { PdfHolder(file) }
        }.onSuccess { holder = it }
            .onFailure { errorText = "Не удалось открыть PDF: ${it.message}" }
    }

    DisposableEffect(lab?.id) {
        onDispose {
            holder?.close()
            holder = null
        }
    }

    LaunchedEffect(lab?.id) {
        lab?.let { catalog.markViewed(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.roundToPx() }

            when {
                errorText.isNotEmpty() && holder == null -> {
                    // методичка не найдена / не скачалась
                    NotFoundPanel(
                        message = if (lab == null) "Методичка не найдена в библиотеке" else errorText,
                        onRetry = {
                            scope.launch {
                                lab?.let { l -> withContext(Dispatchers.IO) { runCatching { catalog.ensureDownloaded(lab = l) } } }
                                reloadKey++
                            }
                        }
                    )
                }

                holder == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppDarkGreen)
                    }
                }

                else -> {
                    val h = holder!!
                    val listState = rememberLazyListState()
                    val currentPage by remember {
                        androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex + 1 }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            top = 12.dp, bottom = 140.dp
                        )
                    ) {
                        items((0 until h.pageCount).toList(), key = { it }) { index ->
                            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                                PdfPageItem(holder = h, index = index, widthPx = (widthPx - 24).coerceAtLeast(1))
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .background(Color(0xB3000000), RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$currentPage / ${h.pageCount}",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        if (lab != null && holder != null) {
            Surface(color = AppDarkGreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = lab.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onOpenChat() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "ИИ-ассистент",
                            tint = AppDarkGreen,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotFoundPanel(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message,
            fontSize = 16.sp,
            color = Color(0xFF4A6B40),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.size(16.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppDarkGreen,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Повторить загрузку")
        }
    }
}

@Composable
private fun PdfPageItem(holder: PdfHolder, index: Int, widthPx: Int) {
    val (pageW, pageH) = remember(holder, index) { holder.pageSize(index) }
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = index, key2 = widthPx) {
        value = withContext(Dispatchers.IO) { holder.render(index, widthPx) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(pageW.toFloat() / pageH.toFloat())
            .background(Color.White, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillWidth
            )
        } else {
            CircularProgressIndicator(
                color = AppDarkGreen,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}

/**
 * Обёртка над PdfRenderer: открывает PDF, рендерит страницы в кэш (LRU),
 * отдаёт размеры страниц. Потокобезопасна (все операции под локом).
 */
private class PdfHolder(file: File) {

    private val lock = Any()
    private val pfd: ParcelFileDescriptor =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    private val sizeCache = HashMap<Int, Pair<Int, Int>>()
    // maxSize в килобайтах (sizeOf ниже возвращает byteCount/1024) — ~48 МБ под страницы
    private val bitmapCache = object : android.util.LruCache<Int, Bitmap>(48 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount / 1024
    }

    val pageCount: Int get() = synchronized(lock) { renderer.pageCount }

    fun pageSize(index: Int): Pair<Int, Int> = synchronized(lock) {
        sizeCache.getOrPut(index) {
            val page = renderer.openPage(index)
            try {
                page.width to page.height
            } finally {
                page.close()
            }
        }
    }

    fun render(index: Int, targetWidth: Int): Bitmap = synchronized(lock) {
        bitmapCache.get(index)?.let { return it }
        val page = renderer.openPage(index)
        try {
            val scale = targetWidth.toFloat() / page.width
            val height = (page.height * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
            val matrix = android.graphics.Matrix()
            matrix.setScale(scale, scale)
            page.render(bmp, null, matrix, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmapCache.put(index, bmp)
            bmp
        } finally {
            page.close()
        }
    }

    fun close() {
        synchronized(lock) {
            runCatching { renderer.close() }
        }
    }
}
