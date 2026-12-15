package com.gildongmu.dduru.presentation.feature.chat.screen

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gildongmu.dduru.R
import com.gildongmu.dduru.core.common.extension.dduruDualShadow
import com.gildongmu.dduru.core.common.extension.noRippleClickable
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.domain.entity.chat.ChatRoomType
import com.gildongmu.dduru.presentation.component.DduruChatRoomAccessDeniedScreen
import com.gildongmu.dduru.presentation.component.DduruServiceFailureScreen
import com.gildongmu.dduru.presentation.component.DduruToastMessage
import com.gildongmu.dduru.presentation.component.LocalDduruErrorToast
import com.gildongmu.dduru.presentation.feature.chat.component.ChatAttachOption
import com.gildongmu.dduru.presentation.feature.chat.component.ChatAttachPanel
import com.gildongmu.dduru.presentation.feature.chat.component.ChatDateDivider
import com.gildongmu.dduru.presentation.feature.chat.component.ChatPhotoPickerBottomSheet
import com.gildongmu.dduru.presentation.feature.chat.component.GroupImageMessageBubble
import com.gildongmu.dduru.presentation.feature.chat.component.GroupMessageBubble
import com.gildongmu.dduru.presentation.feature.chat.component.ImageMessageBubble
import com.gildongmu.dduru.presentation.feature.chat.component.MAX_CHAT_PHOTO_COUNT
import com.gildongmu.dduru.presentation.feature.chat.component.MessageBubble
import com.gildongmu.dduru.presentation.feature.chat.component.MessageInput
import com.gildongmu.dduru.presentation.feature.chat.component.toggledPhotoSelection
import com.gildongmu.dduru.presentation.feature.chat.effect.ChatRoomSideEffect
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatListItem
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatMessageKind
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatMessageUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.ChatRoomUiState
import com.gildongmu.dduru.presentation.feature.chat.uistate.MessagePosition
import com.gildongmu.dduru.presentation.feature.chat.viewmodel.ChatRoomViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatRoomRoute(
    chatRoomId: Long,
    onBackClick: () -> Unit,
    onNavigateToMenu: (Long) -> Unit = {},
    onNavigateToPollCreate: () -> Unit = {},
    onNavigateToImageViewer: (List<String>, Int) -> Unit = { _, _ -> },
    viewModel: ChatRoomViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedPhotoUris by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var selectedPhotoIndices by rememberSaveable { mutableStateOf(arrayListOf<Int>()) }
    val snackbar = LocalDduruErrorToast.current
    val errorToast = LocalDduruErrorToast.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_CHAT_PHOTO_COUNT)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickedPhotoUris = ArrayList(uris.map(Uri::toString))
            selectedPhotoIndices = ArrayList(uris.indices.toList())
        }
    }
    val openRecentPhotos = {
        scope.launch {
            val recentPhotos = withContext(Dispatchers.IO) { queryRecentPhotos(context) }
            if (recentPhotos.isEmpty()) {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } else {
                pickedPhotoUris = ArrayList(recentPhotos.map(Uri::toString))
                selectedPhotoIndices = arrayListOf()
            }
        }
    }
    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            openRecentPhotos()
        } else {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    LaunchedEffect(chatRoomId) {
        viewModel.loadMessages(chatRoomId)
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ChatRoomSideEffect.NavigateBack -> onBackClick()
                is ChatRoomSideEffect.NavigateToMembers -> Unit
                is ChatRoomSideEffect.NavigateToMenu -> onNavigateToMenu(chatRoomId)
                is ChatRoomSideEffect.NavigateToPollCreate -> onNavigateToPollCreate()
                is ChatRoomSideEffect.NavigateToImageViewer ->
                    onNavigateToImageViewer(effect.imageUrls, effect.initialIndex)
                is ChatRoomSideEffect.OpenPhotoPicker -> {
                    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_IMAGES
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                        openRecentPhotos()
                    } else {
                        photoPermissionLauncher.launch(permission)
                    }
                }
                is ChatRoomSideEffect.ShowMessage ->
                    snackbar.show(DduruToastMessage("알림", effect.message))
                is ChatRoomSideEffect.ShowError -> errorToast.show(effect.toast)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelSubscription()
        }
    }

    when {
        uiState.isAccessDenied -> DduruChatRoomAccessDeniedScreen(onBackClick = viewModel::onBackClick)
        uiState.isLoadFailed -> DduruServiceFailureScreen(
            onRetryClick = viewModel::retryLoadMessages,
            onBackClick = viewModel::onBackClick
        )
        else -> ChatRoomScreen(
            uiState = uiState,
            onBackClick = viewModel::onBackClick,
            onMembersClick = viewModel::onMembersClick,
            onMenuClick = viewModel::onMenuClick,
            onPlusClick = viewModel::onPlusClick,
            onSendClick = viewModel::onSendClick,
            onInputChange = viewModel::onInputChange,
            onAttachOptionClick = viewModel::onAttachOptionClick,
            onImageClick = viewModel::onImageClick,
            onLoadMore = viewModel::loadMoreMessages
        )
    }

    if (pickedPhotoUris.isNotEmpty()) {
        ChatPhotoPickerBottomSheet(
            photoUris = pickedPhotoUris,
            selectedIndices = selectedPhotoIndices,
            onPhotoClick = { index ->
                selectedPhotoIndices = ArrayList(toggledPhotoSelection(selectedPhotoIndices, index))
            },
            onOpenGalleryClick = {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onSendClick = {
                val selected = selectedPhotoIndices.map { Uri.parse(pickedPhotoUris[it]) }
                if (selected.isEmpty()) {
                    snackbar.show(DduruToastMessage("사진을 선택해 주세요", "최대 10장까지 보낼 수 있어요"))
                } else {
                    viewModel.onPhotosSelected(selected)
                    pickedPhotoUris = arrayListOf()
                    selectedPhotoIndices = arrayListOf()
                }
            },
            onDismiss = {
                pickedPhotoUris = arrayListOf()
                selectedPhotoIndices = arrayListOf()
            }
        )
    }
}

