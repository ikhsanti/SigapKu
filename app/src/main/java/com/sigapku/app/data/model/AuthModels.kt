package com.sigapku.app.data.model

import com.google.gson.annotations.SerializedName

data class AuthSignInRequest(
    val email: String,
    val password: String,
)

data class AuthSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap(),
)

data class AuthRefreshRequest(
    @SerializedName("refresh_token")
    val refreshToken: String,
)

data class AuthUser(
    val id: String? = null,
    val email: String? = null,
    @SerializedName("user_metadata")
    val userMetadata: Map<String, Any?>? = null,
) {
    fun displayName(): String {
        val metaName = userMetadata?.get("full_name")?.toString()?.trim()
        if (!metaName.isNullOrBlank()) return metaName
        return email?.substringBefore("@").orEmpty().ifBlank { "Pengguna SigapKu" }
    }
}

data class AuthResponse(
    @SerializedName("access_token")
    val accessToken: String? = null,
    @SerializedName("refresh_token")
    val refreshToken: String? = null,
    @SerializedName("token_type")
    val tokenType: String? = null,
    @SerializedName("expires_in")
    val expiresIn: Long? = null,
    val user: AuthUser? = null,
    // Supabase signup when email confirmation is enabled may return top-level id/email
    val id: String? = null,
    val email: String? = null,
)

data class AuthErrorResponse(
    val error: String? = null,
    @SerializedName("error_description")
    val errorDescription: String? = null,
    val msg: String? = null,
    val message: String? = null,
    @SerializedName("error_code")
    val errorCode: String? = null,
) {
    fun bestMessage(): String =
        errorDescription ?: msg ?: message ?: error ?: "Terjadi kesalahan autentikasi"
}
