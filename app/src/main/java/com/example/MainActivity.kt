package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.UrtinAvatar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AddContactScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateGroupScreen
import com.example.ui.screens.EveryoneScreen
import com.example.ui.screens.GroupChatScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.PrivateChatsScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.theme.UrtinLightBlueText
import com.example.ui.theme.UrtinPaleBlue
import com.example.ui.theme.UrtinSkyBlue
import com.example.ui.theme.UrtinSoftBlueContainer
import com.example.ui.theme.UrtinSoftBlueText
import com.example.ui.theme.UrtinTheme
import com.example.ui.theme.UrtinWhite
import com.example.viewmodel.UrtinViewModel

private const val ROUTE_HOME = "home"
private const val ROUTE_ADD_CONTACT = "add_contact"
private const val ROUTE_CREATE_GROUP = "create_group"
private const val ROUTE_CHAT = "chat/{chatId}/{peerUrtin}"
private const val ROUTE_GROUP_CHAT = "group_chat/{groupId}"

private data class HomeTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val HomeTabs = listOf(
    HomeTab(R.string.tab_everyone, Icons.Rounded.Public, Icons.Outlined.Public, "tab_everyone"),
    HomeTab(R.string.tab_private, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline, "tab_private"),
    HomeTab(R.string.tab_groups, Icons.Rounded.Groups, Icons.Outlined.Groups, "tab_groups"),
    HomeTab(R.string.tab_about, Icons.Rounded.Info, Icons.Outlined.Info, "tab_about"),
)

class MainActivity : ComponentActivity() {
    private lateinit var urtinViewModel: UrtinViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.White.toArgb(), Color.White.toArgb()),
        )
        super.onCreate(savedInstanceState)

        urtinViewModel = ViewModelProvider(this)[UrtinViewModel::class.java]

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> urtinViewModel.setPresenceOnline(true)
                    Lifecycle.Event.ON_STOP -> urtinViewModel.setPresenceOnline(false)
                    else -> Unit
                }
            }
        )

        setContent {
            UrtinTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = UrtinWhite,
                ) {
                    UrtinAppRoot(viewModel = urtinViewModel)
                }
            }
        }
    }
}

@Composable
fun UrtinAppRoot(viewModel: UrtinViewModel = viewModel()) {
    val sessionLoaded by viewModel.sessionLoaded.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val isRegistering by viewModel.isRegistering.collectAsStateWithLifecycle()
    val registerError by viewModel.registerError.collectAsStateWithLifecycle()

    if (!sessionLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(UrtinWhite),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = UrtinSkyBlue)
        }
        return
    }

    if (!session.registered || session.urtinNumber.isBlank()) {
        RegistrationScreen(
            isRegistering = isRegistering,
            errorMessage = registerError,
            onClearError = { viewModel.clearRegisterError() },
            onRegister = { nom, prenom, number, photo ->
                viewModel.registerUser(nom, prenom, number, photo)
            },
        )
    } else {
        UrtinMainNavGraph(viewModel = viewModel)
    }
}