private fun queryRecentPhotos(context: Context): List<Uri> = runCatching {
    val imageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val photos = mutableListOf<Uri>()
    context.contentResolver.query(
        imageUri,
        arrayOf(MediaStore.Images.Media._ID),
        null,
        null,
        "${MediaStore.Images.Media.DATE_ADDED} DESC"
    )?.use { cursor ->
        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
        while (cursor.moveToNext() && photos.size < 200) {
            photos.add(ContentUris.withAppendedId(imageUri, cursor.getLong(idColumn)))
        }
    }
    photos
}.getOrDefault(emptyList())

@Composable
private fun ChatRoomScreen(
    onBackClick: () -> Unit,
    onMembersClick: () -> Unit,
    onMenuClick: () -> Unit,
    onPlusClick: () -> Unit,
    onSendClick: (String) -> Unit,
    onInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    uiState: ChatRoomUiState = ChatRoomUiState(),
    onAttachOptionClick: (ChatAttachOption) -> Unit = {},
    onImageClick: (String, Int) -> Unit = { _, _ -> },
    onLoadMore: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DduruTheme.colors.gray50)
            .statusBarsPadding()
    ) {
        ChatRoomTopBar(
            roomType = uiState.roomType,
            roomName = uiState.roomName,
            postTitle = uiState.postTitle,
            participantCount = uiState.participantCount,
            onBackClick = onBackClick,
            onMembersClick = onMembersClick,
            onMenuClick = onMenuClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(1f)
                .padding(top = 8.dp)
        )

        val listState = rememberLazyListState()
        var isInitialScrollComplete by remember(uiState.roomName) { mutableStateOf(false) }
        var previousItemCount by remember(uiState.roomName) { mutableIntStateOf(0) }
        var inputHeightPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current

        val lastItemId = remember(uiState.items) {
            uiState.items.lastOrNull()?.let {
                if (it is ChatListItem.Message) it.message.id else null
            }
        }
        LaunchedEffect(lastItemId, uiState.items.size) {
            if (uiState.items.isNotEmpty()) {
                if (!isInitialScrollComplete) {
                    listState.scrollToItem(uiState.items.size - 1)
                    isInitialScrollComplete = true
                } else if ((listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= previousItemCount - 3) {
                    listState.animateScrollToItem(uiState.items.size - 1)
                }
            }
            previousItemCount = uiState.items.size
        }

        val firstVisibleIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
        LaunchedEffect(firstVisibleIndex) {
            if (firstVisibleIndex == 0 && uiState.items.isNotEmpty() && isInitialScrollComplete) {
                onLoadMore()
            }
        }

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            reverseLayout = false,
            contentPadding = PaddingValues(
                top = 72.dp,
                bottom = maxOf(112.dp, with(density) { inputHeightPx.toDp() } + 16.dp)
            ),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            items(uiState.items) { item ->
                ChatMessageItem(
                    item = item,
                    roomType = uiState.roomType,
                    onImageClick = onImageClick
                )
            }
        }

        if (uiState.isUploadingImage) {
            Text(
                text = "사진을 보내는 중이에요…",
                style = DduruTheme.typography.Caption2,
                color = DduruTheme.colors.gray500,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 100.dp)
            )
        }

        if (uiState.isInputEnabled) {
            MessageInput(
                value = uiState.inputText,
                onValueChange = onInputChange,
                onPlusClick = onPlusClick,
                onSendClick = {
                    if (uiState.inputText.isNotBlank()) onSendClick(uiState.inputText)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
                    .imePadding()
                    .navigationBarsPadding()
                    .onSizeChanged { inputHeightPx = it.height },
                isAttachPanelOpen = uiState.isAttachPanelOpen,
                attachPanel = { ChatAttachPanel(onOptionClick = onAttachOptionClick) }
            )
        } else {
            Text(
                text = "메시지를 보낼 수 없는 채팅방이에요.",
                style = DduruTheme.typography.Body2,
                color = DduruTheme.colors.gray500,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 40.dp)
            )
        }
    }
}

