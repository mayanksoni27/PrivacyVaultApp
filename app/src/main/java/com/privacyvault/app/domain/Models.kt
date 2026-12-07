package com.privacyvault.app.domain

data class VaultItem(
    val id: String,
    val name: String,
    val mime: String,
    val size: Long,
    val isVideo: Boolean,
    val hasThumb: Boolean,
    val addedAt: Long,
    val category: Int
)

data class Note(
    val id: Long,
    val title: String,
    val body: String,
    val color: Int,
    val updatedAt: Long
)

data class PrivateContact(
    val id: Long,
    val name: String,
    val phone: String
)

data class IntruderLog(
    val id: String,
    val takenAt: Long
)

object BinKind {
    const val FILE = 0
    const val NOTE = 1
    const val CONTACT = 2
}

data class BinEntry(
    val kind: Int,
    val key: String,
    val title: String,
    val subtitle: String,
    val deletedAt: Long
)

object Category {
    const val MEDIA = 0
    const val DOCS = 1
}
