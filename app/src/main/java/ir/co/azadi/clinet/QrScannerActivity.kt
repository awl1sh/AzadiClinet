package ir.co.azadi.clinet

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import ir.co.azadi.clinet.ui.components.GlassCanvasBackground
import ir.co.azadi.clinet.ui.components.GlassCard
import ir.co.azadi.clinet.ui.theme.AzadiColors
import ir.co.azadi.clinet.ui.theme.AzadiTheme
import ir.co.azadi.clinet.ui.theme.AzadiThemePreset

class QrScannerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_SCANNED_PAYLOAD = "extra_scanned_payload"

        fun extractSupportedPayload(rawText: String): String? {
            val trimmed = rawText.trim()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase()
            val supported = lower.startsWith("https://") ||
                lower.startsWith("vless://") ||
                lower.startsWith("vmess://") ||
                lower.startsWith("trojan://") ||
                lower.startsWith("ss://") ||
                lower.startsWith("socks://") ||
                lower.startsWith("socks5://") ||
                lower.startsWith("masque://") ||
                lower.startsWith("aether://") ||
                lower.startsWith("chain://") ||
                lower == "tor" ||
                lower == "aether" ||
                lower == "psiphon"
            return if (supported) trimmed else null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val themeId = getSharedPreferences("azadi_settings", MODE_PRIVATE).getString("theme_id", null)
        setContent {
            AzadiTheme(preset = AzadiThemePreset.fromId(themeId)) {
                QrScannerScreen(
                    onBack = { finish() },
                    onImportPayload = { payload ->
                        setResult(RESULT_OK, Intent().putExtra(EXTRA_SCANNED_PAYLOAD, payload))
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun QrScannerScreen(
    onBack: () -> Unit,
    onImportPayload: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var scannedInput by remember { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val validPayload = remember(scannedInput) { QrScannerActivity.extractSupportedPayload(scannedInput) }

    GlassCanvasBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = AzadiColors.TextPrimary
                    )
                }
                Text(
                    text = "اسکنر QR و ایمپورت اشتراک / سرور",
                    style = MaterialTheme.typography.titleMedium,
                    color = AzadiColors.TextPrimary
                )
                IconButton(
                    onClick = {
                        torchEnabled = !torchEnabled
                        setCameraTorch(context, torchEnabled)
                    },
                    enabled = hasCameraPermission
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = "چراغ قوه",
                        tint = if (torchEnabled) AzadiColors.WarningAmber else AzadiColors.TextSecondary
                    )
                }
            }

            // Live Camera2 Viewfinder Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, AzadiColors.PrimaryBlue.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (hasCameraPermission) {
                        Camera2PreviewBox(
                            onError = { err -> cameraError = err },
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .size(170.dp)
                                .border(
                                    width = 2.dp,
                                    color = AzadiColors.ConnectedMint,
                                    shape = RoundedCornerShape(20.dp)
                                )
                        )
                        cameraError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "دسترسی دوربین",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "برای پیش‌نمایش دوربین و اسکن کد QR مجوز دوربین را صادر کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("اعطای مجوز دوربین")
                            }
                        }
                    }
                }
            }

            // Clipboard / Direct URI Import Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = AzadiColors.PrimaryBlue)
                    Text(
                        text = "دریافت از کلیپ‌بورد یا لینک مستقیم",
                        style = MaterialTheme.typography.titleMedium,
                        color = AzadiColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "لینک اشتراک HTTPS یا کانفیگ VLESS / VMess / Trojan / Shadowsocks / Tor اسکن‌شده را اینجا وارد یا جای‌گذاری کنید:",
                    style = MaterialTheme.typography.bodySmall,
                    color = AzadiColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = scannedInput,
                    onValueChange = { scannedInput = it },
                    label = { Text("لینک اشتراک یا کانفیگ") },
                    placeholder = { Text("https://... یا vless://... یا tor") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qr_payload_input")
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim().orEmpty()
                            if (clip.isNotEmpty()) scannedInput = clip
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("چسباندن از کلیپ‌بورد")
                    }
                    Button(
                        onClick = { validPayload?.let(onImportPayload) },
                        enabled = validPayload != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qr_import_confirm_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن به برنامه")
                    }
                }
            }
        }
    }
}

@Composable
private fun Camera2PreviewBox(
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cameraDevice by remember { mutableStateOf<CameraDevice?>(null) }
    var captureSession by remember { mutableStateOf<CameraCaptureSession?>(null) }

    val bgThread = remember { HandlerThread("AzadiQrCam").apply { start() } }
    val bgHandler = remember { Handler(bgThread.looper) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { captureSession?.close() }
            runCatching { cameraDevice?.close() }
            runCatching { bgThread.quitSafely() }
        }
    }

    AndroidView(
        modifier = modifier.clip(RoundedCornerShape(22.dp)),
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                        openBackCameraPreview(
                            context = context,
                            surfaceTexture = surfaceTexture,
                            handler = bgHandler,
                            onOpened = { cam, sess ->
                                cameraDevice = cam
                                captureSession = sess
                            },
                            onError = onError
                        )
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean = true
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                }
            }
        }
    )
}

private fun openBackCameraPreview(
    context: Context,
    surfaceTexture: SurfaceTexture,
    handler: Handler,
    onOpened: (CameraDevice, CameraCaptureSession) -> Unit,
    onError: (String) -> Unit
) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
        onError("دسترسی دوربین صادر نشده است")
        return
    }
    val manager = context.getSystemService(CameraManager::class.java) ?: run {
        onError("سرویس دوربین در دسترس نیست")
        return
    }
    val camId = manager.cameraIdList.firstOrNull { id ->
        manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
            CameraCharacteristics.LENS_FACING_BACK
    } ?: manager.cameraIdList.firstOrNull()
    if (camId == null) {
        onError("دوربینی روی دستگاه یافت نشد")
        return
    }
    try {
        manager.openCamera(camId, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                val previewSurface = Surface(surfaceTexture)
                val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                    addTarget(previewSurface)
                }
                @Suppress("DEPRECATION")
                camera.createCaptureSession(listOf(previewSurface), object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        runCatching {
                            session.setRepeatingRequest(req.build(), null, handler)
                            onOpened(camera, session)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        onError("پیکربندی پیش‌نمایش دوربین ناموفق بود")
                    }
                }, handler)
            }

            override fun onDisconnected(camera: CameraDevice) {
                camera.close()
            }

            override fun onError(camera: CameraDevice, error: Int) {
                camera.close()
                onError("خطای دوربین ($error)")
            }
        }, handler)
    } catch (e: Exception) {
        onError(e.message ?: "باز کردن دوربین ناموفق بود")
    }
}

private fun setCameraTorch(context: Context, enabled: Boolean) {
    runCatching {
        val manager = context.getSystemService(CameraManager::class.java) ?: return
        val camId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        manager.setTorchMode(camId, enabled)
    }
}
