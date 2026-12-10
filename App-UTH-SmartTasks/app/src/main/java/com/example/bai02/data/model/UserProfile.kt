package com.example.bai02.data.model

/**
 * Lớp đại diện cho thông tin người dùng trong ứng dụng (OOP - Encapsulation).
 * Mặc định ở trạng thái Khách ("Khách" -> chữ cái đầu "K") khi chưa liên kết tài khoản.
 */
data class UserProfile(
    val id: String = "guest_user",
    val fullName: String = "Khách",
    val email: String = "",
    val isGoogleLinked: Boolean = false,
    val greetingName: String = "Khách!",
    val customInitials: String? = null
) {
    /**
     * Tự động lấy chữ cái đầu đại diện cho avatar:
     * - 2 từ trở lên: lấy chữ đầu của từ đầu và từ cuối (VD: "Minh Anh" -> "MA").
     * - 1 từ: lấy chữ cái đầu tiên (VD: "Khách" -> "K").
     */
    val initials: String
        get() = customInitials ?: calculateInitials(fullName)

    private fun calculateInitials(name: String): String {
        val parts = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
            parts.size == 1 -> parts.first().first().uppercase()
            else -> "K"
        }
    }

    val greetingText: String
        get() = "Chào $greetingName"
}
