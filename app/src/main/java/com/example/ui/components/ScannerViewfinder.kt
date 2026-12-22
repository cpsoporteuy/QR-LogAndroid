package com.example.ui.components

import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.model.CameraPreference
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@OptIn(ExperimentalGetImage::class)
@Composable
fun ScannerViewfinder(
    cameraPreference: CameraPreference,
    isPaused: Boolean,
    controlRotationDegrees: Float,
    onQrDetected: (String) -> Unit,
    onSwitchCamera: () -> Unit,
    onCameraError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnQrDetected by rememberUpdatedState(onQrDetected)
    val currentIsPaused by rememberUpdatedState(isPaused)
    val currentOnCameraError by rememberUpdatedState(onCameraError)

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { barcodeScanner.close() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    LaunchedEffect(cameraPreference, lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null && !currentIsPaused) {
                        val inputImage = InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )
                        barcodeScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                if (raw != null && !currentIsPaused) {
                                    currentOnQrDetected(raw)
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                val selector = if (cameraPreference == CameraPreference.FRONT) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis
                )
                cameraInstance = boundCamera
                hasFlash = boundCamera.cameraInfo.hasFlashUnit()
                torchEnabled = false
            } catch (_: Exception) {
                currentOnCameraError()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    val primaryBlue = MaterialTheme.colorScheme.primary
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val sweepProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweep_progress"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF0F172A))
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Vista previa de la cámara para escanear QR" }
        )

        // Subtle dark vignette + rounded white viewfinder brackets + animated blue scan beam
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameSize = minOf(size.width, size.height) * 0.62f
            val left = (size.width - frameSize) / 2f
            val top = (size.height - frameSize) / 2f
            val bracketLen = frameSize * 0.22f
            val cornerRadius = 22.dp.toPx()
            val strokePx = 4.dp.toPx()

            // Soft darkened edge framing outside scan zone
            drawRect(color = Color.Black.copy(alpha = 0.24f))

            // Draw subtle inner rounded outline
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(left, top),
                size = Size(frameSize, frameSize),
                cornerRadius = CornerRadius(cornerRadius, cornerRadius),
                style = Stroke(width = 1.dp.toPx())
            )

            val bracketStroke = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val bracketColor = Color.White.copy(alpha = if (isPaused) 0.55f else 0.96f)

            // Top-left bracket
            val tl = Path().apply {
                moveTo(left, top + bracketLen)
                lineTo(left, top + cornerRadius)
                quadraticTo(left, top, left + cornerRadius, top)
                lineTo(left + bracketLen, top)
            }
            drawPath(tl, bracketColor, style = bracketStroke)

            // Top-right bracket
            val tr = Path().apply {
                moveTo(left + frameSize - bracketLen, top)
                lineTo(left + frameSize - cornerRadius, top)
                quadraticTo(left + frameSize, top, left + frameSize, top + cornerRadius)
                lineTo(left + frameSize, top + bracketLen)
            }
            drawPath(tr, bracketColor, style = bracketStroke)

            // Bottom-left bracket
            val bl = Path().apply {
                moveTo(left, top + frameSize - bracketLen)
                lineTo(left, top + frameSize - cornerRadius)
                quadraticTo(left, top + frameSize, left + cornerRadius, top + frameSize)
                lineTo(left + bracketLen, top + frameSize)
            }
            drawPath(bl, bracketColor, style = bracketStroke)

            // Bottom-right bracket
            val br = Path().apply {
                moveTo(left + frameSize - bracketLen, top + frameSize)
                lineTo(left + frameSize - cornerRadius, top + frameSize)
                quadraticTo(
                    left + frameSize,
                    top + frameSize,
                    left + frameSize,
                    top + frameSize - cornerRadius
                )
                lineTo(left + frameSize, top + frameSize - bracketLen)
            }
            drawPath(br, bracketColor, style = bracketStroke)

            // Animated horizontal scanning beam with soft vertical glow
            if (!isPaused) {
                val beamInset = 18.dp.toPx()
                val beamY = top + beamInset + (frameSize - beamInset * 2f) * sweepProgress
                val beamLeft = left - 18.dp.toPx()
                val beamWidth = frameSize + 36.dp.toPx()
                val glowHeight = 38.dp.toPx()

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryBlue.copy(alpha = 0.28f),
                            primaryBlue.copy(alpha = 0.0f)
                        ),
                        startY = beamY - glowHeight,
                        endY = beamY + glowHeight * 0.4f
                    ),
                    topLeft = Offset(beamLeft, beamY - glowHeight),
                    size = Size(beamWidth, glowHeight * 1.4f)
                )

                drawLine(
                    color = Color(0xFF60A5FA),
                    start = Offset(beamLeft, beamY),
                    end = Offset(beamLeft + beamWidth, beamY),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Top-right quick camera controls (Torch & Switch Camera) with 48dp touch targets
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasFlash && cameraPreference == CameraPreference.BACK) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    IconButton(
                        onClick = {
                            val next = !torchEnabled
                            torchEnabled = next
                            cameraInstance?.cameraControl?.enableTorch(next)
                        },
                        modifier = Modifier.testTag("toggle_flash_button")
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.action_toggle_flash),
                            tint = if (torchEnabled) Color(0xFFFDE047) else Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = controlRotationDegrees }
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.45f)
            ) {
                IconButton(
                    onClick = onSwitchCamera,
                    modifier = Modifier.testTag("switch_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.action_switch_camera),
                        tint = Color.White,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = controlRotationDegrees }
                    )
                }
            }
        }

        // Paused overlay badge
        if (isPaused) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.scanner_paused_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}
