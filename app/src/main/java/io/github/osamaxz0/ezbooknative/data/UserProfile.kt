package io.github.osamaxz0.ezbooknative.data

data class UserProfile(
    val username: String = "",
    val email: String = "",
    val nickname: String = "",
    val avatar: String = "",
    val avatarProvider: String = "",
    val defaultAccountId: String = "0",
    val defaultCurrency: String = "",
    val language: String = "",
    val firstDayOfWeek: Int = 1,
    val longTimeFormat: Int = 0,
    val shortTimeFormat: Int = 0,
    val longDateFormat: Int = 0,
    val shortDateFormat: Int = 0,
    val emailVerified: Boolean = false,
) {
    val displayName: String get() = nickname.ifBlank { username }
    val initial: String get() = displayName.firstOrNull()?.uppercase() ?: username.firstOrNull()?.uppercase() ?: "?"
}