@Composable
private fun UrtinMainNavGraph(viewModel: UrtinViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()

    val session by viewModel.session.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val usersError by viewModel.usersError.collectAsStateWithLifecycle()
    val myContacts by viewModel.myContacts.collectAsStateWithLifecycle()
    val myChats by viewModel.myChats.collectAsStateWithLifecycle()
    val allGroups by viewModel.allGroups.collectAsStateWithLifecycle()
    val addContactCheck by viewModel.addContactCheck.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Request notification permission politely on Android 13+ once registered
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(session.urtinNumber) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val totalUnread = remember(myChats, session.urtinNumber) {
        myChats.sumOf { it.unreadCount[session.urtinNumber] ?: 0L }.toInt()
    }

    val navigateToChat: (String, String) -> Unit = { chatId, peerUrtin ->
        val encodedChat = Uri.encode(chatId)
        val encodedPeer = Uri.encode(peerUrtin)
        navController.navigate("chat/$encodedChat/$encodedPeer")
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME,
        modifier = Modifier.background(UrtinWhite),
    ) {
        composable(ROUTE_HOME) {
            Scaffold(
                containerColor = UrtinWhite,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Surface(
                        color = UrtinWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .border(width = 1.dp, color = UrtinSoftBlueContainer),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = UrtinSkyBlue,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(HomeTabs[selectedTab].titleRes),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = UrtinLightBlueText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = session.urtinNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = UrtinSoftBlueText,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                UrtinAvatar(
                                    photoBase64 = session.photoBase64,
                                    fallbackText = session.fullName,
                                    size = 38.dp,
                                    showOnlineDot = true,
                                    online = true,
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = UrtinWhite,
                        contentColor = UrtinSkyBlue,
                        tonalElevation = 0.dp,
                        modifier = Modifier.border(width = 1.dp, color = UrtinSoftBlueContainer),
                    ) {
                        HomeTabs.forEachIndexed { index, tab ->
                            val isSelected = selectedTab == index
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    val iconVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon
                                    if (index == 1 && totalUnread > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = UrtinSkyBlue, contentColor = UrtinWhite) {
                                                    Text(if (totalUnread > 99) "99+" else totalUnread.toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVector, contentDescription = stringResource(tab.titleRes))
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = stringResource(tab.titleRes))
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.titleRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = UrtinSkyBlue,
                                    selectedTextColor = UrtinSkyBlue,
                                    unselectedIconColor = UrtinPaleBlue,
                                    unselectedTextColor = UrtinPaleBlue,
                                    indicatorColor = UrtinSoftBlueContainer,
                                ),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UrtinWhite)
                        .padding(innerPadding),
                ) {
                    when (selectedTab) {
                        0 -> EveryoneScreen(
                            myUrtinNumber = session.urtinNumber,
                            users = allUsers,
                            errorMessage = usersError,
                            onUserClick = { user ->
                                viewModel.openUserAsPrivateContact(
                                    targetUser = user,
                                    onReady = { chatId, peerUrtin ->
                                        selectedTab = 1
                                        navigateToChat(chatId, peerUrtin)
                                    }
                                )
                            },
                        )

                        1 -> PrivateChatsScreen(
                            myUrtinNumber = session.urtinNumber,
                            contacts = myContacts,
                            chats = myChats,
                            allUsers = allUsers,
                            onOpenChat = { chatId, peerUrtin ->
                                navigateToChat(chatId, peerUrtin)
                            },
                            onAddContactClick = {
                                navController.navigate(ROUTE_ADD_CONTACT)
                            },
                        )

                        2 -> GroupsScreen(
                            myUrtinNumber = session.urtinNumber,
                            groups = allGroups,
                            onCreateGroupClick = {
                                navController.navigate(ROUTE_CREATE_GROUP)
                            },
                            onEnterGroup = { groupId ->
                                navController.navigate("group_chat/${Uri.encode(groupId)}")
                            },
                            onVerifyCodeAndJoin = { groupId, code, onResult ->
                                viewModel.joinGroupWithCode(groupId, code, onResult)
                            },
                        )

                        3 -> AboutScreen(session = session)
                    }
                }
            }
        }

        composable(ROUTE_ADD_CONTACT) {
            AddContactScreen(
                checkState = addContactCheck,
                onNumberTyping = { viewModel.checkUrtinNumberLive(it) },
                onResetCheck = { viewModel.resetAddContactCheck() },
                onBack = { navController.popBackStack() },
                onConfirmAdd = { targetUser, customName ->
                    viewModel.openUserAsPrivateContact(
                        targetUser = targetUser,
                        customName = customName,
                        onReady = { chatId, peerUrtin ->
                            selectedTab = 1
                            navController.popBackStack()
                            navigateToChat(chatId, peerUrtin)
                        }
                    )
                },
            )
        }

        composable(ROUTE_CREATE_GROUP) {
            CreateGroupScreen(
                myUrtinNumber = session.urtinNumber,
                allUsers = allUsers,
                onBack = { navController.popBackStack() },
                onCreateGroup = { name, photo, code, members, onDone ->
                    viewModel.createGroup(
                        name = name,
                        photoBase64 = photo,
                        privateCode = code,
                        selectedMemberUrtins = members,
                        onSuccess = { groupId ->
                            onDone(null)
                            selectedTab = 2
                            navController.popBackStack()
                            navController.navigate("group_chat/${Uri.encode(groupId)}")
                        },
                        onError = { err -> onDone(err) },
                    )
                },
            )
        }

        composable(
            route = ROUTE_CHAT,
            arguments = listOf(
                navArgument("chatId") { type = NavType.StringType },
                navArgument("peerUrtin") { type = NavType.StringType },
            ),
        ) { entry ->
            val chatId = Uri.decode(entry.arguments?.getString("chatId").orEmpty())
            val peerUrtin = Uri.decode(entry.arguments?.getString("peerUrtin").orEmpty())
            val peerUser = allUsers.firstOrNull { it.effectiveNumber == peerUrtin }
            val peerContact = myContacts.firstOrNull { it.effectiveNumber == peerUrtin }
            val messagesFlow = remember(chatId) { viewModel.observeChatMessages(chatId) }

            ChatScreen(
                chatId = chatId,
                peerUrtin = peerUrtin,
                myUrtinNumber = session.urtinNumber,
                peerUser = peerUser,
                peerContact = peerContact,
                messagesFlow = messagesFlow,
                onActiveChanged = { active ->
                    viewModel.activeChatId = if (active) chatId else null
                },
                onSendText = { text -> viewModel.sendPrivateText(peerUrtin, text) },
                onSendVoice = { base64, duration -> viewModel.sendPrivateVoice(peerUrtin, base64, duration) },
                onMarkRead = { msgs -> viewModel.markChatRead(chatId, msgs) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = ROUTE_GROUP_CHAT,
            arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
        ) { entry ->
            val groupId = Uri.decode(entry.arguments?.getString("groupId").orEmpty())
            val groupFlow = remember(groupId) { viewModel.observeGroup(groupId) }
            val messagesFlow = remember(groupId) { viewModel.observeGroupMessages(groupId) }

            GroupChatScreen(
                groupId = groupId,
                myUrtinNumber = session.urtinNumber,
                allUsers = allUsers,
                groupFlow = groupFlow,
                messagesFlow = messagesFlow,
                onActiveChanged = { active ->
                    viewModel.activeGroupId = if (active) groupId else null
                },
                onSendText = { text -> viewModel.sendGroupText(groupId, text) },
                onSendVoice = { base64, duration -> viewModel.sendGroupVoice(groupId, base64, duration) },
                onMarkRead = { msgs -> viewModel.markGroupRead(groupId, msgs) },
                onAddMember = { member -> viewModel.addMemberToGroup(groupId, member) },
                onRemoveMember = { member -> viewModel.removeMemberFromGroup(groupId, member) },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
