package app.nova.chat.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.nova.chat.ChatViewModel
import app.nova.chat.data.Chat
import app.nova.chat.data.ChatMessage
import app.nova.chat.data.MessageRole
import app.nova.chat.data.Provider
import app.nova.chat.ui.components.BrandMark
import app.nova.chat.ui.components.MarkdownContent
import app.nova.chat.ui.components.ProviderBadge
import app.nova.chat.ui.components.StatusDot
import app.nova.chat.ui.components.TinyProviderLabel
import app.nova.chat.ui.components.toComposeColor
import app.nova.chat.ui.theme.NovaMint
import app.nova.chat.ui.theme.NovaViolet
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onOpenSettings: () -> Unit
) {
    val drawerState = rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val messages = viewModel.activeChat?.messages.orEmpty()
    val listState = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    var showModelSheet by remember { mutableStateOf(false) }
    var renameChat by remember { mutableStateOf<Chat?>(null) }
    var deleteChat by remember { mutableStateOf<Chat?>(null) }

    LaunchedEffect(viewModel.notice) {
        val message = viewModel.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeNotice()
    }

    val lastMessage = messages.lastOrNull()
    val shouldFollow by remember(messages.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= messages.lastIndex - 1 || messages.isEmpty()
        }
    }
    val showScrollButton by remember(messages.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            messages.isNotEmpty() && lastVisible < messages.lastIndex - 1
        }
    }

    LaunchedEffect(messages.size, lastMessage?.content?.length, lastMessage?.reasoning?.length) {
        if (messages.isNotEmpty() && shouldFollow) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.55f),
        drawerContent = {
            ChatDrawer(
                viewModel = viewModel,
                onClose = { scope.launch { drawerState.close() } },
                onNewChat = {
                    viewModel.newChat()
                    input = ""
                    scope.launch { drawerState.close() }
                    focusRequester.requestFocus()
                },
                onSelectChat = { chat ->
                    viewModel.selectChat(chat.id)
                    input = ""
                    scope.launch { drawerState.close() }
                },
                onRename = { renameChat = it },
                onDelete = { deleteChat = it },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                ChatTopBar(
                    provider = viewModel.currentProvider,
                    model = viewModel.effectiveModel,
                    onMenu = { scope.launch { if (drawerState.isClosed) drawerState.open() else drawerState.close() } },
                    onModelClick = { showModelSheet = true },
                    onNewChat = {
                        viewModel.newChat()
                        input = ""
                        focusRequester.requestFocus()
                    },
                    onSettings = onOpenSettings
                )
            },
            bottomBar = {
                ComposerBar(
                    value = input,
                    onValueChange = { input = it },
                    provider = viewModel.currentProvider,
                    model = viewModel.effectiveModel,
                    isStreaming = viewModel.isStreaming,
                    focusRequester = focusRequester,
                    onSend = {
                        val provider = viewModel.currentProvider
                        if (provider == null || !provider.isConfigured) {
                            viewModel.showNotice("أضف مفتاح API للمزوّد أولًا.")
                            onOpenSettings()
                        } else if (viewModel.effectiveModel.isBlank()) {
                            showModelSheet = true
                            viewModel.showNotice("اختر موديلًا أولًا.")
                        } else {
                            val message = input
                            input = ""
                            viewModel.sendMessage(message)
                        }
                    },
                    onStop = viewModel::stopStreaming
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (messages.isEmpty()) {
                    WelcomeContent(
                        provider = viewModel.currentProvider,
                        onSuggestion = { suggestion ->
                            input = suggestion
                            focusRequester.requestFocus()
                        },
                        onAddKey = onOpenSettings
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            MessageItem(
                                message = message,
                                isStreaming = viewModel.streamingMessageId == message.id,
                                showReasoning = viewModel.settings.showReasoning,
                                canRegenerate = !viewModel.isStreaming &&
                                    message.role == MessageRole.ASSISTANT &&
                                    message.id == messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.id,
                                onRegenerate = viewModel::regenerateLast
                            )
                        }
                    }
                }

                if (showScrollButton) {
                    FilledTonalIconButton(
                        onClick = {
                            scope.launch {
                                if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "الانتقال للأسفل")
                    }
                }
            }
        }
    }

    if (showModelSheet) {
        ModelSheet(
            viewModel = viewModel,
            onDismiss = { showModelSheet = false }
        )
    }

    renameChat?.let { chat ->
        RenameChatDialog(
            chat = chat,
            onDismiss = { renameChat = null },
            onConfirm = { title ->
                viewModel.renameChat(chat.id, title)
                renameChat = null
            }
        )
    }

    deleteChat?.let { chat ->
        AlertDialog(
            onDismissRequest = { deleteChat = null },
            title = { Text("حذف المحادثة؟") },
            text = { Text("سيتم حذف «${chat.title}» نهائيًا من هذا الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteChat(chat.id)
                    deleteChat = null
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteChat = null }) { Text("إلغاء") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatTopBar(
    provider: Provider?,
    model: String,
    onMenu: () -> Unit,
    onModelClick: () -> Unit,
    onNewChat: () -> Unit,
    onSettings: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.97f)
        ),
        navigationIcon = {
            IconButton(onClick = onMenu) {
                Icon(Icons.Outlined.Menu, contentDescription = "المحادثات")
            }
        },
        title = {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onModelClick)
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (provider != null) {
                    ProviderBadge(provider = provider, size = 30.dp)
                } else {
                    BrandMark(size = 30.dp, corner = 10.dp)
                }
                Column {
                    Text(
                        text = provider?.name ?: "Nova AI",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = model.ifBlank { "اختر موديلًا" },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 170.dp)
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        actions = {
            IconButton(onClick = onNewChat) {
                Icon(Icons.Outlined.AddComment, contentDescription = "محادثة جديدة")
            }
            IconButton(onClick = onSettings) {
                Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatDrawer(
    viewModel: ChatViewModel,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onSelectChat: (Chat) -> Unit,
    onRename: (Chat) -> Unit,
    onDelete: (Chat) -> Unit,
    onOpenSettings: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    val filtered = remember(viewModel.chats, search) {
        if (search.isBlank()) viewModel.chats else viewModel.chats.filter {
            it.title.contains(search, ignoreCase = true) ||
                it.messages.any { message -> message.content.contains(search, ignoreCase = true) }
        }
    }
    ModalDrawerSheet(
        modifier = Modifier
            .width(316.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerShape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 24.dp, bottomEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nova AI", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "محادثاتك على جهازك",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                onClick = onNewChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(Icons.Outlined.AddComment, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("محادثة جديدة", style = MaterialTheme.typography.labelLarge)
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                placeholder = { Text("ابحث في المحادثات") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(19.dp))
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (search.isBlank()) "لا توجد محادثات بعد" else "لا توجد نتائج",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    items(filtered, key = { it.id }) { chat ->
                        DrawerChatRow(
                            chat = chat,
                            selected = viewModel.activeChatId == chat.id,
                            onClick = { onSelectChat(chat) },
                            onRename = { onRename(chat) },
                            onDelete = { onDelete(chat) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    val next = if (viewModel.settings.themeMode == "dark") "light" else "dark"
                    viewModel.updateSettings(viewModel.settings.copy(themeMode = next))
                }) {
                    Icon(
                        imageVector = if (viewModel.settings.themeMode == "dark") Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = "تبديل المظهر"
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات")
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${viewModel.providers.count { it.isConfigured }} مزوّد جاهز",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DrawerChatRow(
    chat: Chat,
    selected: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = relativeDate(chat.updatedAt),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = "خيارات المحادثة",
                    modifier = Modifier.size(19.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("إعادة تسمية") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("حذف", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeContent(
    provider: Provider?,
    onSuggestion: (String) -> Unit,
    onAddKey: () -> Unit
) {
    val configured = provider?.isConfigured == true
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .padding(horizontal = 22.dp, vertical = 42.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(NovaViolet.copy(alpha = 0.20f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                BrandMark(size = 68.dp, corner = 22.dp)
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "كيف أساعدك اليوم؟",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "محادثة واحدة، وكل المزوّدين الذين تحبهم. اختر موديلك وابدأ.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))

            if (!configured) {
                Surface(
                    onClick = onAddKey,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("أضف مفتاح API للبدء", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "اختر OpenRouter أو NVIDIA أو Grok أو DeepSeek أو Gemini أو OpenAI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SuggestionCard(
                    title = "اشرح لي فكرة",
                    subtitle = "حوّل فكرتك إلى خطة واضحة",
                    icon = Icons.Outlined.AutoAwesome,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("اشرح لي فكرة مشروع ناشئ وأعطني خطة عملية للبدء.") }
                )
                SuggestionCard(
                    title = "اكتب كودًا",
                    subtitle = "مثال عملي بلغة Python",
                    icon = Icons.Outlined.Code,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("اكتب لي دالة Python لتنظيف النصوص العربية مع أمثلة.") }
                )
                SuggestionCard(
                    title = "لخّص نصًا",
                    subtitle = "أهم النقاط بسرعة",
                    icon = Icons.Outlined.Bolt,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("لخّص النص التالي في خمس نقاط واضحة: ") }
                )
                SuggestionCard(
                    title = "صياغة بريد",
                    subtitle = "نبرة مهنية ومختصرة",
                    icon = Icons.Outlined.MailOutline,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("اكتب بريدًا مهنيًا قصيرًا لتأجيل اجتماع بسبب ظرف طارئ.") }
                )
                SuggestionCard(
                    title = "ترجمة احترافية",
                    subtitle = "عربي ↔ إنجليزي",
                    icon = Icons.Outlined.Translate,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("ترجم النص التالي إلى الإنجليزية بأسلوب طبيعي: ") }
                )
                SuggestionCard(
                    title = "راجع معي",
                    subtitle = "أسئلة وأفكار أعمق",
                    icon = Icons.Outlined.Search,
                    modifier = Modifier.weight(1f),
                    onClick = { onSuggestion("اطرح عليّ أسئلة تساعدني على تجهيز خطة لمشروعي.") }
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun SuggestionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 92.dp),
        shape = RoundedCornerShape(17.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = NovaViolet, modifier = Modifier.size(21.dp))
            Spacer(Modifier.height(9.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MessageItem(
    message: ChatMessage,
    isStreaming: Boolean,
    showReasoning: Boolean,
    canRegenerate: Boolean,
    onRegenerate: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    if (message.role == MessageRole.USER) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 7.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF30295E), Color(0xFF4A3C98))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFF4F2FF)
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        BrandMark(size = 31.dp, corner = 10.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TinyProviderLabel(
                    name = message.providerName.ifBlank { "Nova AI" },
                    model = message.model.ifBlank { "AI" },
                    modifier = Modifier.weight(1f)
                )
                if (message.stopped) {
                    Text(
                        "متوقف",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (showReasoning && message.reasoning.isNotBlank() && !isStreaming) {
                ReasoningBlock(message.reasoning)
            }

            Spacer(Modifier.height(6.dp))
            if (isStreaming && message.content.isBlank() && message.reasoning.isBlank()) {
                TypingRow()
            } else {
                val contentColor = if (message.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                MarkdownContent(
                    text = message.content,
                    color = contentColor,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isStreaming) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(11.dp),
                            strokeWidth = 1.6.dp,
                            color = NovaMint
                        )
                        Text(
                            "يكتب…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!isStreaming && message.content.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(message.content))
                            Toast.makeText(context, "تم النسخ", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = "نسخ",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (canRegenerate) {
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Refresh,
                                contentDescription = "إعادة التوليد",
                                modifier = Modifier.size(17.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingRow() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(650, delayMillis = index * 130),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot$index"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(NovaMint.copy(alpha = alpha))
            )
        }
    }
}

@Composable
private fun ReasoningBlock(reasoning: String) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .clickable { expanded = !expanded }
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(Modifier.width(7.dp))
            Text(
                "سلسلة التفكير",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (expanded) 180f else 0f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = reasoning,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    provider: Provider?,
    model: String,
    isStreaming: Boolean,
    focusRequester: FocusRequester,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp, max = 154.dp)
                            .focusRequester(focusRequester),
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            lineHeight = 24.sp
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(NovaViolet),
                        maxLines = 7,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (value.isNotBlank() && !isStreaming) {
                                keyboard?.hide()
                                onSend()
                            }
                        }),
                        decorationBox = { inner ->
                            if (value.isBlank()) {
                                Text(
                                    text = "اكتب رسالتك هنا…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                            inner()
                        }
                    )
                    Spacer(Modifier.width(7.dp))
                    if (isStreaming) {
                        FilledTonalIconButton(
                            onClick = onStop,
                            modifier = Modifier.size(43.dp),
                            colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = "إيقاف", modifier = Modifier.size(18.dp))
                        }
                    } else {
                        val sendBrush = if (value.isBlank()) {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                                )
                            )
                        } else {
                            Brush.linearGradient(listOf(NovaViolet, Color(0xFF5E50D8)))
                        }
                        Box(
                            modifier = Modifier
                                .size(43.dp)
                                .clip(CircleShape)
                                .background(sendBrush)
                                .clickable(enabled = value.isNotBlank()) {
                                    keyboard?.hide()
                                    onSend()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Send,
                                contentDescription = "إرسال",
                                tint = if (value.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f) else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (provider != null) {
                    StatusDot(configured = provider.isConfigured)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = provider.name + " · " + model.ifBlank { "بدون موديل" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        "أضف مزوّدًا للبدء",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "قد يخطئ الذكاء الاصطناعي",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ModelSheet(
    viewModel: ChatViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val provider = viewModel.currentProvider
    var model by remember(provider?.id) { mutableStateOf(viewModel.effectiveModel.ifBlank { provider?.model.orEmpty() }) }
    var suggestions by remember(provider?.id) { mutableStateOf(provider?.allModels.orEmpty()) }
    var loadingModels by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("المزوّد والموديل", style = MaterialTheme.typography.titleLarge)
            Text(
                "اختر مزوّدًا ثم اكتب اسم الموديل أو اجلب القائمة من الخادم.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.providers.forEach { item ->
                    val selected = item.id == provider?.id
                    Surface(
                        onClick = {
                            viewModel.selectProvider(item.id)
                            model = item.model.ifBlank { item.models.firstOrNull().orEmpty() }
                            suggestions = item.allModels
                            error = null
                        },
                        shape = RoundedCornerShape(15.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            ProviderBadge(item, size = 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    item.baseUrl.ifBlank { "بدون رابط" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusDot(item.isConfigured)
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = model,
                onValueChange = {
                    model = it
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("اسم الموديل") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    if (loadingModels) {
                        CircularProgressIndicator(modifier = Modifier.size(19.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = {
                            val current = viewModel.currentProvider ?: return@IconButton
                            loadingModels = true
                            error = null
                            viewModel.fetchModels(current) { result ->
                                loadingModels = false
                                if (result.error != null) error = result.error
                                if (result.models.isNotEmpty()) {
                                    suggestions = (result.models + current.model).distinct()
                                    if (model.isBlank()) model = result.models.first()
                                }
                            }
                        }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "جلب الموديلات")
                        }
                    }
                }
            )

            if (suggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    suggestions.take(16).forEach { suggestion ->
                        AssistChip(
                            onClick = { model = suggestion },
                            label = {
                                Text(
                                    suggestion,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("إلغاء")
                }
                Surface(
                    onClick = {
                        if (model.isBlank()) {
                            error = "اكتب اسم الموديل أولًا."
                        } else {
                            viewModel.setModel(model.trim())
                            onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1.35f),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("استخدام الموديل", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameChatDialog(
    chat: Chat,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember(chat.id) { mutableStateOf(chat.title) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إعادة تسمية المحادثة") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("العنوان") },
                shape = RoundedCornerShape(13.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title) }) { Text("حفظ") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

private fun relativeDate(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "الآن"
        diff < 3_600_000 -> "${diff / 60_000} د"
        diff < 86_400_000 -> "اليوم"
        diff < 172_800_000 -> "أمس"
        else -> SimpleDateFormat("d MMM", Locale("ar")).format(Date(timestamp))
    }
}
