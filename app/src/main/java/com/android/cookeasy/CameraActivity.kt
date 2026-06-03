package com.android.cookeasy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import java.io.File

class CameraActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var imageCapture: ImageCapture

    private val CAMERA_PERMISSION_CODE = 1001
    private val GALLERY_PERMISSION_CODE = 1002
    private val GALLERY_REQUEST_CODE = 999

    // 👉 mode AI
    private var detectMode = "food" // mặc định

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        previewView = findViewById(R.id.previewView)
        val btnCapture = findViewById<ImageButton>(R.id.btnCapture)
        val btnGallery = findViewById<ImageButton>(R.id.btnGallery)

        // 👉 nút chọn mode
        val btnFood = findViewById<Button>(R.id.btnFood)
        val btnIngredient = findViewById<Button>(R.id.btnIngredient)

        // mặc định chọn món ăn
        btnFood.setBackgroundTintList(
            ContextCompat.getColorStateList(this, android.R.color.holo_red_light)
        )

        checkCameraPermission()

        btnCapture.setOnClickListener {
            takePhoto()
        }

        btnGallery.setOnClickListener {
            checkGalleryPermission()
        }

        // ================= MODE CLICK =================

        btnFood.setOnClickListener {
            detectMode = "food"

            btnFood.setBackgroundTintList(
                ContextCompat.getColorStateList(this, android.R.color.holo_red_light)
            )
            btnIngredient.setBackgroundTintList(
                ContextCompat.getColorStateList(this, android.R.color.darker_gray)
            )
        }

        btnIngredient.setOnClickListener {
            detectMode = "ingredient"

            btnIngredient.setBackgroundTintList(
                ContextCompat.getColorStateList(this, android.R.color.holo_green_light)
            )
            btnFood.setBackgroundTintList(
                ContextCompat.getColorStateList(this, android.R.color.darker_gray)
            )
        }
    }

    // ================= CAMERA =================

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_CODE)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            imageCapture = ImageCapture.Builder().build()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageCapture
            )

        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val file = File(externalCacheDir, "photo.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {

                    val uri = Uri.fromFile(file)
                    goToResult(uri)
                }

                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(this@CameraActivity, "Lỗi chụp ảnh", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // ================= GALLERY =================

    private fun checkGalleryPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission)
            == PackageManager.PERMISSION_GRANTED
        ) {
            openGallery()
        } else {
            requestPermissions(arrayOf(permission), GALLERY_PERMISSION_CODE)
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK)
        intent.type = "image/*"
        startActivityForResult(intent, GALLERY_REQUEST_CODE)
    }

    // ================= RESULT =================

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == GALLERY_REQUEST_CODE && resultCode == RESULT_OK) {
            val uri = data?.data
            if (uri != null) {
                goToResult(uri)
            }
        }
    }

    // ================= PERMISSION =================

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CAMERA_PERMISSION_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        }

        if (requestCode == GALLERY_PERMISSION_CODE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            openGallery()
        }
    }

    // ================= NAVIGATION =================

    private fun goToResult(uri: Uri) {

        if (detectMode == "food") {
            val intent = Intent(this, AIResultsActivity::class.java)
            intent.putExtra("imageUri", uri.toString())
            startActivity(intent)
        } else {
            val intent = Intent(this, IngredientResultsActivity::class.java)
            intent.putExtra("imageUri", uri.toString())
            startActivity(intent)
        }
    }
}