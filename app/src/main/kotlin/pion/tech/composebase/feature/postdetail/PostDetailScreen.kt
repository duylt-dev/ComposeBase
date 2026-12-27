package pion.tech.composebase.feature.postdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.AppTopBar
import pion.tech.composebase.core.designsystem.component.LoadingContent
import pion.tech.composebase.core.designsystem.component.MessageContent
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.Post

@Composable
internal fun PostDetailScreen(
    state: PostDetailState,
    onIntent: (PostDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.post_detail_title),
                onBackClick = { onIntent(PostDetailIntent.BackClicked) },
            )
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when {
            state.isLoading -> LoadingContent(contentModifier)
            state.post == null -> MessageContent(
                message = stringResource(R.string.post_detail_not_found),
                modifier = contentModifier,
            )
            else -> PostBody(state.post, contentModifier)
        }
    }
}

@Composable
private fun PostBody(post: Post, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Text(text = post.title, style = MaterialTheme.typography.headlineSmall)
        Text(text = post.body, style = MaterialTheme.typography.bodyLarge)
    }
}

@PreviewLightDark
@Composable
private fun PostDetailScreenPreview() = AppTheme {
    PostDetailScreen(
        state = PostDetailState(isLoading = false, post = Post(1, "Post title", "Body of the post")),
        onIntent = {},
    )
}
