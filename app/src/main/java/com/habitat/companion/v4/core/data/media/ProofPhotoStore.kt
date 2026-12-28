package com.habitat.companion.v4.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Durable proof photo vault scoped strictly to context.filesDir/proofs/.
 * Never uses cacheDir so PENDING_RETRY and SAVED collage images survive OS cache clears.
 */
class ProofPhotoStore(context: Context) {
    private val appContext = context.applicationContext
    private val proofsDir: File = File(appContext.filesDir, PROOFS_DIR_NAME).apply { mkdirs() }
    private val authority: String = "${appContext.packageName}.proofprovider"

    fun createProofFile(): File {
        ensureDir()
        return File(proofsDir, "${UUID.randomUUID()}.jpg")
    }

    fun createCaptureTarget(): Pair<File, Uri> {
        val file = createProofFile()
        val uri = FileProvider.getUriForFile(appContext, authority, file)
        return file to uri
    }

    /**
     * Copies and downscales any picked or captured image into filesDir/proofs/{uuid}.jpg
     * capped at maxEdgePx (1280px default) and ~80% JPEG quality.
     */
    fun persistDownscaledFromUri(sourceUri: Uri, maxEdgePx: Int = MAX_UPLOAD_EDGE_PX): String? {
        ensureDir()
        val target = File(proofsDir, "${UUID.randomUUID()}.jpg")
        return persistDownscaled(target) {
            decodeSampledFromUri(sourceUri, maxEdgePx)
        }
    }

    /**
     * Re-encodes an existing camera capture inside filesDir/proofs/ in-place if it exceeds 1280px.
     */
    fun normalizeLocalCapture(localPath: String, maxEdgePx: Int = MAX_UPLOAD_EDGE_PX): String? {
        val file = resolveConfinedFile(localPath) ?: return null
        if (!file.exists() || file.length() == 0L) return null
        return persistDownscaled(file) {
            decodeSampledFromFile(file, maxEdgePx)
        }
    }

    fun readBase64Jpeg(localPath: String): String? {
        val file = resolveConfinedFile(localPath) ?: return null
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    /**
     * Re-encodes proof image for Gemini upload at 384px (standard) or 768px (OCR),
     * never upscaling, and stripping EXIF metadata via fresh JPEG compression.
     */
    fun readCompressedBase64Jpeg(localPath: String, ocrHighDetail: Boolean): String? {
        val file = resolveConfinedFile(localPath) ?: return null
        if (!file.exists() || !file.isFile) return null
        val tier = com.habitat.companion.v4.core.domain.proof.GeminiMediaResolution.forOcr(ocrHighDetail)
        val bitmap = decodeSampledFromFile(file, tier.maxEdgePx) ?: return null
        return try {
            val spec = com.habitat.companion.v4.core.domain.proof.GeminiImageCompressor.computeSpec(
                rawWidth = bitmap.width,
                rawHeight = bitmap.height,
                ocrHighDetail = ocrHighDetail,
            )
            val scaled = if (spec.didDownscale) {
                Bitmap.createScaledBitmap(bitmap, spec.targetWidth, spec.targetHeight, true)
            } else {
                bitmap
            }
            val bytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, spec.jpegQuality, out)
                out.toByteArray()
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            bitmap.recycle()
            null
        }
    }

    fun decodeThumbnail(localPath: String, maxEdgePx: Int = THUMB_EDGE_PX): Bitmap? {
        val file = resolveConfinedFile(localPath) ?: return null
        if (!file.exists() || !file.isFile) return null
        return decodeSampledFromFile(file, maxEdgePx)
    }

    fun deletePhoto(localPath: String) {
        val file = resolveConfinedFile(localPath) ?: return
        if (file.exists()) file.delete()
    }

    private fun persistDownscaled(target: File, decoder: () -> Bitmap?): String? {
        val bitmap = decoder() ?: return null
        return try {
            val scaled = scaleDownIfNeeded(bitmap, MAX_UPLOAD_EDGE_PX)
            val tmp = File(proofsDir, "${target.name}.tmp")
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                tmp.writeBytes(out.toByteArray())
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            if (tmp.renameTo(target)) {
                target.absolutePath
            } else {
                target.writeBytes(tmp.readBytes())
                tmp.delete()
                target.absolutePath
            }
        } catch (_: Exception) {
            bitmap.recycle()
            null
        }
    }

    private fun decodeSampledFromUri(uri: Uri, maxEdgePx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val rotation = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                readExifRotation(ExifInterface(stream))
            } ?: 0
        }.getOrDefault(0)
        rotateIfNeeded(decoded, rotation)
    }.getOrNull()

    private fun decodeSampledFromFile(file: File, maxEdgePx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val rotation = runCatching { readExifRotation(ExifInterface(file.absolutePath)) }.getOrDefault(0)
        rotateIfNeeded(decoded, rotation)
    }.getOrNull()

    private fun resolveConfinedFile(rawPath: String): File? = runCatching {
        val base = proofsDir.canonicalPath + File.separator
        val candidate = File(rawPath).canonicalFile
        if (candidate.path.startsWith(base)) candidate else null
    }.getOrNull()

    private fun ensureDir() {
        if (!proofsDir.exists()) proofsDir.mkdirs()
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sample = 1
        val largest = max(width, height)
        if (largest <= maxEdgePx || largest <= 0) return sample
        while (largest / sample > maxEdgePx * 2) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val (w, h) = com.habitat.companion.v4.core.domain.proof.ProofRotationHelper.targetScaledDimensions(
            rawWidth = bitmap.width,
            rawHeight = bitmap.height,
            rotationDegrees = 0, // Bitmap is already rotated upright before downscaling.
            maxEdgePx = maxEdgePx,
        )
        if (w == bitmap.width && h == bitmap.height) return bitmap
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun readExifRotation(exif: ExifInterface): Int =
        com.habitat.companion.v4.core.domain.proof.ProofRotationHelper.exifOrientationToDegrees(
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL),
        )

    // JPEG re-compression strips stale EXIF orientation tags once pixels are physically upright.
    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    companion object {
        const val PROOFS_DIR_NAME = "proofs"
        const val MAX_UPLOAD_EDGE_PX = 1280
        const val THUMB_EDGE_PX = 320
        const val PREVIEW_EDGE_PX = 1080
        private const val JPEG_QUALITY = 80
    }
}
