package com.wnormcor.fthangouts

data class Contact(
    val id: Long = 0,
    val firstName: String,
    val lastName: String,
    val phone: String,
    val email: String,
    val address: String,
    val photo: String = "",
) {
    val displayName: String
        get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
}

/** State of an outgoing SMS; incoming ones are always SENT. Stored as the ordinal. */
enum class Status { PENDING, SENT, FAILED }

data class Message(
    val id: Long,
    val contactId: Long,
    val body: String,
    val incoming: Boolean,
    val time: Long,
    val status: Status,
)
