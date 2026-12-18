package gq.kirmanak.mealient.ui.recipes.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.navigate
import gq.kirmanak.mealient.R
import gq.kirmanak.mealient.ui.AppTheme
import gq.kirmanak.mealient.ui.Dimens
import gq.kirmanak.mealient.ui.components.BaseScreenState
import gq.kirmanak.mealient.ui.components.BaseScreenWithNavigation
import gq.kirmanak.mealient.ui.components.CenteredProgressIndicator
import gq.kirmanak.mealient.ui.components.LazyPagingColumnPullRefresh
import gq.kirmanak.mealient.ui.components.OpenDrawerIconButton
import gq.kirmanak.mealient.ui.destinations.RecipeScreenDestination
import gq.kirmanak.mealient.ui.preview.ColorSchemePreview


@Destination
@Composable
internal fun RecipesList(
    navController: NavController,
    baseScreenState: BaseScreenState,
    viewModel: RecipesListViewModel = hiltViewModel(),
) {
    val state = viewModel.screenState.collectAsState()
    val stateValue = state.value

    LaunchedEffect(stateValue.recipeIdToOpen) {
        if (stateValue.recipeIdToOpen != null) {
            navController.navigate(RecipeScreenDestination(stateValue.recipeIdToOpen))
            viewModel.onEvent(RecipeListEvent.RecipeOpened)
        }
    }

    RecipesList(
        state = stateValue,
        baseScreenState = baseScreenState,
        onEvent = viewModel::onEvent,
    )
}

@Composable
private fun RecipesList(
    state: RecipeListState,
    baseScreenState: BaseScreenState,
    onEvent: (RecipeListEvent) -> Unit,
) {
    val recipes: LazyPagingItems<RecipeListItemState> =
        state.pagingDataRecipeState.collectAsLazyPagingItems()
    val isRefreshing = recipes.loadState.refresh is LoadState.Loading
    var itemToDelete: RecipeListItemState? by remember { mutableStateOf(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    BaseScreenWithNavigation(
        baseScreenState = baseScreenState,
        drawerState = drawerState,
        topAppBar = {
            Column {
                RecipesTopAppBar(
                    searchQuery = state.searchQuery,
                    onValueChanged = { onEvent(RecipeListEvent.SearchQueryChanged(it)) },
                    drawerState = drawerState,
                )
                if (state.cookbooks.isNotEmpty()) {
                    CookbookFilterRow(
                        cookbooks = state.cookbooks,
                        selectedCookbookId = state.selectedCookbookId,
                        onSelect = { onEvent(RecipeListEvent.CookbookSelected(it)) },
                    )
                }
            }
        },
        snackbarHostState = snackbarHostState,
    ) { modifier ->
        state.snackbarState?.message?.let { message ->
            LaunchedEffect(message) {
                snackbarHostState.showSnackbar(message)
                onEvent(RecipeListEvent.SnackbarShown)
            }
        } ?: run {
            snackbarHostState.currentSnackbarData?.dismiss()
        }

        itemToDelete?.let { item ->
            ConfirmDeleteDialog(
                onDismissRequest = { itemToDelete = null },
                onConfirm = {
                    onEvent(RecipeListEvent.DeleteConfirmed(item))
                    itemToDelete = null
                },
                item = item,
            )
        }

        when {
            recipes.itemCount != 0 -> {
                RecipesListData(
                    modifier = modifier,
                    recipes = recipes,
                    onDeleteClick = { itemToDelete = it },
                    onFavoriteClick = { onEvent(RecipeListEvent.FavoriteClick(it)) },
                    onItemClick = { onEvent(RecipeListEvent.RecipeClick(it)) },
                )
            }

            isRefreshing -> {
                CenteredProgressIndicator(
                    modifier = modifier
                )
            }

            else -> {
                RecipesListError(
                    modifier = modifier,
                    recipes = recipes,
                )
            }
        }
    }
}

private val RecipeListSnackbar.message: String
    @Composable
    get() = when (this) {
        is RecipeListSnackbar.FavoriteAdded -> {
            stringResource(id = R.string.fragment_recipes_favorite_added, name)
        }

        is RecipeListSnackbar.FavoriteRemoved -> {
            stringResource(id = R.string.fragment_recipes_favorite_removed, name)
        }

        is RecipeListSnackbar.FavoriteUpdateFailed -> {
            stringResource(id = R.string.fragment_recipes_favorite_update_failed)
        }

        is RecipeListSnackbar.DeleteFailed -> {
            stringResource(id = R.string.fragment_recipes_delete_recipe_failed)
        }

        is RecipeListSnackbar.CookbookLoadFailed -> {
            stringResource(id = R.string.cookbook_load_failed)
        }
    }

@Composable
private fun RecipesListData(
    modifier: Modifier,
    recipes: LazyPagingItems<RecipeListItemState>,
    onDeleteClick: (RecipeListItemState) -> Unit,
    onFavoriteClick: (RecipeListItemState) -> Unit,
    onItemClick: (RecipeListItemState) -> Unit,
) {
    LazyPagingColumnPullRefresh(
        modifier = modifier
            .fillMaxSize(),
        lazyPagingItems = recipes,
        verticalArrangement = Arrangement.spacedBy(Dimens.Medium),
        contentPadding = PaddingValues(Dimens.Medium),
    ) {
        items(
            count = recipes.itemCount,
            key = recipes.itemKey { it.entity.remoteId },
            contentType = recipes.itemContentType { "recipe" },
        ) {
            val item: RecipeListItemState? = recipes[it]
            if (item != null) {
                RecipeItem(
                    modifier = Modifier
                        .fillMaxWidth(),
                    recipe = item,
                    onDeleteClick = { onDeleteClick(item) },
                    onFavoriteClick = { onFavoriteClick(item) },
                    onItemClick = { onItemClick(item) },
                )
            }
        }
    }
}

@Composable
internal fun RecipesTopAppBar(
    searchQuery: String,
    onValueChanged: (String) -> Unit,
    drawerState: DrawerState,
) {
    Row(
        modifier = Modifier
            .padding(
                horizontal = Dimens.Medium,
                vertical = Dimens.Small,
            )
            .clip(RoundedCornerShape(Dimens.Medium))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(end = Dimens.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OpenDrawerIconButton(
            drawerState = drawerState,
        )

        SearchTextField(
            modifier = Modifier
                .weight(1f),
            searchQuery = searchQuery,
            onValueChanged = onValueChanged,
            placeholder = R.string.search_recipes_hint,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CookbookFilterRow(
    cookbooks: List<CookbookState>,
    selectedCookbookId: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.Medium),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Small),
    ) {
        item(key = "all") {
            FilterChip(
                selected = selectedCookbookId == null,
                onClick = { onSelect(null) },
                label = { Text(text = stringResource(id = R.string.cookbook_filter_all)) },
            )
        }
        items(items = cookbooks, key = { it.id }) { cookbook ->
            FilterChip(
                selected = cookbook.id == selectedCookbookId,
                onClick = { onSelect(cookbook.id) },
                label = { Text(text = cookbook.name) },
            )
        }
    }
}

@ColorSchemePreview
@Composable
private fun RecipesTopAppBarPreview() {
    AppTheme {
        RecipesTopAppBar(
            searchQuery = "",
            onValueChanged = {},
            drawerState = rememberDrawerState(initialValue = DrawerValue.Closed),
        )
    }
}