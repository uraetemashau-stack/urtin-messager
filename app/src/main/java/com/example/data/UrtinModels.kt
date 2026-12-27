package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UrtinUser(
    @DocumentId val docId: String = "",
    val urtinNumber: String = "",
    val nom: String = "",
    val prenom: String = "",
    val photoBase64: String = "",
    val online: Boolean = false,
    @ServerTimestamp val lastSeen: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val fullName: String
        get() = listOf(prenom.trim(), nom.trim()).filter { it.isNotEmpty() }.joinToString(" ")
            .ifBlank { urtinNumber.ifBlank { docId } }

    val effectiveNumber: String
        get() = urtinNumber.ifBlank { docId }
}

@Keep
@IgnoreExtraProperties
data class PrivateContact(
    @DocumentId val docId: String = "",
    val urtinNumber: String = "",
    val customName: String = "",
    val nom: String = "",
    val prenom: String = "",
    val photoBase64: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null,
) {
    val displayName: String
        get() = customName.trim().ifBlank {
            listOf(prenom.trim(), nom.trim()).filter { it.isNotEmpty() }.joinToString(" ")
                .ifBlank { urtinNumber.ifBlank { docId } }
        }

    val effectiveNumber: String
        get() = urtinNumber.ifBlank { docId }
}

@Keep
@IgnoreExtraProperties
data class PrivateChat(
    @DocumentId val chatId: String = "",
    val participants: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastMessageType: String = "text",
    val lastSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val unreadCount: Map<String, Long> = emptyMap(),
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val messageId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val type: String = TYPE_TEXT,
    val voiceBase64: String = "",
    val voiceDurationSec: Long = 0L,
    val readBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    companion object {
        const val TYPE_TEXT = "text"
        const val TYPE_VOICE = "voice"
    }
}

@Keep
@IgnoreExtraProperties
data class UrtinGroup(
    @DocumentId val groupId: String = "",
    val name: String = "",
    val photoBase64: String = "",
    val privateCode: String = "",
    val adminId: String = "",
    val memberIds: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class LocalUserSession(
    val registered: Boolean = false,
    val urtinNumber: String = "",
    val nom: String = "",
    val prenom: String = "",
    val photoBase64: String = "",
) {
    val fullName: String
        get() = listOf(prenom.trim(), nom.trim()).filter { it.isNotEmpty() }.joinToString(" ")
            .ifBlank { urtinNumber }
}
