package com.habitat.companion.v4.feature.proof

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

/** Live embedded CameraX viewfinder with zero-overlap top/bottom overlay slots & double-tap lens flip. */
@Composable
internal fun ProofCameraView(
    photoStore: ProofPhotoStore,
    antiCheatChallenge: String,
    onSwapChallenge: () -> Unit,
    onCaptured: (String) -> Unit,
    onCaptureError: (String) -> Unit,
    doubleTapFlipEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
    topChromeOverlay: (@Composable () -> Unit)? = null,
    bottomBannerOverlay: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted; permissionDenied = !granted
    }

    if (!hasPermission) {
        ProofCameraPermissionCard(permissionDenied, { launcher.launch(Manifest.permission.CAMERA) }, modifier)
        return
    }
    LiveCameraXPreview(
        photoStore, antiCheatChallenge, onSwapChallenge, onCaptured, onCaptureError,
        doubleTapFlipEnabled, modifier, fullscreen, topChromeOverlay, bottomBannerOverlay,
    )
}

@Composable
private fun LiveCameraXPreview(
    photoStore: ProofPhotoStore,
    antiCheatChallenge: String,
    onSwapChallenge: () -> Unit,
    onCaptured: (String) -> Unit,
    onCaptureError: (String) -> Unit,
    doubleTapFlipEnabled: Boolean,
    modifier: Modifier,
    fullscreen: Boolean,
    topChromeOverlay: (@Composable () -> Unit)?,
    bottomBannerOverlay: (@Composable () -> Unit)?,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    val executor = remember(context) { ContextCompat.getMainExecutor(context) }
    val previewView = remember(context) { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }

    var capturing by remember { mutableStateOf(false) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var canSwitchLens by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val flipLens = {
        if (canSwitchLens) {
            haptics.cameraSnap()
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        }
    }

    LaunchedEffect(lensFacing, lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                cameraProvider = provider
                val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                canSwitchLens = hasBack && hasFront
                val selector = when {
                    lensFacing == CameraSelector.LENS_FACING_FRONT && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> throw IllegalStateException("No camera lens found on this device.")
                }
                val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                provider.unbindAll()
                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                boundCamera = cam
                hasFlash = cam.cameraInfo.hasFlashUnit()
                torchEnabled = false
            }.onFailure { err -> onCaptureError("Camera unavailable: ${err.message ?: "unknown error"}") }
        }, executor)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProvider?.unbindAll() }
        }
    }

    val boxModifier = (if (fullscreen) {
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)
    } else {
        modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(tokens.cardCornerRadius)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
    })
        .pointerInput(doubleTapFlipEnabled, canSwitchLens) {
            if (doubleTapFlipEnabled) {
                detectTapGestures(onDoubleTap = { flipLens() })
            }
        }
        .testTag("proof_camerax_viewfinder")

    Box(modifier = boxModifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        androidx.compose.foundation.layout.Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            topChromeOverlay?.invoke()
            ProofChallengeBanner(antiCheatChallenge, onSwapChallenge, Modifier.fillMaxWidth())
        }
        androidx.compose.foundation.layout.Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            bottomBannerOverlay?.invoke()
            ProofCameraControlsBar(
                torchEnabled = torchEnabled,
                hasFlash = hasFlash,
                capturing = capturing,
                canSwitchLens = canSwitchLens,
                lensFlipped = lensFacing == CameraSelector.LENS_FACING_FRONT,
                onToggleTorch = { val next = !torchEnabled; boundCamera?.cameraControl?.enableTorch(next); torchEnabled = next },
                onShutter = {
                    val target = photoStore.createProofFile()
                    val options = ImageCapture.OutputFileOptions.Builder(target).build()
                    capturing = true
                    imageCapture.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) { capturing = false; onCaptured(target.absolutePath) }
                        override fun onError(exc: ImageCaptureException) { capturing = false; photoStore.deletePhoto(target.absolutePath); onCaptureError("Capture failed: ${exc.message ?: "try again"}") }
                    })
                },
                onSwitchLens = flipLens,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
