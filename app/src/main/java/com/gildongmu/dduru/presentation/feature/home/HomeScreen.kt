package com.gildongmu.dduru.presentation.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.core.designsystem.component.DduruButton
import com.gildongmu.dduru.core.designsystem.component.DduruFailureScreen
import com.gildongmu.dduru.core.designsystem.component.DduruLoadingScreen
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.component.DduruMainTopBar
import com.gildongmu.dduru.presentation.component.DduruPullToRefreshBox
import com.gildongmu.dduru.presentation.feature.home.component.AiMatchingSection
import com.gildongmu.dduru.presentation.feature.home.component.HomeRealtimePopularDestinationSection
import com.gildongmu.dduru.presentation.feature.home.component.HomeSuperHostSection
import com.gildongmu.dduru.presentation.feature.home.component.TravelCompanionSection
import com.gildongmu.dduru.presentation.feature.home.component.UpcomingTripCard
import com.gildongmu.dduru.presentation.feature.home.component.WritingButton
import com.gildongmu.dduru.presentation.feature.home.component.WritingExpandedMenu
import com.gildongmu.dduru.presentation.feature.home.effect.HomeSideEffect
import com.gildongmu.dduru.presentation.feature.home.state.HomeDestinationPreferenceState
import com.gildongmu.dduru.presentation.feature.home.state.HomeUiState
import com.gildongmu.dduru.presentation.feature.home.viewmodel.HomeViewModel
import com.gildongmu.dduru.presentation.navigation.BottomNavBarHeight
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HomeRoute(
    paddingValues: PaddingValues = PaddingValues(0.dp),
    navigateToNotification: () -> Unit = {},
    navigateToMenu: () -> Unit = {},
    navigateToMatching: () -> Unit = {},
    navigateToUpcomingTripTask: () -> Unit = {},
    navigateToDestination: (Long) -> Unit = {},
    navigateToMatchingDetail: (Long) -> Unit = {},
    navigateToCreateTravelRoom: () -> Unit = {},
    navigateToTravelStyleSurvey: () -> Unit = {},
    navigateToTravelPreferences: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onRetrySurveyStateClick()
        viewModel.onRetryDestinationPreferenceClick()
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { sideEffect ->
            when (sideEffect) {
                HomeSideEffect.NavigateToNotification -> navigateToNotification()
                HomeSideEffect.NavigateToMenu -> navigateToMenu()
                HomeSideEffect.NavigateToMatching -> navigateToMatching()
                HomeSideEffect.NavigateToUpcomingTripTask -> navigateToUpcomingTripTask()
                is HomeSideEffect.NavigateToDestination -> navigateToDestination(sideEffect.id)
                is HomeSideEffect.NavigateToMatchingDetail -> {
                    navigateToMatchingDetail(sideEffect.postId)
                }
                HomeSideEffect.NavigateToCreateTravelRoom -> navigateToCreateTravelRoom()
                HomeSideEffect.NavigateToTravelStyleSurvey -> navigateToTravelStyleSurvey()
                HomeSideEffect.NavigateToTravelPreferences -> navigateToTravelPreferences()
            }
        }
    }

    when (val state = uiState) {
        UiState.Empty -> Unit

        UiState.Loading -> DduruLoadingScreen()

        UiState.Failure -> DduruFailureScreen(message = "홈 정보를 불러오지 못했어요.")

        is UiState.Success -> {
            HomeScreen(
                uiState = state.data,
                paddingValues = paddingValues,
                onNotificationClick = viewModel::onNotificationClick,
                onMenuClick = viewModel::onMenuClick,
                onUpcomingTripTaskClick = viewModel::onUpcomingTripTaskClick,
                onRefreshPopularDestinationClick = viewModel::onRefreshPopularDestinationClick,
                onPopularDestinationClick = viewModel::onPopularDestinationClick,
                onAiMatchingPassClick = viewModel::onAiMatchingPassClick,
                onAiMatchingAcceptClick = viewModel::onAiMatchingAcceptClick,
                onSuperHostMoreClick = viewModel::onSuperHostMoreClick,
                onSuperHostClick = viewModel::onSuperHostClick,
                onSuperHostLikeClick = viewModel::onSuperHostLikeClick,
                onTravelStyleSurveyClick = viewModel::onTravelStyleSurveyClick,
                onTravelPreferencesClick = viewModel::onTravelPreferencesClick,
                onRetrySurveyClick = viewModel::onRetrySurveyStateClick,
                onRetryAiMatchingClick = viewModel::onRetryAiMatchingClick,
                onRetryDestinationPreferenceClick = viewModel::onRetryDestinationPreferenceClick,
                onCompanionMoreClick = viewModel::onCompanionMoreClick,
                onCompanionClick = viewModel::onCompanionClick,
                onCreateTravelRoomClick = viewModel::onCreateTravelRoomClick,
                isRefreshing = isRefreshing,
                onRefresh = viewModel::onPullToRefresh
            )
        }
    }
}

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    paddingValues: PaddingValues,
    onNotificationClick: () -> Unit,
    onMenuClick: () -> Unit,
    onUpcomingTripTaskClick: () -> Unit,
    onRefreshPopularDestinationClick: () -> Unit,
    onPopularDestinationClick: (Long) -> Unit,
    onAiMatchingPassClick: () -> Unit,
    onAiMatchingAcceptClick: () -> Unit,
    onSuperHostMoreClick: () -> Unit,
    onSuperHostClick: (Long) -> Unit,
    onSuperHostLikeClick: (Long) -> Unit,
    onTravelStyleSurveyClick: () -> Unit,
    onTravelPreferencesClick: () -> Unit,
    onRetrySurveyClick: () -> Unit,
    onRetryAiMatchingClick: () -> Unit,
    onRetryDestinationPreferenceClick: () -> Unit,
    onCompanionMoreClick: () -> Unit,
    onCompanionClick: (Long) -> Unit,
    onCreateTravelRoomClick: () -> Unit,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    var isWritingMenuVisible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DduruTheme.colors.gray50)
            .statusBarsPadding()
            .padding(paddingValues)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier
        ) {
            DduruMainTopBar(
                title = null,
                onFirstActionClick = onNotificationClick,
                onSecondActionClick = onMenuClick
            )

            Spacer(modifier = Modifier.height(34.dp))

            DduruPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            BottomNavBarHeight
                    ),
                    verticalArrangement = Arrangement.spacedBy(40.dp)
                ) {
                    if (uiState.upcomingTrip.hasUpcomingTrip) {
                        item {
                            UpcomingTripCard(
                                title = uiState.upcomingTrip.title,
                                dateText = uiState.upcomingTrip.dateText,
                                currentMember = uiState.upcomingTrip.currentMember,
                                maxMember = uiState.upcomingTrip.maxMember,
                                dDay = uiState.upcomingTrip.dDay,
                                taskCount = uiState.upcomingTrip.taskCount,
                                onUpcomingTripTaskClick = onUpcomingTripTaskClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        HomeRealtimePopularDestinationSection(
                            items = uiState.popularDestinations,
                            updatedText = uiState.popularDestinationUpdatedText,
                            isRefreshing = uiState.isPopularDestinationsRefreshing,
                            refreshFailed = uiState.popularDestinationsRefreshFailed,
                            onRefreshClick = onRefreshPopularDestinationClick,
                            onItemClick = { onPopularDestinationClick(it.id) }
                        )
                    }

                    item {
                        AiMatchingSection(
                            matchUsedCount = uiState.aiMatchingUsedCount,
                            data = uiState.aiMatchingCard,
                            surveyState = uiState.surveyState,
                            isEnabled = uiState.isAiMatchingEnabled,
                            loadFailed = uiState.aiMatchingLoadFailed,
                            isRefreshing = uiState.isAiMatchingRefreshing,
                            onPass = onAiMatchingPassClick,
                            onAccept = onAiMatchingAcceptClick,
                            onSurveyClick = onTravelStyleSurveyClick,
                            onRetryClick = onRetrySurveyClick,
                            onRetryRecommendationClick = onRetryAiMatchingClick,
                            isRetrying = uiState.isSurveyStateRefreshing
                        )
                    }

                    item {
                        HomeSuperHostSection(
                            items = uiState.superHosts,
                            onMoreClick = onSuperHostMoreClick,
                            onCardClick = onSuperHostClick,
                            onLikeClick = onSuperHostLikeClick,
                            pendingLikeIds = uiState.pendingSuperHostLikeIds
                        )
                    }

                    item {
                        TravelCompanionSection(
                            items = uiState.sameDestinationCompanions,
                            title = "선호하는 여행지가 같은 동행",
                            onMoreClick = onCompanionMoreClick,
                            onCardClick = { onCompanionClick(it.id) },
                            emptyDescription = when (uiState.destinationPreferenceState) {
                                HomeDestinationPreferenceState.EMPTY -> "선호 여행지를 등록하면 비슷한 취향의 동행을 추천해 드려요."
                                HomeDestinationPreferenceState.AVAILABLE -> "아직 추천할 동행이 없어요."
                                HomeDestinationPreferenceState.UNAVAILABLE -> "선호 여행지 정보를 불러오지 못했어요."
                                HomeDestinationPreferenceState.UNKNOWN -> null
                            },
                            emptyActionLabel = when (uiState.destinationPreferenceState) {
                                HomeDestinationPreferenceState.EMPTY -> "선호 여행지 등록하기"
                                HomeDestinationPreferenceState.UNAVAILABLE -> "다시 시도"
                                HomeDestinationPreferenceState.UNKNOWN,
                                HomeDestinationPreferenceState.AVAILABLE -> null
                            },
                            emptyActionIsLoading = uiState.isDestinationPreferenceRefreshing,
                            onEmptyAction = if (
                                uiState.destinationPreferenceState == HomeDestinationPreferenceState.EMPTY
                            ) {
                                onTravelPreferencesClick
                            } else {
                                onRetryDestinationPreferenceClick
                            }
                        )
                    }

                    item {
                        TravelCompanionSection(
                            items = uiState.sameAgeCompanions,
                            title = "나이대가 같은 동행",
                            onMoreClick = onCompanionMoreClick,
                            onCardClick = { onCompanionClick(it.id) }
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 0.dp, bottom = 12.dp)
        ) {
            DduruButton(
                text = "매칭 글 작성",
                onClick = onCreateTravelRoomClick
            )

            Box {
                if (isWritingMenuVisible) {
                    WritingExpandedMenu(
                        onDismiss = { isWritingMenuVisible = false },
                        onCreateTravelRoom = {
                            isWritingMenuVisible = false
                            onCreateTravelRoomClick()
                        }
                    )
                } else {
                    WritingButton(
                        onClick = { isWritingMenuVisible = true }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F8)
@Composable
private fun HomeScreenPreview() {
    DduruTheme {
        HomeScreen(
            uiState = HomeUiState.fake,
            paddingValues = PaddingValues(0.dp),
            onNotificationClick = {},
            onMenuClick = {},
            onUpcomingTripTaskClick = {},
            onRefreshPopularDestinationClick = {},
            onPopularDestinationClick = {},
            onAiMatchingPassClick = {},
            onAiMatchingAcceptClick = {},
            onSuperHostMoreClick = {},
            onSuperHostClick = {},
            onSuperHostLikeClick = {},
            onTravelStyleSurveyClick = {},
            onTravelPreferencesClick = {},
            onRetrySurveyClick = {},
            onRetryAiMatchingClick = {},
            onRetryDestinationPreferenceClick = {},
            onCompanionMoreClick = {},
            onCompanionClick = {},
            onCreateTravelRoomClick = {}
        )
    }
}
