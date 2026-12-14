package com.gildongmu.dduru.data.entity.image

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.gildongmu.dduru.data.entity.image.api.ImagePresignedUrlApi
import com.gildongmu.dduru.data.entity.image.model.ImageUploadFileRequest
import com.gildongmu.dduru.data.entity.image.model.ImageUploadRequest
import com.gildongmu.dduru.domain.entity.ImageUploadPolicyException
import com.gildongmu.dduru.domain.entity.ImageUploadPolicyReason
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source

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
            val extension = resolveExtension(uri)
            validateExtension(extension)

            val fileName = "${UUID.randomUUID()}.$extension"
            val fileSize = context.contentResolver.openAssetFileDescriptor(uri, "r")
                ?.use { it.length }
                ?.takeIf { it > 0 }
                ?: error("이미지 크기를 확인할 수 없어요.")
            if (fileSize > MAX_FILE_SIZE) throw ImageUploadPolicyException(ImageUploadPolicyReason.TOO_LARGE)
            val presignedUrlRequest = ImageUploadRequest(
                files = listOf(ImageUploadFileRequest(fileName = fileName, fileSize = fileSize))
            )
            val presigned = when (target) {
                ImageUploadTarget.PROFILE -> imagePresignedUrlApi.createProfilePresignedUrl(presignedUrlRequest)
                ImageUploadTarget.JOURNEY -> imagePresignedUrlApi.createJourneyPresignedUrl(presignedUrlRequest)
                ImageUploadTarget.CHAT -> imagePresignedUrlApi.createChatPresignedUrls(presignedUrlRequest)
                ImageUploadTarget.POST -> imagePresignedUrlApi.createPostPresignedUrls(presignedUrlRequest)
                ImageUploadTarget.INQUIRY -> imagePresignedUrlApi.createInquiryPresignedUrl(presignedUrlRequest)
            }.data?.firstOrNull() ?: error("업로드 URL을 받아오지 못했어요.")

            val mimeType = context.contentResolver.getType(uri) ?: defaultMimeType(extension)

            val request = Request.Builder()
                .url(presigned.presignedUrl)
                .header("Content-Type", mimeType)
                .put(uri.asRequestBody(mimeType, fileSize))
                .build()

            uploadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("이미지 업로드에 실패했어요.")
                }
            }

            presigned.fileUrl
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

    private fun defaultMimeType(extension: String): String {
        return when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            else -> "application/octet-stream"
        }
    }

    private fun Uri.asRequestBody(mimeType: String, fileSize: Long): RequestBody {
        val contentResolver = context.contentResolver
        return object : RequestBody() {
            override fun contentType() = mimeType.toMediaTypeOrNull()

            override fun contentLength(): Long = fileSize

            override fun writeTo(sink: BufferedSink) {
                contentResolver.openInputStream(this@asRequestBody)?.use { input ->
                    sink.writeAll(input.source())
                } ?: error("이미지 파일을 읽을 수 없어요.")
            }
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
