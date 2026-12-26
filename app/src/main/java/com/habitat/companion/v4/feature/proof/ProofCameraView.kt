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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

/**
 * Live embedded CameraX viewfinder writing straight to filesDir/proofs/ (zero gallery uploads).
 * Hardened for real devices: Torch/Flash toggle, Front/Rear lens flip with graceful fallback,
 * clean lifecycle rebind & unbindAll on leave.
 */
@Composable
internal fun ProofCameraView(
    photoStore: ProofPhotoStore,
    antiCheatChallenge: String,
    onSwapChallenge: () -> Unit,
    onCaptured: (String) -> Unit,
    onCaptureError: (String) -> Unit,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    if (!hasPermission) {
        ProofCameraPermissionCard(
            permissionDenied = permissionDenied,
            onRequestPermission = { launcher.launch(Manifest.permission.CAMERA) },
            modifier = modifier,
        )
        return
    }

    LiveCameraXPreview(photoStore, antiCheatChallenge, onSwapChallenge, onCaptured, onCaptureError, modifier, fullscreen)
}

@Composable
private fun LiveCameraXPreview(
    photoStore: ProofPhotoStore,
    antiCheatChallenge: String,
    onSwapChallenge: () -> Unit,
    onCaptured: (String) -> Unit,
    onCaptureError: (String) -> Unit,
    modifier: Modifier = Modifier,
    fullscreen: Boolean = false,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalHabitatDesignTokens.current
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
            }.onFailure { err ->
                onCaptureError("Camera unavailable: ${err.message ?: "unknown error"}")
            }
        }, executor)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProvider?.unbindAll() }
        }
    }

    val boxModifier = if (fullscreen) {
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .testTag("proof_camerax_viewfinder")
    } else {
        modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(RoundedCornerShape(tokens.cardCornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .testTag("proof_camerax_viewfinder")
    }

    Box(modifier = boxModifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(10.dp),
        ) {
            Row(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    passiveKey = antiCheatChallenge,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("LIVE CHALLENGE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    Text(antiCheatChallenge, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
                }
                HabitatIconButton(
                    onClick = onSwapChallenge,
                    idleIcon = Icons.Outlined.Refresh,
                    contentDescription = "New challenge",
                    motionKind = IconMotionKind.SPIN_SETTLE,
                    modifier = Modifier.testTag("proof_swap_challenge"),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HabitatIconButton(
                onClick = {
                    val next = !torchEnabled
                    boundCamera?.cameraControl?.enableTorch(next)
                    torchEnabled = next
                },
                enabled = hasFlash,
                idleIcon = Icons.Outlined.FlashOff,
                activeIcon = Icons.Outlined.FlashOn,
                active = torchEnabled,
                contentDescription = if (torchEnabled) "Turn torch off" else "Turn torch on",
                motionKind = IconMotionKind.TILT_BOUNCE,
                tint = MaterialTheme.colorScheme.onSurface,
                activeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                activeBadgeColor = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.testTag("proof_camerax_torch"),
            )

            FilledIconButton(
                enabled = !capturing,
                onClick = {
                    val target = photoStore.createProofFile()
                    val options = ImageCapture.OutputFileOptions.Builder(target).build()
                    capturing = true
                    imageCapture.takePicture(options, executor, object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            capturing = false
                            onCaptured(target.absolutePath)
                        }
                        override fun onError(exc: ImageCaptureException) {
                            capturing = false
                            photoStore.deletePhoto(target.absolutePath)
                            onCaptureError("Capture failed: ${exc.message ?: "try again"}")
                        }
                    })
                },
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.size(64.dp).testTag("proof_camerax_shutter"),
            ) {
                if (capturing) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.CameraAlt,
                        contentDescription = "Capture live proof",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        motionKind = IconMotionKind.LENS_CLICK,
                        iconSize = 28.dp,
                    )
                }
            }

            HabitatIconButton(
                onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }
                },
                enabled = canSwitchLens,
                idleIcon = Icons.Outlined.Cameraswitch,
                contentDescription = "Switch camera lens",
                motionKind = IconMotionKind.LENS_CLICK,
                tint = MaterialTheme.colorScheme.onSurface,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                modifier = Modifier.testTag("proof_camerax_flip"),
            )
        }
    }
}
