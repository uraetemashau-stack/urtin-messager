package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.LocalUserSession
import com.example.data.PrivateChat
import com.example.data.PrivateContact
import com.example.data.SessionStore
import com.example.data.UrtinGroup
import com.example.data.UrtinRepository
import com.example.data.UrtinUser
import com.example.util.UrtinNotificationHelper
import com.onesignal.OneSignal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class AddContactCheckState(
    val isChecking: Boolean = false,
    val checkedNumber: String = "",
    val foundUser: UrtinUser? = null,
    val status: CheckStatus = CheckStatus.IDLE,
) {
    enum class CheckStatus {
        IDLE, CHECKING, VALID, INVALID, SELF, ERROR
    }
}

class UrtinViewModel @JvmOverloads constructor(
    application: Application,
) : AndroidViewModel(application) {

    private val sessionStore = SessionStore(application.applicationContext)
    private val repository = UrtinRepository(application.applicationContext)

    private val _sessionLoaded = MutableStateFlow(false)
    val sessionLoaded: StateFlow<Boolean> = _sessionLoaded.asStateFlow()

    private val _session = MutableStateFlow(LocalUserSession())
    val session: StateFlow<LocalUserSession> = _session.asStateFlow()

    private val _allUsers = MutableStateFlow<List<UrtinUser>>(emptyList())
    val allUsers: StateFlow<List<UrtinUser>> = _allUsers.asStateFlow()

    private val _usersError = MutableStateFlow<String?>(null)
    val usersError: StateFlow<String?> = _usersError.asStateFlow()

    private val _myContacts = MutableStateFlow<List<PrivateContact>>(emptyList())
    val myContacts: StateFlow<List<PrivateContact>> = _myContacts.asStateFlow()

    private val _myChats = MutableStateFlow<List<PrivateChat>>(emptyList())
    val myChats: StateFlow<List<PrivateChat>> = _myChats.asStateFlow()

    private val _allGroups = MutableStateFlow<List<UrtinGroup>>(emptyList())
    val allGroups: StateFlow<List<UrtinGroup>> = _allGroups.asStateFlow()

    private val _addContactCheck = MutableStateFlow(AddContactCheckState())
    val addContactCheck: StateFlow<AddContactCheckState> = _addContactCheck.asStateFlow()

    private val _isRegistering = MutableStateFlow(false)
    val isRegistering: StateFlow<Boolean> = _isRegistering.asStateFlow()

    private val _registerError = MutableStateFlow<String?>(null)
    val registerError: StateFlow<String?> = _registerError.asStateFlow()

    private var listenersStartedFor: String? = null
    private var usersJob: Job? = null
    private var contactsJob: Job? = null
    private var chatsJob: Job? = null
    private var groupsJob: Job? = null
    private var checkNumberJob: Job? = null

    // Track last seen message timestamps so we only notify on NEW incoming messages
    private val lastChatTimestamps = mutableMapOf<String, Long>()
    private var initialChatsLoaded = false
    private val lastGroupTimestamps = mutableMapOf<String, Long>()
    private var initialGroupsLoaded = false

    // Currently open chat/group so we don't pop notifications for the active conversation
    var activeChatId: String? = null
    var activeGroupId: String? = null

    init {
        viewModelScope.launch {
            sessionStore.sessionFlow.collectLatest { loaded ->
                _session.value = loaded
                _sessionLoaded.value = true
                if (loaded.registered && loaded.urtinNumber.isNotBlank()) {
                    onAuthenticatedSessionReady(loaded.urtinNumber)
                }
            }
        }
    }

    private fun onAuthenticatedSessionReady(urtinNumber: String) {
        if (listenersStartedFor == urtinNumber) return
        listenersStartedFor = urtinNumber

        try {
            OneSignal.login(urtinNumber)
        } catch (e: Exception) {
            Log.w(TAG, "OneSignal.login warning: ${e.message}")
        }

        viewModelScope.launch {
            repository.setOnlineStatus(urtinNumber, true)
        }

        startRealtimeObservers(urtinNumber)
    }

    private fun startRealtimeObservers(myUrtin: String) {
        usersJob?.cancel()
        contactsJob?.cancel()
        chatsJob?.cancel()
        groupsJob?.cancel()
        initialChatsLoaded = false
        initialGroupsLoaded = false
        lastChatTimestamps.clear()
        lastGroupTimestamps.clear()

        usersJob = viewModelScope.launch {
            repository.observeAllUsers()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.e(TAG, "observeAllUsers error", e)
                    _usersError.value = "Erreur Firestore : ${e.localizedMessage ?: "vérifiez la connexion ou les règles"}"
                }
                .collect { users ->
                    _usersError.value = null
                    _allUsers.value = users
                }
        }

        contactsJob = viewModelScope.launch {
            repository.observeMyContacts(myUrtin)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.e(TAG, "observeMyContacts error", e)
                }
                .collect { contacts ->
                    _myContacts.value = contacts
                }
        }

        chatsJob = viewModelScope.launch {
            repository.observeMyChats(myUrtin)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.e(TAG, "observeMyChats error", e)
                }
                .collect { chats ->
                    handleIncomingChatNotifications(myUrtin, chats)
                    _myChats.value = chats
                }
        }

        groupsJob = viewModelScope.launch {
            repository.observeAllGroups()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.e(TAG, "observeAllGroups error", e)
                }
                .collect { groups ->
                    handleIncomingGroupNotifications(myUrtin, groups)
                    _allGroups.value = groups
                }
        }
    }

    private fun handleIncomingChatNotifications(myUrtin: String, chats: List<PrivateChat>) {
        if (!initialChatsLoaded) {
            chats.forEach { chat ->
                lastChatTimestamps[chat.chatId] = chat.lastMessageAt?.toDate()?.time ?: 0L
            }
            initialChatsLoaded = true
            return
        }
        chats.forEach { chat ->
            val ts = chat.lastMessageAt?.toDate()?.time ?: 0L
            val prev = lastChatTimestamps[chat.chatId] ?: 0L
            lastChatTimestamps[chat.chatId] = ts
            if (ts > prev && chat.lastSenderId.isNotBlank() && chat.lastSenderId != myUrtin && chat.lastMessage.isNotBlank()) {
                // Ensure sender shows up in private discussions automatically
                viewModelScope.launch {
                    repository.ensurePeerInMyContacts(myUrtin, chat.lastSenderId)
                }
                if (activeChatId != chat.chatId) {
                    val senderUser = _allUsers.value.firstOrNull { it.effectiveNumber == chat.lastSenderId }
                    val senderName = senderUser?.fullName ?: chat.lastSenderId
                    UrtinNotificationHelper.showMessageNotification(
                        context = getApplication(),
                        notificationId = chat.chatId.hashCode(),
                        title = senderName,
                        body = chat.lastMessage,
                    )
                }
            }
        }
    }

    private fun handleIncomingGroupNotifications(myUrtin: String, groups: List<UrtinGroup>) {
        if (!initialGroupsLoaded) {
            groups.forEach { group ->
                lastGroupTimestamps[group.groupId] = group.lastMessageAt?.toDate()?.time ?: 0L
            }
            initialGroupsLoaded = true
            return
        }
        groups.forEach { group ->
            val ts = group.lastMessageAt?.toDate()?.time ?: 0L
            val prev = lastGroupTimestamps[group.groupId] ?: 0L
            lastGroupTimestamps[group.groupId] = ts
            val isMember = group.memberIds.contains(myUrtin)
            val fromMe = group.lastSenderName == _session.value.fullName
            if (isMember && ts > prev && !fromMe && group.lastSenderName.isNotBlank() && activeGroupId != group.groupId) {
                UrtinNotificationHelper.showMessageNotification(
                    context = getApplication(),
                    notificationId = group.groupId.hashCode(),
                    title = group.name,
                    body = "${group.lastSenderName} : ${group.lastMessage}",
                )
            }
        }
    }

    fun setPresenceOnline(online: Boolean) {
        val number = _session.value.urtinNumber
        if (_session.value.registered && number.isNotBlank()) {
            viewModelScope.launch {
                repository.setOnlineStatus(number, online)
            }
        }
    }

    fun registerUser(
        nom: String,
        prenom: String,
        rawUrtinNumber: String,
        photoBase64: String,
    ) {
        val cleanNom = nom.trim()
        val cleanPrenom = prenom.trim()
        val cleanNumber = UrtinRepository.sanitizeUrtinNumber(rawUrtinNumber)

        if (cleanNom.isEmpty() || cleanPrenom.isEmpty() || cleanNumber.isEmpty()) {
            _registerError.value = "Veuillez remplir le nom, le prénom et le numéro URTIN."
            return
        }
        if (cleanNumber.length < 3) {
            _registerError.value = "Le numéro URTIN doit contenir au moins 3 caractères."
            return
        }

        _isRegistering.value = true
        _registerError.value = null
        viewModelScope.launch {
            try {
                val result = repository.registerUser(
                    urtinNumber = cleanNumber,
                    nom = cleanNom,
                    prenom = cleanPrenom,
                    photoBase64 = photoBase64,
                )
                result.onSuccess {
                    sessionStore.saveSession(
                        urtinNumber = cleanNumber,
                        nom = cleanNom,
                        prenom = cleanPrenom,
                        photoBase64 = photoBase64,
                    )
                }.onFailure { err ->
                    _registerError.value = err.message ?: "Impossible d'enregistrer sur Firebase."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _registerError.value = e.localizedMessage ?: "Erreur inattendue lors de l'enregistrement."
            } finally {
                _isRegistering.value = false
            }
        }
    }

    fun clearRegisterError() {
        _registerError.value = null
    }

    // --- Real-time check while typing in Add Contact screen ---
    fun checkUrtinNumberLive(rawInput: String) {
        checkNumberJob?.cancel()
        val clean = UrtinRepository.sanitizeUrtinNumber(rawInput)
        if (clean.isEmpty()) {
            _addContactCheck.value = AddContactCheckState()
            return
        }
        if (clean == _session.value.urtinNumber) {
            _addContactCheck.value = AddContactCheckState(
                isChecking = false,
                checkedNumber = clean,
                foundUser = null,
                status = AddContactCheckState.CheckStatus.SELF,
            )
            return
        }

        _addContactCheck.value = AddContactCheckState(
            isChecking = true,
            checkedNumber = clean,
            status = AddContactCheckState.CheckStatus.CHECKING,
        )

        checkNumberJob = viewModelScope.launch {
            // Instant Firestore lookup during typing
            val result = repository.findUserByUrtinNumber(clean)
            result.onSuccess { found ->
                if (found != null) {
                    _addContactCheck.value = AddContactCheckState(
                        isChecking = false,
                        checkedNumber = clean,
                        foundUser = found,
                        status = AddContactCheckState.CheckStatus.VALID,
                    )
                } else {
                    _addContactCheck.value = AddContactCheckState(
                        isChecking = false,
                        checkedNumber = clean,
                        foundUser = null,
                        status = AddContactCheckState.CheckStatus.INVALID,
                    )
                }
            }.onFailure {
                _addContactCheck.value = AddContactCheckState(
                    isChecking = false,
                    checkedNumber = clean,
                    foundUser = null,
                    status = AddContactCheckState.CheckStatus.ERROR,
                )
            }
        }
    }

    fun resetAddContactCheck() {
        checkNumberJob?.cancel()
        _addContactCheck.value = AddContactCheckState()
    }

    fun openUserAsPrivateContact(
        targetUser: UrtinUser,
        customName: String = "",
        onReady: (chatId: String, peerUrtin: String) -> Unit,
        onError: (String) -> Unit = {},
    ) {
        val me = _session.value.urtinNumber
        if (me.isBlank()) return
        viewModelScope.launch {
            val result = repository.addPrivateContact(
                myUrtin = me,
                targetUser = targetUser,
                customName = customName,
            )
            result.onSuccess { chatId ->
                onReady(chatId, targetUser.effectiveNumber)
            }.onFailure { e ->
                onError(e.localizedMessage ?: "Erreur lors de l'ajout du contact")
            }
        }
    }

    fun observeChatMessages(chatId: String) = repository.observeChatMessages(chatId)

    fun sendPrivateText(peerUrtin: String, text: String) {
        val s = _session.value
        if (s.urtinNumber.isBlank()) return
        viewModelScope.launch {
            repository.sendPrivateTextMessage(
                myUrtin = s.urtinNumber,
                myName = s.fullName,
                peerUrtin = peerUrtin,
                text = text,
            )
        }
    }

    fun sendPrivateVoice(peerUrtin: String, base64: String, durationSec: Long) {
        val s = _session.value
        if (s.urtinNumber.isBlank()) return
        viewModelScope.launch {
            repository.sendPrivateVoiceMessage(
                myUrtin = s.urtinNumber,
                myName = s.fullName,
                peerUrtin = peerUrtin,
                voiceBase64 = base64,
                durationSec = durationSec,
            )
        }
    }

    fun markChatRead(chatId: String, messages: List<ChatMessage>) {
        val me = _session.value.urtinNumber
        if (me.isBlank()) return
        val unread = messages.filter { it.senderId != me && !it.readBy.contains(me) }
        if (unread.isNotEmpty()) {
            viewModelScope.launch {
                repository.markChatMessagesRead(chatId, me, unread)
            }
        }
    }

    // --- Group operations ---

    fun createGroup(
        name: String,
        photoBase64: String,
        privateCode: String,
        selectedMemberUrtins: List<String>,
        onSuccess: (groupId: String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val me = _session.value.urtinNumber
        if (me.isBlank()) return
        viewModelScope.launch {
            val result = repository.createGroup(
                name = name,
                photoBase64 = photoBase64,
                privateCode = privateCode,
                adminUrtin = me,
                selectedMemberUrtins = selectedMemberUrtins,
            )
            result.onSuccess(onSuccess).onFailure {
                onError(it.localizedMessage ?: "Erreur lors de la création du groupe")
            }
        }
    }

    fun joinGroupWithCode(
        groupId: String,
        code: String,
        onResult: (granted: Boolean, error: String?) -> Unit,
    ) {
        val me = _session.value.urtinNumber
        if (me.isBlank()) return
        viewModelScope.launch {
            val result = repository.joinGroupWithCode(groupId, me, code)
            result.onSuccess { granted ->
                onResult(granted, if (granted) null else "Code privé incorrect. Accès refusé.")
            }.onFailure {
                onResult(false, it.localizedMessage ?: "Impossible de vérifier le code.")
            }
        }
    }

    fun observeGroup(groupId: String) = repository.observeGroup(groupId)
    fun observeGroupMessages(groupId: String) = repository.observeGroupMessages(groupId)

    fun sendGroupText(groupId: String, text: String) {
        val s = _session.value
        if (s.urtinNumber.isBlank()) return
        viewModelScope.launch {
            repository.sendGroupTextMessage(
                groupId = groupId,
                myUrtin = s.urtinNumber,
                myName = s.fullName,
                text = text,
            )
        }
    }

    fun sendGroupVoice(groupId: String, base64: String, durationSec: Long) {
        val s = _session.value
        if (s.urtinNumber.isBlank()) return
        viewModelScope.launch {
            repository.sendGroupVoiceMessage(
                groupId = groupId,
                myUrtin = s.urtinNumber,
                myName = s.fullName,
                voiceBase64 = base64,
                durationSec = durationSec,
            )
        }
    }

    fun markGroupRead(groupId: String, messages: List<ChatMessage>) {
        val me = _session.value.urtinNumber
        if (me.isBlank()) return
        val unread = messages.filter { it.senderId != me && !it.readBy.contains(me) }
        if (unread.isNotEmpty()) {
            viewModelScope.launch {
                repository.markGroupMessagesRead(groupId, me, unread)
            }
        }
    }

    fun addMemberToGroup(groupId: String, urtinNumber: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.addMemberToGroup(groupId, urtinNumber)
            onDone(result.isSuccess)
        }
    }

    fun removeMemberFromGroup(groupId: String, urtinNumber: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.removeMemberFromGroup(groupId, urtinNumber)
            onDone(result.isSuccess)
        }
    }

    companion object {
        private const val TAG = "UrtinVM"
    }
}
