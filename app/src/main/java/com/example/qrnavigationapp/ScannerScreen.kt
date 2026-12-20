package com.example.qrnavigationapp

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.CompletableDeferred

/**
 * Экран сканера: камера с зелёной рамкой, распознавание QR-кода
 * со ссылкой qrtpu://lab/{id} (и intent://-ссылкой).
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun ScannerContent(onQrDetected: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = context as androidx.lifecycle.LifecycleOwner

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (!hasPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1B1B1B))
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Для сканирования QR-кода нужен доступ к камере",
                color = Color.White,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp
            )
            Spacer(modifier = Modifier.size(20.dp))
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppDarkGreen,
                    contentColor = Color.White
                )
            ) {
                Text("Разрешить")
            }
        }
        return
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }

    var torchOn by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var scanned by remember { mutableStateOf(false) }
    val onDetected by rememberUpdatedState(onQrDetected)

    LaunchedEffect(hasPermission) {
        val future = ProcessCameraProvider.getInstance(context)
        val ready = CompletableDeferred<ProcessCameraProvider>()
        future.addListener(
            {
                runCatching { ready.complete(future.get()) }
                    .onFailure { ready.completeExceptionally(it) }
            },
            ContextCompat.getMainExecutor(context)
        )
        val cameraProvider = try {
            ready.await()
        } catch (e: Exception) {
            return@LaunchedEffect
        }

        try {
            cameraProvider.unbindAll()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            val executor = ContextCompat.getMainExecutor(context)
            analysis.setAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                if (!scanned && mediaImage != null) {
                    val input = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )
                    scanner.process(input)
                        .addOnSuccessListener { barcodes ->
                            val raw = barcodes.firstOrNull()?.rawValue
                            if (!raw.isNullOrEmpty() && !scanned) {
                                scanned = true
                                onDetected(raw)
                            }
                        }
                        .addOnCompleteListener { imageProxy.close() }
                } else {
                    imageProxy.close()
                }
            }

            boundCamera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        } catch (e: Exception) {
            // камера недоступна (нет камеры / занята другим приложением)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            runCatching { scanner.close() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Зелёная рамка-цель
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .size(260.dp)
        ) {
            val stroke = 7.dp.toPx()
            val len = 48.dp.toPx()
            val c = Color(0xFFA8E98F)
            val w = size.width
            val h = size.height

            // верх-лево
            drawLine(c, Offset(0f, len), Offset(0f, 0f), stroke, cap = StrokeCap.Round)
            drawLine(c, Offset(0f, 0f), Offset(len, 0f), stroke, cap = StrokeCap.Round)
            // верх-право
            drawLine(c, Offset(w - len, 0f), Offset(w, 0f), stroke, cap = StrokeCap.Round)
            drawLine(c, Offset(w, 0f), Offset(w, len), stroke, cap = StrokeCap.Round)
            // низ-лево
            drawLine(c, Offset(0f, h - len), Offset(0f, h), stroke, cap = StrokeCap.Round)
            drawLine(c, Offset(0f, h), Offset(len, h), stroke, cap = StrokeCap.Round)
            // низ-право
            drawLine(c, Offset(w - len, h), Offset(w, h), stroke, cap = StrokeCap.Round)
            drawLine(c, Offset(w, h - len), Offset(w, h), stroke, cap = StrokeCap.Round)
        }

        Text(
            text = "Наведите камеру на QR-код методички",
            color = Color.White,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 190.dp)
        )

        // Кнопка включения фонарика (по макету — белый круг внизу)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable {
                    val cam = boundCamera ?: return@clickable
                    torchOn = !torchOn
                    cam.cameraControl.enableTorch(torchOn)
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = "Фонарик",
                tint = if (torchOn) Color(0xFFFFB300) else Color(0xFF9E9E9E),
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