@Composable
private fun ChatMessageItem(
    item: ChatListItem,
    roomType: ChatRoomType,
    onImageClick: (String, Int) -> Unit
) {
    when (item) {
        is ChatListItem.DateDivider -> ChatDateDivider(date = item.date)
        is ChatListItem.Message -> {
            val msg = item.message
            if (msg.kind == ChatMessageKind.SYSTEM) {
                ChatDateDivider(date = msg.content)
            } else {
                val isHead = msg.position == MessagePosition.HEAD || msg.position == MessagePosition.SINGLE
                val isTail = msg.position == MessagePosition.TAIL || msg.position == MessagePosition.SINGLE
                val showTime = msg.position == MessagePosition.TAIL || msg.position == MessagePosition.SINGLE
                val time = if (showTime) msg.time else ""

                if (msg.kind == ChatMessageKind.IMAGE) {
                    when {
                        msg.isMine -> ImageMessageBubble(
                            imageUrls = msg.imageUrls,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isMine = true,
                            onImageClick = { index -> onImageClick(msg.id, index) }
                        )
                        roomType == ChatRoomType.GROUP -> GroupImageMessageBubble(
                            username = msg.senderName,
                            imageUrls = msg.imageUrls,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isHead = isHead,
                            onImageClick = { index -> onImageClick(msg.id, index) }
                        )
                        else -> ImageMessageBubble(
                            imageUrls = msg.imageUrls,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isMine = false,
                            onImageClick = { index -> onImageClick(msg.id, index) }
                        )
                    }
                } else {
                    when {
                        msg.isMine -> MessageBubble(
                            message = msg.content,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isMine = true,
                            isHead = isHead,
                            isTail = isTail
                        )
                        roomType == ChatRoomType.GROUP -> GroupMessageBubble(
                            username = msg.senderName,
                            message = msg.content,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isHead = isHead,
                            isTail = isTail
                        )
                        else -> MessageBubble(
                            message = msg.content,
                            time = time,
                            unreadCount = msg.unreadCount,
                            isMine = false,
                            isHead = isHead,
                            isTail = isTail
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRoomTopBar(
    roomType: ChatRoomType,
    roomName: String,
    postTitle: String,
    participantCount: Int,
    onBackClick: () -> Unit,
    onMembersClick: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frostedShape = RoundedCornerShape(99.dp)

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .dduruDualShadow(firstAlpha = 0.10f, secondAlpha = 0.08f, shape = frostedShape)
                    .border(width = 1.dp, color = DduruTheme.colors.gray0.copy(alpha = 0.30f), shape = frostedShape)
                    .background(color = DduruTheme.colors.gray0.copy(alpha = 0.50f), shape = frostedShape)
                    .noRippleClickable(onClick = onBackClick)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_left),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = DduruTheme.colors.black
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = roomName,
                    style = DduruTheme.typography.Title3,
                    color = DduruTheme.colors.black
                )
                if (roomType == ChatRoomType.GROUP) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_home_users),
                            contentDescription = null,
                            tint = DduruTheme.colors.gray500,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = participantCount.toString(),
                            style = DduruTheme.typography.Caption2,
                            color = DduruTheme.colors.gray500
                        )
                    }
                } else {
                    Text(
                        text = postTitle,
                        style = DduruTheme.typography.Caption2,
                        color = DduruTheme.colors.gray500
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .dduruDualShadow(firstAlpha = 0.10f, secondAlpha = 0.08f, shape = frostedShape)
                .border(width = 1.dp, color = DduruTheme.colors.gray0.copy(alpha = 0.30f), shape = frostedShape)
                .background(color = DduruTheme.colors.gray0.copy(alpha = 0.50f), shape = frostedShape)
                .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_users_02),
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .noRippleClickable(onClick = onMembersClick),
                tint = DduruTheme.colors.black
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_list),
                contentDescription = null,
                modifier = Modifier
                    .size(20.dp)
                    .noRippleClickable(onClick = onMenuClick),
                tint = DduruTheme.colors.black
            )
        }
    }
}

