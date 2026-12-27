package com.habitat.companion.v4.feature.proof

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.data.media.ProofPhotoStore

/** Permission gate wrapping the pure-Compose [ProofCameraViewport]. */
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
    showChallengeBanner: Boolean = true,
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }

    if (!hasPermission) {
        ProofCameraPermissionCard(permissionDenied, { launcher.launch(Manifest.permission.CAMERA) }, modifier)
        return
    }
    ProofCameraViewport(
        photoStore = photoStore,
        antiCheatChallenge = antiCheatChallenge,
        onSwapChallenge = onSwapChallenge,
        onCaptured = onCaptured,
        onCaptureError = onCaptureError,
        doubleTapFlipEnabled = doubleTapFlipEnabled,
        modifier = modifier,
        fullscreen = fullscreen,
        topChromeOverlay = topChromeOverlay,
        bottomBannerOverlay = bottomBannerOverlay,
        showChallengeBanner = showChallengeBanner,
    )
}
