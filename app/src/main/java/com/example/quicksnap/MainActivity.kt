package com.example.quicksnap

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var projectionManager: MediaProjectionManager

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (canDrawOverlays()) {
                requestScreenCapturePermission()
            } else {
                Toast.makeText(
                    this,
                    "Cần bật quyền Hiển thị trên ứng dụng khác để hiện nút nổi",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, FloatingScreenshotService::class.java).apply {
                    putExtra(FloatingScreenshotService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(FloatingScreenshotService.EXTRA_DATA, result.data)
                }
                ContextCompat.startForegroundService(this, serviceIntent)
                finish()
            } else {
                Toast.makeText(this, "Bạn đã hủy quyền chụp màn hình", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager =
            getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val startBtn = Button(this).apply {
            text = "Bật nút chụp màn hình nổi"
            setOnClickListener { ensureOverlayThenCapture() }
        }

        val stopBtn = Button(this).apply {
            text = "Tắt nút nổi"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingScreenshotService::class.java))
                Toast.makeText(this@MainActivity, "Đã tắt nút nổi", Toast.LENGTH_SHORT).show()
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
            addView(startBtn)
            addView(stopBtn)
        }

        setContentView(root)
    }

    private fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
    }

    private fun ensureOverlayThenCapture() {
        if (canDrawOverlays()) {
            requestScreenCapturePermission()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }

    private fun requestScreenCapturePermission() {
        screenCaptureLauncher.launch(projectionManager.createScreenCaptureIntent())
    }
}
