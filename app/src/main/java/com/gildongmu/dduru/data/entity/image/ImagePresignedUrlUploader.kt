package com.gildongmu.dduru.data.entity.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import com.gildongmu.dduru.data.entity.image.api.ImagePresignedUrlApi
import com.gildongmu.dduru.data.entity.image.model.ImageUploadFileRequest
import com.gildongmu.dduru.data.entity.image.model.ImageUploadRequest
import com.gildongmu.dduru.domain.entity.ImageUploadPolicyException
import com.gildongmu.dduru.domain.entity.ImageUploadPolicyReason
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val MAX_FILE_SIZE = 5L * 1024 * 1024

class ImagePresignedUrlUploader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val imagePresignedUrlApi: ImagePresignedUrlApi,
    @Named("presignedUploadClient") private val uploadClient: OkHttpClient
) {
    suspend fun uploadImage(
        uri: Uri,
        target: ImageUploadTarget = ImageUploadTarget.PROFILE
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = prepareImage(uri)
            val request = ImageUploadRequest(files = listOf(file.metadata()))
            val presigned = when (target) {
                ImageUploadTarget.PROFILE -> imagePresignedUrlApi.createProfilePresignedUrl(request)
                ImageUploadTarget.JOURNEY -> imagePresignedUrlApi.createJourneyPresignedUrl(request)
                ImageUploadTarget.CHAT -> imagePresignedUrlApi.createChatPresignedUrls(request)
                ImageUploadTarget.POST -> imagePresignedUrlApi.createPostPresignedUrls(request)
                ImageUploadTarget.INQUIRY -> imagePresignedUrlApi.createInquiryPresignedUrl(request)
            }.data?.firstOrNull() ?: error("업로드 URL을 받아오지 못했어요.")
            upload(file, presigned.presignedUrl)
            presigned.fileUrl
        }
    }

    suspend fun uploadChatImages(uris: List<Uri>): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "보낼 사진이 없어요." }
            if (uris.size > 10) throw ImageUploadPolicyException(ImageUploadPolicyReason.TOO_MANY)
            val files = uris.map(::prepareImage)
            val urls = imagePresignedUrlApi.createChatPresignedUrls(
                ImageUploadRequest(files = files.map { it.metadata() })
            ).data ?: error("업로드 URL을 받아오지 못했어요.")
            check(urls.size == files.size) { "업로드 URL을 받아오지 못했어요." }
            files.zip(urls).map { (file, presigned) ->
                upload(file, presigned.presignedUrl)
                presigned.fileUrl
            }
        }
    }

    private data class PreparedImage(val fileName: String, val mimeType: String, val bytes: ByteArray) {
        fun metadata() = ImageUploadFileRequest(fileName = fileName, fileSize = bytes.size.toLong())
    }

    private fun prepareImage(uri: Uri): PreparedImage {
        val extension = resolveExtension(uri)
        validateExtension(extension)
        val fileSize = context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?.use { it.length }
            ?.takeIf { it > 0 }
            ?: error("이미지 크기를 확인할 수 없어요.")
        if (fileSize > MAX_FILE_SIZE) throw ImageUploadPolicyException(ImageUploadPolicyReason.TOO_LARGE)
        return PreparedImage(
            fileName = "${UUID.randomUUID()}.$extension",
            mimeType = if (extension == "png") "image/png" else "image/jpeg",
            bytes = processImage(uri, extension)
        )
    }

    private fun upload(file: PreparedImage, presignedUrl: String) {
        val request = Request.Builder()
            .url(presignedUrl)
            .header("Content-Type", file.mimeType)
            .put(file.bytes.toRequestBody(file.mimeType.toMediaTypeOrNull()))
            .build()
        uploadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("이미지 업로드에 실패했어요.")
        }
    }

    private fun resolveExtension(uri: Uri): String {
        val mimeType = context.contentResolver.getType(uri)
        val mimeExtension = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val pathExtension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())

        return (mimeExtension ?: pathExtension)
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }
            ?: throw ImageUploadPolicyException(ImageUploadPolicyReason.UNSUPPORTED_FORMAT)
    }

    private fun validateExtension(extension: String) {
        val allowedExtensions = setOf("jpg", "jpeg", "png")
        if (extension !in allowedExtensions) {
            throw ImageUploadPolicyException(ImageUploadPolicyReason.UNSUPPORTED_FORMAT)
        }
    }

    private fun processImage(uri: Uri, extension: String): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "이미지를 읽을 수 없어요." }
        val sample = (maxOf(bounds.outWidth, bounds.outHeight) / 1920).coerceAtLeast(1)
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("이미지를 읽을 수 없어요.")
        var oriented: Bitmap? = null
        var resized: Bitmap? = null
        try {
            val rotated = orient(bitmap, uri)
            oriented = rotated
            val scale = minOf(1f, 1920f / maxOf(rotated.width, rotated.height))
            val output = if (scale < 1f) {
                rotated.scale(
                    (rotated.width * scale).toInt().coerceAtLeast(1),
                    (rotated.height * scale).toInt().coerceAtLeast(1)
                )
            } else {
                rotated
            }
            resized = output
            val format = if (extension == "png") Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            fun compress(quality: Int): ByteArray = ByteArrayOutputStream().use {
                check(output.compress(format, quality, it)) { "이미지를 처리할 수 없어요." }
                it.toByteArray()
            }
            var quality = 85
            var bytes = compress(quality)
            while (extension != "png" && bytes.size > MAX_FILE_SIZE && quality > 40) {
                quality -= 5
                bytes = compress(quality)
            }
            if (bytes.size > MAX_FILE_SIZE) throw ImageUploadPolicyException(ImageUploadPolicyReason.TOO_LARGE)
            return bytes
        } finally {
            if (resized != null && resized !== oriented && resized !== bitmap) resized.recycle()
            if (oriented != null && oriented !== bitmap) oriented.recycle()
            bitmap.recycle()
        }
    }

    private fun orient(bitmap: Bitmap, uri: Uri): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    postScale(-1f, 1f)
                }
            }
        }
        return if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )
        }
    }
}

enum class ImageUploadTarget {
    PROFILE,
    JOURNEY,
    INQUIRY,
    CHAT,
    POST
}
