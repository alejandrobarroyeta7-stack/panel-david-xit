package com.david.xit

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private var remoteService: IRemoteFileService? = null
    private val shizukuCode = 1001

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName("com.david.xit", RemoteFileService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("file_service")
        .debuggable(true)
        .version(1)

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            remoteService = IRemoteFileService.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteService = null
        }
    }

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
                startFloatingPanelService()
            } else {
                Toast.makeText(this, "Activa 'Mostrar sobre otras apps'", Toast.LENGTH_SHORT).show()
            }
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val webView = WebView(this)
        setContentView(webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.addJavascriptInterface(ShizukuBridge(), "AndroidBridge")
        webView.loadUrl("file:///android_asset/panel.html")

        checkAndBindShizuku()
    }

    fun openFloatingPanel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        } else {
            startFloatingPanelService()
        }
    }

    private fun startFloatingPanelService() {
        startService(Intent(this, FloatingPanelService::class.java))
    }

    private fun checkAndBindShizuku() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Abre y activa Shizuku primero", Toast.LENGTH_SHORT).show()
            return
        }

        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        } else {
            Shizuku.requestPermission(shizukuCode)
        }
    }

    inner class ShizukuBridge {
        @JavascriptInterface
        fun pasteToData(srcPath: String, dstPath: String) {
            runOnUiThread {
                if (!Shizuku.pingBinder()) {
                    Toast.makeText(this@MainActivity, "Shizuku no está activo", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }

                if (remoteService == null) {
                    checkAndBindShizuku()
                    Toast.makeText(this@MainActivity, "Vinculando Shizuku, reintenta", Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }

                val ok = try {
                    remoteService?.copyFile(srcPath, dstPath) == true
                } catch (_: Exception) {
                    false
                }

                val msg = if (ok) "Pegado en data listo" else "Falló al pegar en data"
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun openFloating() {
            runOnUiThread {
                openFloatingPanel()
            }
        }
    }
}
