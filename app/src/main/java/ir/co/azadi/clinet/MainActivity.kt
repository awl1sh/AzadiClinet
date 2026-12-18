package ir.co.azadi.clinet

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import ir.co.azadi.clinet.ui.AzadiApp
import ir.co.azadi.clinet.ui.AzadiViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    companion object {
        const val SUPPORT = AzadiViewModel.SUPPORT_URL
    }

    private val viewModel: AzadiViewModel by viewModels()
    private var pendingVpnConfig: String? = null

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val config = pendingVpnConfig
        pendingVpnConfig = null
        if (result.resultCode == RESULT_OK && config != null) {
            viewModel.startVpnService(this, config)
        } else if (config != null) {
            viewModel.showSnackbar("مجوز سرویس VPN صادر نشد")
        }
    }

    private val playUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.updateCoordinator.onPlayFlowResult(result.resultCode)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Notification delivery gracefully respects granted/denied state */ }

    private val qrScannerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val payload = result.data?.getStringExtra(QrScannerActivity.EXTRA_SCANNED_PAYLOAD)?.trim().orEmpty()
            if (payload.isNotEmpty()) {
                if (payload.startsWith("https://", ignoreCase = true)) {
                    viewModel.addSubscriptionSource(payload)
                } else {
                    viewModel.saveUserConfig(payload, "")
                }
            }
        }
    }

    override fun attachBaseContext(base: Context) {
        val selected = base.getSharedPreferences("azadi_settings", MODE_PRIVATE)
            .getString("language", "system") ?: "system"
        if (selected != "system") {
            val locale = Locale.forLanguageTag(selected)
            val configuration = Configuration(base.resources.configuration)
            configuration.setLocale(locale)
            super.attachBaseContext(base.createConfigurationContext(configuration))
        } else {
            super.attachBaseContext(base)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)

        viewModel.attachPlayLauncher(playUpdateLauncher)
        requestNotificationPermissionIfNeeded()

        if (viewModel.consumeAutoConnectOnLaunch() && VpnService.prepare(this) == null) {
            val state = viewModel.uiState.value
            if (state.vpnSettings.smartBestServer || state.currentConfig.isBlank()) {
                viewModel.connectFastestServer { best -> handleConnectRequest(best) }
            } else {
                handleConnectRequest(state.currentConfig)
            }
        }

        setContent {
            AzadiApp(
                activity = this,
                viewModel = viewModel,
                onRequestConnect = { rawConfig -> handleConnectRequest(rawConfig) },
                onDisconnect = { viewModel.stopVpnService(this) },
                onOpenEngineManager = {
                    startActivity(Intent(this, EngineManagerActivity::class.java))
                },
                onOpenSupport = {
                    startActivity(Intent(this, OnlineSupportActivity::class.java))
                },
                onOpenQrScanner = {
                    qrScannerLauncher.launch(Intent(this, QrScannerActivity::class.java))
                },
                onOpenNotificationSettings = { openNotificationSettings() },
                onOpenExternalUrl = { url -> openExternal(url) },
                onShareApp = { message -> shareAppInvite(message) },
                onComposeReportEmail = { composeReport() },
                onRecreateForLanguage = { recreate() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume(this)
    }

    private fun handleConnectRequest(rawConfig: String) {
        val validation = viewModel.validateAndPrepareConfig(rawConfig)
        validation.onFailure { err ->
            viewModel.showSnackbar("کانفیگ نامعتبر است: ${err.message}")
        }.onSuccess { validated ->
            val vpnPrepareIntent = VpnService.prepare(this)
            if (vpnPrepareIntent != null) {
                pendingVpnConfig = validated
                vpnPermissionLauncher.launch(vpnPrepareIntent)
            } else {
                viewModel.startVpnService(this, validated)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openNotificationSettings() {
        val intent = Intent().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            } else {
                action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                data = Uri.parse("package:$packageName")
            }
        }
        runCatching { startActivity(intent) }
    }

    private fun shareAppInvite(message: String) {
        val textToSend = message.ifBlank {
            "دانلود و استفاده از AzadiClinet:\n${AzadiViewModel.SHARE_APP_URL}"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "AzadiClinet")
            putExtra(Intent.EXTRA_TEXT, textToSend)
        }
        runCatching {
            startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری AzadiClinet"))
        }.onFailure {
            Toast.makeText(this, "برنامه‌ای برای اشتراک‌گذاری یافت نشد", Toast.LENGTH_SHORT).show()
        }
    }

    private fun composeReport() {
        val versionName = viewModel.updateState.value.installedVersionName
        val versionCode = viewModel.updateState.value.installedVersionCode
        val diag = viewModel.uiState.value.diagnosticsResult
        val diagnostics = buildString {
            append("لطفاً توضیحات مشکل را بنویسید:\n\n\n\n")
            append("--- اطلاعات دستگاه ---\n")
            append("نسخهٔ برنامه: ").append(versionName).append(" (").append(versionCode).append(")\n")
            append("شناسه دستگاه: ").append(diag.appDeviceId).append("\n")
            append("دستگاه: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n")
            append("اندروید: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n")
            append("زبان: ").append(Locale.getDefault().toLanguageTag())
        }
        val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:ahmadiapps@outlook.com")).apply {
            putExtra(Intent.EXTRA_SUBJECT, "گزارش مشکل Azadi Client")
            putExtra(Intent.EXTRA_TEXT, diagnostics)
        }
        try {
            startActivity(email)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "برنامهٔ ایمیل روی دستگاه پیدا نشد", Toast.LENGTH_LONG).show()
        }
    }

    private fun openExternal(address: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "برنامه‌ای برای بازکردن لینک پیدا نشد", Toast.LENGTH_SHORT).show()
        }
    }
}
