package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.RedditComment
import com.example.data.model.RedditPost
import com.example.ui.components.PostActionBar
import com.example.ui.components.formatCompactNumber
import com.example.ui.components.formatTimeAgo
import com.example.ui.components.openCleanUrl
import com.example.ui.components.shareCleanPost
import com.example.ui.viewmodel.PostDetailUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
  state: PostDetailUiState,
  isSignedIn: Boolean,
  onBack: () -> Unit,
  onForceRefresh: (RedditPost) -> Unit,
  onUpvote: (RedditPost) -> Unit,
  onDownvote: (RedditPost) -> Unit,
  onBookmark: (RedditPost) -> Unit,
  onSubmitComment: (String) -> Unit,
) {
  val context = LocalContext.current
  val post = state.post
  var replyText by remember { mutableStateOf("") }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = post?.subredditPrefixed ?: "Thread",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = state.sourceLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("detail_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to feed",
            )
          }
        },
        actions = {
          if (post != null) {
            IconButton(
              onClick = { onForceRefresh(post) },
              modifier = Modifier.testTag("detail_refresh_button"),
            ) {
              Icon(Icons.Outlined.Refresh, contentDescription = "Refresh thread")
            }
          }
        },
      )
    },
  ) { innerPadding ->
    if (post == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

    val flatComments = remember(state.comments) { flattenComments(state.comments) }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          ElevatedCard(shape = MaterialTheme.shapes.medium) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "u/${post.author} · ${formatTimeAgo(post.createdUtc)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = post.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )

              if (post.previewImageUrl != null) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                  model = post.previewImageUrl,
                  contentDescription = post.title,
                  contentScale = ContentScale.FillWidth,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(MaterialTheme.shapes.small)
                      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
              }

              if (post.selftext.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                  text = post.selftext,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }

              if (!post.isSelf && post.cleanUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                  shape = MaterialTheme.shapes.small,
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clickable { openCleanUrl(context, post.cleanUrl) }
                      .testTag("open_clean_link_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.VerifiedUser,
                      contentDescription = "Tracking-free URL",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = post.domain.ifBlank { "Open Link" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                      Text(
                        text =
                          if (post.strippedTrackerCount > 0)
                            "Tracking-free link (${post.strippedTrackerCount} params removed)"
                          else "Tracking-free clean link",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                      )
                    }
                    Icon(
                      imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                      contentDescription = "Open in browser",
                      tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(14.dp))
              PostActionBar(
                post = post,
                isSignedIn = isSignedIn,
                onUpvote = { onUpvote(post) },
                onDownvote = { onDownvote(post) },
                onCommentClick = {},
                onBookmarkClick = { onBookmark(post) },
                onShareClick = {
                  shareCleanPost(context, post.title, post.cleanUrl.ifBlank { post.permalink })
                },
              )
            }
          }
        }

        if (isSignedIn) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                placeholder = { Text("Add a comment as your Reddit account...") },
                modifier = Modifier.weight(1f).testTag("comment_input"),
                maxLines = 4,
              )
              IconButton(
                onClick = {
                  if (replyText.isNotBlank() && !state.isSubmittingComment) {
                    onSubmitComment(replyText)
                    replyText = ""
                  }
                },
                enabled = !state.isSubmittingComment && replyText.isNotBlank(),
                modifier = Modifier.testTag("submit_comment_button"),
              ) {
                if (state.isSubmittingComment) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp))
                } else {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Post comment",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }

        item {
          Text(
            text = "Comments (${formatCompactNumber(post.numComments)})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        if (state.isLoading) {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }
        } else if (flatComments.isEmpty()) {
          item {
            Text(
              text = state.errorMessage ?: "No comments yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 16.dp),
            )
          }
        } else {
          items(flatComments, key = { it.id }) { comment ->
            CommentItemCard(comment = comment)
          }
        }
      }
    }
  }
}

@Composable
private fun CommentItemCard(comment: RedditComment) {
  var collapsed by remember { mutableStateOf(false) }
  val depthPalette =
    listOf(
      MaterialTheme.colorScheme.primary,
      MaterialTheme.colorScheme.tertiary,
      MaterialTheme.colorScheme.secondary,
      MaterialTheme.colorScheme.primaryContainer,
    )
  val indent = (comment.depth.coerceAtMost(5) * 12).dp
  val barColor = depthPalette[comment.depth % depthPalette.size]

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(start = indent)
        .clip(RoundedCornerShape(10.dp))
        .clickable { collapsed = !collapsed }
        .padding(vertical = 4.dp),
  ) {
    if (comment.depth > 0) {
      Box(
        modifier =
          Modifier
            .width(3.dp)
            .height(if (collapsed) 28.dp else 56.dp)
            .clip(RoundedCornerShape(50))
            .background(barColor)
      )
      Spacer(modifier = Modifier.width(10.dp))
    }

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "u/${comment.author}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color =
            if (comment.isSubmitter) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
        )
        if (comment.isSubmitter) {
          Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "OP",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            )
          }
        }
        Text(
          text = "${formatCompactNumber(comment.score)} pts · ${formatTimeAgo(comment.createdUtc)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (!collapsed) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = comment.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      } else {
        Text(
          text = "(collapsed — tap to expand)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
  }
}

private fun flattenComments(comments: List<RedditComment>): List<RedditComment> {
  val result = mutableListOf<RedditComment>()
  fun walk(items: List<RedditComment>) {
    for (item in items) {
      result.add(item)
      if (item.replies.isNotEmpty()) {
        walk(item.replies)
      }
    }
  }
  walk(comments)
  return result
}
