package pion.tech.composebase.feature.posts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.AppCard
import pion.tech.composebase.core.designsystem.component.AppIconButton
import pion.tech.composebase.core.designsystem.component.AppTopBar
import pion.tech.composebase.core.designsystem.component.LoadingContent
import pion.tech.composebase.core.designsystem.component.MessageContent
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.core.util.toMessage
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.Post

@Composable
internal fun PostsScreen(
    state: PostsState,
    onIntent: (PostsIntent) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.posts_title),
                actions = {
                    AppIconButton(onClick = { onIntent(PostsIntent.SettingsClicked) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.settings_title),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when {
            state.isInitialLoading -> LoadingContent(contentModifier)
            state.hasPosts -> PostList(state, onIntent, contentModifier)
            else -> MessageContent(
                message = state.error?.toMessage(LocalResources.current)
                    ?: stringResource(R.string.posts_empty),
                modifier = contentModifier,
                onRetry = { onIntent(PostsIntent.RefreshRequested) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostList(
    state: PostsState,
    onIntent: (PostsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = { onIntent(PostsIntent.RefreshRequested) },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            items(items = state.posts.orEmpty(), key = Post::id) { post ->
                PostCard(post = post, onClick = { onIntent(PostsIntent.PostClicked(post.id)) })
            }
        }
    }
}

@Composable
private fun PostCard(post: Post, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(text = post.title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = post.body,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PostsScreenPreview() = AppTheme {
    PostsScreen(
        state = PostsState(posts = List(3) { Post(it, "Post title $it", "Body of the post") }),
        onIntent = {},
        snackbarHostState = remember { SnackbarHostState() },
    )
}

@PreviewLightDark
@Composable
private fun PostsScreenErrorPreview() = AppTheme {
    PostsScreen(
        state = PostsState(posts = emptyList(), error = AppError.Network),
        onIntent = {},
        snackbarHostState = remember { SnackbarHostState() },
    )
}
