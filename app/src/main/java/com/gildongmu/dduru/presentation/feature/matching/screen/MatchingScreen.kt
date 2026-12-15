package com.gildongmu.dduru.presentation.feature.matching.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gildongmu.dduru.core.common.state.UiState
import com.gildongmu.dduru.core.designsystem.component.DduruFailureScreen
import com.gildongmu.dduru.core.designsystem.component.DduruLoadingScreen
import com.gildongmu.dduru.core.designsystem.theme.DduruTheme
import com.gildongmu.dduru.presentation.component.DduruMainTopBar
import com.gildongmu.dduru.presentation.component.DduruPullToRefreshBox
import com.gildongmu.dduru.presentation.feature.matching.component.MatchingFilterBottomSheet
import com.gildongmu.dduru.presentation.feature.matching.component.MatchingSearchFilterSection
import com.gildongmu.dduru.presentation.feature.matching.component.MatchingWriteButton
import com.gildongmu.dduru.presentation.feature.matching.createPost.component.MatchingPostListSection
import com.gildongmu.dduru.presentation.feature.matching.createPost.component.MatchingSortBottomSheet
import com.gildongmu.dduru.presentation.feature.matching.effect.MatchingSideEffect
import com.gildongmu.dduru.presentation.feature.matching.model.MatchingFilterOptions
import com.gildongmu.dduru.presentation.feature.matching.state.MatchingUiState
import com.gildongmu.dduru.presentation.feature.matching.viewmodel.MatchingViewModel
import com.gildongmu.dduru.presentation.navigation.BottomNavBarHeight
import kotlinx.coroutines.flow.collectLatest

@Composable
fun MatchingRoute(
    navigateToNotification: () -> Unit = {},
    navigateToMenu: () -> Unit = {},
    navigateToCreatePost: () -> Unit = {},
    navigateToPostDetail: (Long) -> Unit = {},
    initialDestinationId: Long? = null,
    onDestinationFilterApplied: (Long) -> Unit = {},
    refreshVersion: Int = 0,
    viewModel: MatchingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    LaunchedEffect(viewModel, initialDestinationId) {
        viewModel.initialize(initialDestinationId)
        initialDestinationId?.let(onDestinationFilterApplied)
    }

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { sideEffect ->
            when (sideEffect) {
                MatchingSideEffect.NavigateToNotification -> navigateToNotification()
                MatchingSideEffect.NavigateToMenu -> navigateToMenu()
                MatchingSideEffect.NavigateToCreatePost -> navigateToCreatePost()
                is MatchingSideEffect.NavigateToPostDetail -> navigateToPostDetail(sideEffect.id)
            }
        }
    }

    LaunchedEffect(refreshVersion) {
        viewModel.refreshPosts()
    }

    when (val state = uiState) {
        UiState.Empty -> Unit
        UiState.Loading -> DduruLoadingScreen()
        UiState.Failure -> {
            DduruFailureScreen(
                message = "매칭 목록을 불러오지 못했어요."
            )
        }
        is UiState.Success -> {
            MatchingScreen(
                uiState = state.data,
                onNotificationClick = viewModel::onNotificationClick,
                onMenuClick = viewModel::onMenuClick,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSortSelected = viewModel::onSortSelected,
                onFiltersApplied = viewModel::onFiltersApplied,
                onPostClick = viewModel::onPostClick,
                onPostLikeClick = viewModel::onPostLikeClick,
                onLoadMore = viewModel::loadMorePosts,
                onWriteClick = viewModel::onWriteClick,
                onClearFilters = {
                    viewModel.onFiltersApplied(MatchingFilterOptions())
                },
                isRefreshing = isRefreshing,
                onRefresh = viewModel::onPullToRefresh
            )
        }
    }
}

@Composable
private fun MatchingScreen(
    uiState: MatchingUiState,
    onNotificationClick: () -> Unit,
    onMenuClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSortSelected: (String) -> Unit,
    onFiltersApplied: (MatchingFilterOptions) -> Unit,
    onPostClick: (Long) -> Unit,
    onPostLikeClick: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onWriteClick: () -> Unit,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    var isFilterSheetVisible by remember { mutableStateOf(false) }
    var isSortSheetVisible by remember { mutableStateOf(false) }
    val bottomNavInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomNavHeight = BottomNavBarHeight + bottomNavInset

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DduruTheme.colors.gray50)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to DduruTheme.colors.gray0.copy(alpha = 0.8f),
                                0.76f to DduruTheme.colors.gray0.copy(alpha = 0.5f),
                                1f to DduruTheme.colors.gray0.copy(alpha = 0f)
                            )
                        )
                    )
                    .statusBarsPadding()
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DduruMainTopBar(
                    title = "매칭",
                    onFirstActionClick = onNotificationClick,
                    onSecondActionClick = onMenuClick,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)
                )

                MatchingSearchFilterSection(
                    searchQuery = uiState.searchQuery,
                    selectedSort = uiState.selectedSort,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterClick = { isFilterSheetVisible = true },
                    onSortClick = { isSortSheetVisible = true },
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            DduruPullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                MatchingPostListSection(
                    items = uiState.posts,
                    onCardClick = onPostClick,
                    onLikeClick = onPostLikeClick,
                    hasNext = uiState.hasNext,
                    isLoadingMore = uiState.isLoadingMore,
                    onLoadMore = onLoadMore,
                    showEmptyFilterState = uiState.filters.hasAppliedFilter,
                    showEmptySearchState = uiState.searchQuery.isNotBlank() &&
                        uiState.completedSearchQuery == uiState.searchQuery,
                    onClearFilters = onClearFilters,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = bottomNavHeight + 32.dp
                    )
                )
            }
        }

        MatchingWriteButton(
            onClick = onWriteClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .zIndex(1f)
                .padding(end = 16.dp, bottom = bottomNavHeight + 16.dp)
        )

        MatchingSortBottomSheet(
            visible = isSortSheetVisible,
            selectedSort = uiState.selectedSort,
            onSortSelected = onSortSelected,
            onDismiss = { isSortSheetVisible = false }
        )

        MatchingFilterBottomSheet(
            visible = isFilterSheetVisible,
            destinationOptions = uiState.destinationOptions,
            selectedDestinationId = uiState.filters.destinationId,
            onDismiss = { isFilterSheetVisible = false },
            onApplyFilters = onFiltersApplied
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun MatchingScreenPreview() {
    DduruTheme {
        MatchingScreen(
            uiState = MatchingUiState.fake,
            onNotificationClick = {},
            onMenuClick = {},
            onSearchQueryChange = {},
            onSortSelected = {},
            onFiltersApplied = {},
            onPostClick = {},
            onPostLikeClick = {},
            onLoadMore = {},
            onWriteClick = {},
            onClearFilters = {}
        )
    }
}