private fun figmaPreviewItems() = listOf(
    ChatListItem.Message(
        ChatMessageUiState(
            id = "1",
            senderId = "me",
            senderName = "나",
            content = "톡방 생성",
            time = "",
            unreadCount = 0,
            isMine = true,
            position = MessagePosition.HEAD
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "2",
            senderId = "me",
            senderName = "나",
            content = "여러분 안녕하세요",
            time = "15:22",
            unreadCount = 1,
            isMine = true,
            position = MessagePosition.TAIL
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "3",
            senderId = "other",
            senderName = "username",
            content = "head는 이렇게",
            time = "",
            unreadCount = 0,
            isMine = false,
            position = MessagePosition.HEAD
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "4",
            senderId = "other",
            senderName = "username",
            content = "같은시간에 올라온거 4px",
            time = "",
            unreadCount = 0,
            isMine = false,
            position = MessagePosition.MIDDLE
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "5",
            senderId = "other",
            senderName = "username",
            content = "중간에 들어가는 친구들은 이렇게",
            time = "",
            unreadCount = 0,
            isMine = false,
            position = MessagePosition.MIDDLE
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "6",
            senderId = "other",
            senderName = "username",
            content = "tail은 이렇게",
            time = "15:22",
            unreadCount = 1,
            isMine = false,
            position = MessagePosition.TAIL
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "7",
            senderId = "me",
            senderName = "나",
            content = "일단 기준은 220으로. 그래서 길어지면 이정도로 표시됩니다.",
            time = "15:22",
            unreadCount = 1,
            isMine = true,
            position = MessagePosition.SINGLE
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "8",
            senderId = "other2",
            senderName = "username",
            content = "시간 다르면 다르게 뜨도록",
            time = "15:22",
            unreadCount = 1,
            isMine = false,
            position = MessagePosition.SINGLE
        )
    ),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "9",
            senderId = "other3",
            senderName = "username",
            content = "간격에 주의할것",
            time = "15:23",
            unreadCount = 1,
            isMine = false,
            position = MessagePosition.SINGLE
        )
    ),
    ChatListItem.DateDivider("2025년 4월 22일"),
    ChatListItem.Message(
        ChatMessageUiState(
            id = "10",
            senderId = "me",
            senderName = "나",
            content = "기본 모양은 이렇게",
            time = "15:22",
            unreadCount = 1,
            isMine = true,
            position = MessagePosition.SINGLE
        )
    )
)

@Preview(showBackground = true)
@Composable
private fun ChatRoomScreenPrivatePreview() {
    DduruTheme {
        var inputText by remember { mutableStateOf("") }
        ChatRoomScreen(
            uiState = ChatRoomUiState(
                roomType = ChatRoomType.PRIVATE,
                roomName = "코끼리 아저씨",
                postTitle = "제주 애월 2박 3일",
                participantCount = 2,
                inputText = inputText,
                items = figmaPreviewItems()
            ),
            onBackClick = {},
            onMembersClick = {},
            onMenuClick = {},
            onPlusClick = {},
            onSendClick = {},
            onInputChange = { inputText = it }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatRoomScreenGroupPreview() {
    DduruTheme {
        var inputText by remember { mutableStateOf("안녕하세요!") }
        ChatRoomScreen(
            uiState = ChatRoomUiState(
                roomType = ChatRoomType.GROUP,
                roomName = "제주 애월 2박 3일",
                postTitle = "제주 애월 2박 3일",
                participantCount = 3,
                inputText = inputText,
                items = figmaPreviewItems()
            ),
            onBackClick = {},
            onMembersClick = {},
            onMenuClick = {},
            onPlusClick = {},
            onSendClick = {},
            onInputChange = { inputText = it }
        )
    }
}
