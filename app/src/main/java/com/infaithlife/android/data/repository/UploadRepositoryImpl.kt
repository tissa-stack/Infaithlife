package com.infaithlife.android.data.repository

import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.UploadPresignRequestDto
import com.infaithlife.android.domain.repository.PresignedUpload
import com.infaithlife.android.domain.repository.UploadRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class UploadRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    @Named("upload_http") private val uploadHttp: OkHttpClient,
) : UploadRepository {

    override suspend fun presignAvatarUpload(
        filename: String,
        contentType: String,
    ): Result<PresignedUpload> = runCatching {
        val res = api.presignUpload(
            UploadPresignRequestDto(
                purpose = "avatar",
                filename = filename,
                contentType = contentType,
            ),
        )
        PresignedUpload(
            uploadUrl = res.uploadUrl,
            tempKey = res.tempKey,
            fileUrl = res.fileUrl,
        )
    }

    override suspend fun putToUploadUrl(
        uploadUrl: String,
        contentType: String,
        bytes: ByteArray,
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            // Presigned URLs include content-type in signed headers.
            // The PUT must include the same Content-Type header, otherwise storage rejects it.
            val req = Request.Builder()
                .url(uploadUrl)
                .put(bytes.toRequestBody(contentType.toMediaType()))
                .header("Content-Type", contentType)
                .build()

            uploadHttp.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    resp.body?.close()
                    error("Upload failed (${resp.code})")
                }
            }
            Unit
        }
    }
}

