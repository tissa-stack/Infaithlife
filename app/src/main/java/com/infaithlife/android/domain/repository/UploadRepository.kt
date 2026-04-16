package com.infaithlife.android.domain.repository

data class PresignedUpload(
    val uploadUrl: String,
    val tempKey: String,
    val fileUrl: String,
)

interface UploadRepository {
    suspend fun presignAvatarUpload(filename: String, contentType: String): Result<PresignedUpload>
    suspend fun putToUploadUrl(uploadUrl: String, contentType: String, bytes: ByteArray): Result<Unit>
}

