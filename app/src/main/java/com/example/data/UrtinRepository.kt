package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.UrtinApplication
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

class UrtinRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(resolveUrtinFirestore(context.applicationContext))

    suspend fun registerUser(
        urtinNumber: String,
        nom: String,
        prenom: String,
        photoBase64: String,
    ): Result<UrtinUser> = try {
        val cleanNumber = sanitizeUrtinNumber(urtinNumber)
        require(cleanNumber.length >= 3) { "Numéro URTIN invalide" }
        val docRef = db.collection(COLLECTION_USERS).document(cleanNumber)
        val payload = mapOf(
            "urtinNumber" to cleanNumber,
            "nom" to nom.trim(),
            "prenom" to prenom.trim(),
            "photoBase64" to photoBase64,
            "online" to true,
            "lastSeen" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        withTimeout(WRITE_TIMEOUT_MS) {
            docRef.set(payload, SetOptions.merge()).await()
        }
        Result.success(
            UrtinUser(
                docId = cleanNumber,
                urtinNumber = cleanNumber,
                nom = nom.trim(),
                prenom = prenom.trim(),
                photoBase64 = photoBase64,
                online = true,
            )
        )
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "registerUser timed out", e)
        Result.failure(
            Exception(
                "Délai dépassé : Firebase (urtin-messager-2026) ne répond pas. Vérifiez votre connexion Internet, " +
                    "que Cloud Firestore est créé et que les règles autorisent l'écriture."
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "registerUser failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun setOnlineStatus(urtinNumber: String, online: Boolean) {
        val cleanNumber = sanitizeUrtinNumber(urtinNumber)
        if (cleanNumber.isBlank()) return
        try {
            withTimeoutOrNull(SILENT_TIMEOUT_MS) {
                db.collection(COLLECTION_USERS).document(cleanNumber)
                    .set(
                        mapOf(
                            "online" to online,
                            "lastSeen" to FieldValue.serverTimestamp(),
                        ),
                        SetOptions.merge()
                    ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "setOnlineStatus($online) failed: ${e.message}")
        }
    }

    fun observeAllUsers(): Flow<List<UrtinUser>> =
        db.collection(COLLECTION_USERS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UrtinUser::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(compareByDescending<UrtinUser> { it.online }.thenBy { it.fullName.lowercase() })
            }

    suspend fun findUserByUrtinNumber(rawNumber: String): Result<UrtinUser?> = try {
        val cleanNumber = sanitizeUrtinNumber(rawNumber)
        if (cleanNumber.isBlank()) {
            Result.success(null)
        } else {
            val snap = withTimeout(READ_TIMEOUT_MS) {
                db.collection(COLLECTION_USERS).document(cleanNumber).get().await()
            }
            if (snap.exists()) {
                Result.success(
                    snap.toObject(
                        UrtinUser::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            } else {
                Result.success(null)
            }
        }
    } catch (e: TimeoutCancellationException) {
        Log.w(TAG, "findUserByUrtinNumber timed out", e)
        Result.failure(Exception("Vérification expirée : Firebase ne répond pas."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "findUserByUrtinNumber failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun addPrivateContact(
        myUrtin: String,
        targetUser: UrtinUser,
        customName: String = "",
    ): Result<String> = try {
        val me = sanitizeUrtinNumber(myUrtin)
        val other = sanitizeUrtinNumber(targetUser.effectiveNumber)
        require(me.isNotBlank() && other.isNotBlank()) { "Numéros invalides" }

        val contactPayload = mapOf(
            "urtinNumber" to other,
            "customName" to customName.trim(),
            "nom" to targetUser.nom,
            "prenom" to targetUser.prenom,
            "photoBase64" to targetUser.photoBase64,
            "addedAt" to FieldValue.serverTimestamp(),
        )
        withTimeout(WRITE_TIMEOUT_MS) {
            db.collection(COLLECTION_USERS)
                .document(me)
                .collection(SUBCOLLECTION_CONTACTS)
                .document(other)
                .set(contactPayload, SetOptions.merge())
                .await()

            val chatId = buildChatId(me, other)
            val chatDoc = db.collection(COLLECTION_CHATS).document(chatId)
            val existingChat = chatDoc.get().await()
            if (!existingChat.exists()) {
                chatDoc.set(
                    mapOf(
                        "participants" to listOf(me, other).sorted(),
                        "lastMessage" to "",
                        "lastMessageType" to ChatMessage.TYPE_TEXT,
                        "lastSenderId" to "",
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCount" to mapOf(me to 0L, other to 0L),
                    )
                ).await()
            }
        }
        Result.success(buildChatId(me, other))
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "addPrivateContact timed out", e)
        Result.failure(Exception("Délai dépassé : impossible d'ajouter le contact."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "addPrivateContact failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    fun observeMyContacts(myUrtin: String): Flow<List<PrivateContact>> {
        val me = sanitizeUrtinNumber(myUrtin)
        return db.collection(COLLECTION_USERS)
            .document(me)
            .collection(SUBCOLLECTION_CONTACTS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PrivateContact::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.displayName.lowercase() }
            }
    }

    fun observeMyChats(myUrtin: String): Flow<List<PrivateChat>> {
        val me = sanitizeUrtinNumber(myUrtin)
        return db.collection(COLLECTION_CHATS)
            .whereArrayContains("participants", me)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PrivateChat::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
            }
    }

    fun observeChatMessages(chatId: String): Flow<List<ChatMessage>> =
        db.collection(COLLECTION_CHATS)
            .document(chatId)
            .collection(SUBCOLLECTION_MESSAGES)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChatMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun ensurePeerInMyContacts(myUrtin: String, peerUrtin: String) {
        try {
            withTimeoutOrNull(SILENT_TIMEOUT_MS) {
                val me = sanitizeUrtinNumber(myUrtin)
                val other = sanitizeUrtinNumber(peerUrtin)
                if (me.isBlank() || other.isBlank() || me == other) return@withTimeoutOrNull
                val ref = db.collection(COLLECTION_USERS).document(me)
                    .collection(SUBCOLLECTION_CONTACTS).document(other)
                if (!ref.get().await().exists()) {
                    val peerSnap = db.collection(COLLECTION_USERS).document(other).get().await()
                    val peerUser = peerSnap.toObject(UrtinUser::class.java)
                    if (peerUser != null) {
                        addPrivateContact(me, peerUser)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ensurePeerInMyContacts failed: ${e.message}")
        }
    }

    suspend fun sendPrivateTextMessage(
        myUrtin: String,
        myName: String,
        peerUrtin: String,
        text: String,
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.success(Unit)
        return sendPrivateMessageInternal(
            myUrtin = myUrtin,
            myName = myName,
            peerUrtin = peerUrtin,
            text = cleanText,
            type = ChatMessage.TYPE_TEXT,
            voiceBase64 = "",
            voiceDurationSec = 0L,
            previewText = cleanText,
        )
    }

    suspend fun sendPrivateVoiceMessage(
        myUrtin: String,
        myName: String,
        peerUrtin: String,
        voiceBase64: String,
        durationSec: Long,
    ): Result<Unit> = sendPrivateMessageInternal(
        myUrtin = myUrtin,
        myName = myName,
        peerUrtin = peerUrtin,
        text = "",
        type = ChatMessage.TYPE_VOICE,
        voiceBase64 = voiceBase64,
        voiceDurationSec = durationSec,
        previewText = "🎤 Message vocal (${formatDuration(durationSec)})",
    )

    private suspend fun sendPrivateMessageInternal(
        myUrtin: String,
        myName: String,
        peerUrtin: String,
        text: String,
        type: String,
        voiceBase64: String,
        voiceDurationSec: Long,
        previewText: String,
    ): Result<Unit> = try {
        val me = sanitizeUrtinNumber(myUrtin)
        val other = sanitizeUrtinNumber(peerUrtin)
        val chatId = buildChatId(me, other)
        val chatRef = db.collection(COLLECTION_CHATS).document(chatId)
        val msgRef = chatRef.collection(SUBCOLLECTION_MESSAGES).document()

        val msgPayload = mapOf(
            "senderId" to me,
            "senderName" to myName.trim().ifBlank { me },
            "text" to text,
            "type" to type,
            "voiceBase64" to voiceBase64,
            "voiceDurationSec" to voiceDurationSec,
            "readBy" to listOf(me),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        val chatUpdate = mapOf(
            "participants" to listOf(me, other).sorted(),
            "lastMessage" to previewText,
            "lastMessageType" to type,
            "lastSenderId" to me,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "unreadCount.$other" to FieldValue.increment(1),
        )
        withTimeout(WRITE_TIMEOUT_MS) {
            // Ensure chat document exists before dot-path increment
            val snap = chatRef.get().await()
            val batch = db.batch()
            if (!snap.exists()) {
                batch.set(
                    chatRef,
                    mapOf(
                        "participants" to listOf(me, other).sorted(),
                        "lastMessage" to previewText,
                        "lastMessageType" to type,
                        "lastSenderId" to me,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "unreadCount" to mapOf(me to 0L, other to 1L),
                    )
                )
            } else {
                batch.update(chatRef, chatUpdate)
            }
            batch.set(msgRef, msgPayload)
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "sendPrivateMessage timed out", e)
        Result.failure(Exception("Délai dépassé : message non confirmé."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "sendPrivateMessage failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun markChatMessagesRead(
        chatId: String,
        myUrtin: String,
        unreadMessages: List<ChatMessage>,
    ) {
        val me = sanitizeUrtinNumber(myUrtin)
        if (me.isBlank() || chatId.isBlank()) return
        try {
            val chatRef = db.collection(COLLECTION_CHATS).document(chatId)
            val batch = db.batch()
            unreadMessages.forEach { msg ->
                if (msg.messageId.isNotBlank() && msg.senderId != me && !msg.readBy.contains(me)) {
                    batch.update(
                        chatRef.collection(SUBCOLLECTION_MESSAGES).document(msg.messageId),
                        "readBy",
                        FieldValue.arrayUnion(me)
                    )
                }
            }
            withTimeoutOrNull(SILENT_TIMEOUT_MS) {
                batch.update(chatRef, "unreadCount.$me", 0L)
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "markChatMessagesRead failed: ${e.message}")
        }
    }

    // --- GROUPES ---

    fun observeAllGroups(): Flow<List<UrtinGroup>> =
        db.collection(COLLECTION_GROUPS)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    UrtinGroup::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.lastMessageAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            }

    fun observeGroup(groupId: String): Flow<UrtinGroup?> =
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UrtinGroup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }

    suspend fun createGroup(
        name: String,
        photoBase64: String,
        privateCode: String,
        adminUrtin: String,
        selectedMemberUrtins: List<String>,
    ): Result<String> = try {
        val admin = sanitizeUrtinNumber(adminUrtin)
        val cleanName = name.trim()
        val cleanCode = privateCode.trim()
        require(cleanName.isNotEmpty()) { "Le nom du groupe est requis" }
        require(cleanCode.isNotEmpty()) { "Le code privé est requis" }

        val members = (selectedMemberUrtins.map { sanitizeUrtinNumber(it) } + admin)
            .filter { it.isNotBlank() }
            .distinct()

        val docRef = db.collection(COLLECTION_GROUPS).document()
        val payload = mapOf(
            "name" to cleanName,
            "photoBase64" to photoBase64,
            "privateCode" to cleanCode,
            "adminId" to admin,
            "memberIds" to members,
            "lastMessage" to "Groupe créé",
            "lastSenderName" to "",
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
        )
        withTimeout(WRITE_TIMEOUT_MS) {
            docRef.set(payload).await()
        }
        Result.success(docRef.id)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "createGroup timed out", e)
        Result.failure(Exception("Délai dépassé : impossible de créer le groupe."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "createGroup failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun joinGroupWithCode(
        groupId: String,
        myUrtin: String,
        enteredCode: String,
    ): Result<Boolean> = try {
        val me = sanitizeUrtinNumber(myUrtin)
        val docRef = db.collection(COLLECTION_GROUPS).document(groupId)
        val granted = withTimeout(WRITE_TIMEOUT_MS) {
            val snap = docRef.get().await()
            val group = snap.toObject(UrtinGroup::class.java)
                ?: throw IllegalStateException("Groupe introuvable")
            if (group.privateCode.trim() == enteredCode.trim()) {
                docRef.update("memberIds", FieldValue.arrayUnion(me)).await()
                true
            } else {
                false
            }
        }
        Result.success(granted)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "joinGroupWithCode timed out", e)
        Result.failure(Exception("Délai dépassé : impossible de vérifier le code privé."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "joinGroupWithCode failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun addMemberToGroup(groupId: String, urtinNumber: String): Result<Unit> = try {
        val clean = sanitizeUrtinNumber(urtinNumber)
        withTimeout(WRITE_TIMEOUT_MS) {
            db.collection(COLLECTION_GROUPS).document(groupId)
                .update("memberIds", FieldValue.arrayUnion(clean))
                .await()
        }
        Result.success(Unit)
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Délai dépassé."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "addMemberToGroup failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun removeMemberFromGroup(groupId: String, urtinNumber: String): Result<Unit> = try {
        val clean = sanitizeUrtinNumber(urtinNumber)
        withTimeout(WRITE_TIMEOUT_MS) {
            db.collection(COLLECTION_GROUPS).document(groupId)
                .update("memberIds", FieldValue.arrayRemove(clean))
                .await()
        }
        Result.success(Unit)
    } catch (e: TimeoutCancellationException) {
        Result.failure(Exception("Délai dépassé."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "removeMemberFromGroup failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    fun observeGroupMessages(groupId: String): Flow<List<ChatMessage>> =
        db.collection(COLLECTION_GROUPS)
            .document(groupId)
            .collection(SUBCOLLECTION_MESSAGES)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChatMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun sendGroupTextMessage(
        groupId: String,
        myUrtin: String,
        myName: String,
        text: String,
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return Result.success(Unit)
        return sendGroupMessageInternal(
            groupId = groupId,
            myUrtin = myUrtin,
            myName = myName,
            text = cleanText,
            type = ChatMessage.TYPE_TEXT,
            voiceBase64 = "",
            voiceDurationSec = 0L,
            previewText = cleanText,
        )
    }

    suspend fun sendGroupVoiceMessage(
        groupId: String,
        myUrtin: String,
        myName: String,
        voiceBase64: String,
        durationSec: Long,
    ): Result<Unit> = sendGroupMessageInternal(
        groupId = groupId,
        myUrtin = myUrtin,
        myName = myName,
        text = "",
        type = ChatMessage.TYPE_VOICE,
        voiceBase64 = voiceBase64,
        voiceDurationSec = durationSec,
        previewText = "🎤 Message vocal (${formatDuration(durationSec)})",
    )

    private suspend fun sendGroupMessageInternal(
        groupId: String,
        myUrtin: String,
        myName: String,
        text: String,
        type: String,
        voiceBase64: String,
        voiceDurationSec: Long,
        previewText: String,
    ): Result<Unit> = try {
        val me = sanitizeUrtinNumber(myUrtin)
        val groupRef = db.collection(COLLECTION_GROUPS).document(groupId)
        val msgRef = groupRef.collection(SUBCOLLECTION_MESSAGES).document()
        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "senderId" to me,
                "senderName" to myName.trim().ifBlank { me },
                "text" to text,
                "type" to type,
                "voiceBase64" to voiceBase64,
                "voiceDurationSec" to voiceDurationSec,
                "readBy" to listOf(me),
                "createdAt" to FieldValue.serverTimestamp(),
            )
        )
        batch.update(
            groupRef,
            mapOf(
                "lastMessage" to previewText,
                "lastSenderName" to myName.trim().ifBlank { me },
                "lastMessageAt" to FieldValue.serverTimestamp(),
            )
        )
        withTimeout(WRITE_TIMEOUT_MS) {
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "sendGroupMessage timed out", e)
        Result.failure(Exception("Délai dépassé : message de groupe non confirmé."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "sendGroupMessage failed", e)
        Result.failure(Exception(formatFirestoreError(e)))
    }

    suspend fun markGroupMessagesRead(
        groupId: String,
        myUrtin: String,
        unreadMessages: List<ChatMessage>,
    ) {
        val me = sanitizeUrtinNumber(myUrtin)
        if (me.isBlank() || groupId.isBlank()) return
        try {
            val batch = db.batch()
            var hasUpdates = false
            unreadMessages.forEach { msg ->
                if (msg.messageId.isNotBlank() && msg.senderId != me && !msg.readBy.contains(me)) {
                    batch.update(
                        db.collection(COLLECTION_GROUPS)
                            .document(groupId)
                            .collection(SUBCOLLECTION_MESSAGES)
                            .document(msg.messageId),
                        "readBy",
                        FieldValue.arrayUnion(me)
                    )
                    hasUpdates = true
                }
            }
            if (hasUpdates) {
                withTimeoutOrNull(SILENT_TIMEOUT_MS) {
                    batch.commit().await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "markGroupMessagesRead failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "UrtinRepo"
        private const val WRITE_TIMEOUT_MS = 8_000L
        private const val READ_TIMEOUT_MS = 6_000L
        private const val SILENT_TIMEOUT_MS = 5_000L

        const val COLLECTION_USERS = "users"
        const val SUBCOLLECTION_CONTACTS = "contacts"
        const val COLLECTION_CHATS = "chats"
        const val COLLECTION_GROUPS = "groups"
        const val SUBCOLLECTION_MESSAGES = "messages"

        fun sanitizeUrtinNumber(raw: String): String =
            raw.trim().replace(" ", "").uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }

        fun buildChatId(a: String, b: String): String =
            listOf(sanitizeUrtinNumber(a), sanitizeUrtinNumber(b)).sorted().joinToString("__")

        fun formatDuration(seconds: Long): String {
            val mins = seconds / 60
            val secs = seconds % 60
            return "%d:%02d".format(mins, secs)
        }

        private fun formatFirestoreError(error: Exception): String {
            if (error is FirebaseFirestoreException) {
                return when (error.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "Accès refusé par Firebase (urtin-messager-2026). Vérifiez les règles Firestore et que l'API Cloud Firestore est activée."
                    FirebaseFirestoreException.Code.NOT_FOUND ->
                        "La base de données Firestore (default) n'est pas encore créée dans urtin-messager-2026."
                    FirebaseFirestoreException.Code.UNAVAILABLE ->
                        "Serveur Firebase inaccessible. Vérifiez votre connexion Internet."
                    FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                        "Délai dépassé auprès de Firebase. Réessayez."
                    else -> error.localizedMessage ?: "Erreur Firebase (${error.code.name})."
                }
            }
            return error.localizedMessage ?: "Erreur réseau ou Firebase."
        }

        private fun resolveUrtinFirestore(context: Context): FirebaseFirestore {
            val app = FirebaseApp.getApps(context).firstOrNull {
                it.name == UrtinApplication.URTIN_FIREBASE_APP_NAME
            } ?: run {
                val options = FirebaseOptions.Builder()
                    .setApiKey(context.getString(R.string.urtin_firebase_api_key))
                    .setApplicationId(context.getString(R.string.urtin_firebase_app_id))
                    .setProjectId(context.getString(R.string.urtin_firebase_project_id))
                    .setStorageBucket(context.getString(R.string.urtin_firebase_storage_bucket))
                    .setGcmSenderId(context.getString(R.string.urtin_firebase_messaging_sender_id))
                    .build()
                FirebaseApp.initializeApp(context, options, UrtinApplication.URTIN_FIREBASE_APP_NAME)
            }
            return FirebaseFirestore.getInstance(app)
        }
    }
}
