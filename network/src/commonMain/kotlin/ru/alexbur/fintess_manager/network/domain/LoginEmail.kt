package ru.alexbur.fintess_manager.network.domain

private val emailLocal = Regex("[a-zA-Z0-9!#\$%&'*+/=?^_`{|}~-]+(?:\\.[a-zA-Z0-9!#\$%&'*+/=?^_`{|}~-]+)*")
private val emailDomain = Regex("[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+")

fun isLoginEmail(email: String): Boolean {
    val at = email.indexOf('@')
    return email.length <= 254 && at in 1..64 &&
        emailLocal.matches(email.substring(0, at)) && emailDomain.matches(email.substring(at + 1))
}
