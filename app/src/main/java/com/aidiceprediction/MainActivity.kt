package com.aidiceprediction

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.util.Size
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var previewView: PreviewView
    private lateinit var motionLabel: TextView
    private lateinit var statusLabel: TextView
    private var previousFrame: ByteArray? = null
    private var motionEma = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            startCamera()
        else ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 10)
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 18)
            setBackgroundColor(Color.rgb(11, 23, 34))
        }
        root.addView(label("AI DICE PREDICTION", 22, Color.WHITE, true))
        root.addView(label("LIVE CAMERA • EXPERIMENTAL", 12, Color.rgb(53, 211, 154), true))
        previewView = PreviewView(this).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
        root.addView(previewView, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = 18; bottomMargin = 16 })
        statusLabel = label("Kamera sedang disiapkan…", 14, Color.WHITE, true)
        root.addView(statusLabel)
        motionLabel = label("Motion score: menunggu frame", 13, Color.LTGRAY, false)
        root.addView(motionLabel)
        root.addView(label("PREDIKSI: BELUM TERKALIBRASI", 18, Color.rgb(255, 204, 102), true))
        root.addView(label("Pengenalan simbol dan prediksi angka 1–6 belum aktif. Kumpulkan sesi eksperimen berlabel sebelum melatih model.", 13, Color.LTGRAY, false))
        root.addView(label("Pastikan dadu dan gelas berada di dalam area kamera.", 12, Color.GRAY, false))
        setContentView(root)
    }

    private fun label(text: String, size: Int, color: Int, bold: Boolean) = TextView(this).apply {
        this.text = text; textSize = size.toFloat(); setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(0, 8, 0, 8)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder().setTargetResolution(Size(320, 240))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(executor) { image ->
                try {
                    val buffer = image.planes.first().buffer
                    val bytes = ByteArray(buffer.remaining()); buffer.get(bytes)
                    var diff = 0.0
                    val prev = previousFrame
                    if (prev != null && prev.size == bytes.size) {
                        var sum = 0L; var i = 0
                        while (i < bytes.size) {
                            sum += abs((bytes[i].toInt() and 0xff) - (prev[i].toInt() and 0xff)); i += 8
                        }
                        diff = sum.toDouble() / (bytes.size / 8.0)
                    }
                    previousFrame = bytes
                    motionEma = motionEma * 0.75 + diff * 0.25
                    runOnUiThread {
                        motionLabel.text = "Motion score (indikator kasar): %.2f".format(motionEma)
                        statusLabel.text = if (motionEma > 4.0) "Gerakan terdeteksi" else "Memantau gerakan…"
                    }
                } finally { image.close() }
            }
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            } catch (e: Exception) { statusLabel.text = "Gagal membuka kamera: ${e.message}" }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) startCamera()
        else statusLabel.text = "Izin kamera diperlukan untuk menjalankan Live Mode."
    }

    override fun onDestroy() { super.onDestroy(); executor.shutdown() }
}