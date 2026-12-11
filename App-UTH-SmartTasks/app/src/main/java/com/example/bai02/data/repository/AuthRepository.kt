package com.example.bai02.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.bai02.data.model.UserProfile
import com.google.android.gms.tasks.Task as GmsTask
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 1. Interface định nghĩa các chức năng xác thực (OOP - Tính trừu tượng Abstraction)
 */
interface AuthRepository {
    val currentUser: FirebaseUser?
    suspend fun signInWithGoogle(activityContext: Context, webClientId: String): Result<UserProfile>
    fun signInAnonymously(onSuccess: (UserProfile) -> Unit, onError: (String) -> Unit)
    fun signOut()
    suspend fun clearCredentialState(context: Context) {}
    fun getUserProfile(): UserProfile
}

/**
 * 2. Lớp triển khai dịch vụ gọi trực tiếp Firebase Authentication & Credential Manager (OOP - Encapsulation)
 */
class FirebaseAuthRepository : AuthRepository {
    // Đối tượng chính của Firebase Auth
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    // Lấy thông tin user hiện tại đang đăng nhập
    override val currentUser: FirebaseUser?
        get() = auth.currentUser

    /**
     * Đăng nhập Google thật qua Android Credential Manager + Firebase GoogleAuthProvider.
     */
    override suspend fun signInWithGoogle(
        activityContext: Context,
        webClientId: String
    ): Result<UserProfile> {
        if (webClientId.isBlank()) {
            return Result.failure(IllegalStateException("Thiếu cấu hình Web Client ID cho Google Sign-In."))
        }

        return try {
            val hostActivity = activityContext.findActivity()
                ?: return Result.failure(IllegalStateException("Không tìm thấy Activity hợp lệ để mở đăng nhập Google."))
            if (hostActivity.isFinishing || hostActivity.isDestroyed) {
                return Result.failure(IllegalStateException("Màn hình hiện tại không còn hợp lệ để đăng nhập Google."))
            }
            val credentialManager = CredentialManager.create(hostActivity)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()

            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val credentialResponse = try {
                credentialManager.getCredential(
                    request = primaryRequest,
                    context = hostActivity
                )
            } catch (_: NoCredentialException) {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                credentialManager.getCredential(
                    request = fallbackRequest,
                    context = hostActivity
                )
            }

            val credential = credentialResponse.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).awaitResult()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Không lấy được thông tin tài khoản Firebase."))

                val fallbackName = googleIdTokenCredential.displayName
                    ?.takeIf { it.isNotBlank() }
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                    ?: "Người dùng"
                val resolvedEmail = user.email ?: googleIdTokenCredential.id

                Result.success(
                    UserProfile(
                        id = user.uid,
                        fullName = fallbackName,
                        email = resolvedEmail,
                        isGoogleLinked = true,
                        greetingName = "$fallbackName!"
                    )
                )
            } else {
                Result.failure(IllegalStateException("Loại thông tin xác thực Google không được hỗ trợ."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(Exception("Bạn đã hủy đăng nhập Google."))
        } catch (_: NoCredentialException) {
            Result.failure(Exception("Không tìm thấy tài khoản Google khả dụng trên thiết bị."))
        } catch (e: GetCredentialException) {
            Result.failure(Exception(e.localizedMessage ?: "Không thể xác thực tài khoản Google."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Đăng nhập Google thất bại."))
        }
    }

    /**
     * Đăng nhập ẩn danh (Dành cho trường hợp cần phiên ẩn danh trực tuyến)
     */
    override fun signInAnonymously(
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signOut()
        auth.signInAnonymously()
            .addOnSuccessListener { result ->
                val user = result.user
                val profile = UserProfile(
                    id = user?.uid ?: "guest_user",
                    fullName = "Khách",
                    email = "",
                    isGoogleLinked = false,
                    greetingName = "Khách!"
                )
                onSuccess(profile)
            }
            .addOnFailureListener { exception ->
                onError(exception.localizedMessage ?: "Đăng nhập thất bại. Máy chủ từ chối kết nối!")
            }
    }

    /**
     * Đăng xuất khỏi Firebase
     */
    override fun signOut() {
        auth.signOut()
    }

    override suspend fun clearCredentialState(context: Context) {
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: Exception) {
            // Không chặn luồng đăng xuất nếu thiết bị không hỗ trợ clearCredentialState
        }
    }

    /**
     * Lấy thông tin người dùng đang đăng nhập
     */
    override fun getUserProfile(): UserProfile {
        val user = auth.currentUser
        return if (user != null) {
            val resolvedEmail = user.email ?: ""
            val resolvedName = user.displayName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail.substringBefore("@").takeIf { it.isNotBlank() }
                ?: "Khách"
            UserProfile(
                id = user.uid,
                fullName = resolvedName,
                email = resolvedEmail,
                isGoogleLinked = !user.isAnonymous && resolvedEmail.isNotBlank(),
                greetingName = "$resolvedName!"
            )
        } else {
            UserProfile()
        }
    }

    private suspend fun <T> GmsTask<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}