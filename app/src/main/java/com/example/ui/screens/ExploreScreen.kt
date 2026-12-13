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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.FeedDensity
import com.example.data.model.RedditPost
import com.example.data.model.RedditSubreddit
import com.example.ui.components.PostCard
import com.example.ui.components.formatCompactCount
import com.example.ui.viewmodel.ExploreUiState

@Composable
fun ExploreScreen(
  state: ExploreUiState,
  pinnedSubreddits: List<String>,
  density: FeedDensity,
  isSignedIn: Boolean,
  onQueryChange: (String) -> Unit,
  onSearch: () -> Unit,
  onOpenSubreddit: (String) -> Unit,
  onTogglePinOrSubscribe: (RedditSubreddit) -> Unit,
  onOpenPost: (RedditPost) -> Unit,
  onUpvote: (RedditPost) -> Unit,
  onDownvote: (RedditPost) -> Unit,
  onSave: (RedditPost) -> Unit,
) {
  val keyboard = LocalSoftwareKeyboardController.current

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Text(
          text = "Explore Communities",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = state.query,
          onValueChange = onQueryChange,
          placeholder = { Text("Search subreddits or posts...") },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions =
            KeyboardActions(
              onSearch = {
                keyboard?.hide()
                onSearch()
              }
            ),
          trailingIcon = {
            IconButton(
              onClick = {
                keyboard?.hide()
                onSearch()
              },
              modifier = Modifier.testTag("explore_search_button"),
            ) {
              Icon(Icons.Outlined.Search, contentDescription = "Search Reddit")
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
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
      }

      if (state.subredditResults.isNotEmpty()) {
        item {
          Text(
            text = "Matching Communities",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        items(state.subredditResults, key = { "search_${it.name}" }) { sub ->
          SubredditRowCard(
            subreddit = sub,
            isPinned = sub.name.lowercase() in pinnedSubreddits.map { it.lowercase() },
            isSignedIn = isSignedIn,
            onOpen = { onOpenSubreddit(sub.name) },
            onToggleAction = { onTogglePinOrSubscribe(sub) },
          )
        }
      }

      if (state.postResults.isNotEmpty()) {
        item {
          Text(
            text = "Ad-Free Post Results",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        items(state.postResults, key = { "search_post_${it.id}" }) { post ->
          PostCard(
            post = post,
            density = density,
            isSignedIn = isSignedIn,
            onPostClick = onOpenPost,
            onSubredditClick = onOpenSubreddit,
            onUpvote = onUpvote,
            onDownvote = onDownvote,
            onBookmark = onSave,
          )
        }
      }

      if (state.mySubscriptions.isNotEmpty()) {
        item {
          Text(
            text = "Your Subscribed Communities",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.mySubscriptions, key = { "mine_${it.name}" }) { sub ->
              FilterChip(
                selected = false,
                onClick = { onOpenSubreddit(sub.name) },
                label = { Text(sub.prefixedName) },
              )
            }
          }
        }
      }

      item {
        Text(
          text = "Quick Pinned Feeds",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(pinnedSubreddits) { sub ->
            FilterChip(
              selected = false,
              onClick = { onOpenSubreddit(sub) },
              label = { Text("r/$sub") },
              modifier = Modifier.testTag("pinned_sub_$sub"),
            )
          }
        }
      }

      if (state.popularSubreddits.isNotEmpty()) {
        item {
          Text(
            text = "Popular Communities",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }
        items(state.popularSubreddits, key = { "pop_${it.name}" }) { sub ->
          SubredditRowCard(
            subreddit = sub,
            isPinned = sub.name.lowercase() in pinnedSubreddits.map { it.lowercase() },
            isSignedIn = isSignedIn,
            onOpen = { onOpenSubreddit(sub.name) },
            onToggleAction = { onTogglePinOrSubscribe(sub) },
          )
        }
      }
    }
  }
}

@Composable
private fun SubredditRowCard(
  subreddit: RedditSubreddit,
  isPinned: Boolean,
  isSignedIn: Boolean,
  onOpen: () -> Unit,
  onToggleAction: () -> Unit,
) {
  val active = if (isSignedIn) subreddit.isSubscribed else isPinned
  ElevatedCard(
    shape = MaterialTheme.shapes.medium,
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpen)
        .testTag("subreddit_card_${subreddit.name}"),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (subreddit.iconUrl != null) {
        AsyncImage(
          model = subreddit.iconUrl,
          contentDescription = subreddit.prefixedName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(44.dp).clip(CircleShape),
        )
      } else {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Explore,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = subreddit.prefixedName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${formatCompactCount(subreddit.subscribers)} members",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        if (subreddit.description.isNotBlank()) {
          Text(
            text = subreddit.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      FilledTonalIconButton(
        onClick = onToggleAction,
        modifier = Modifier.testTag("toggle_sub_${subreddit.name}"),
      ) {
        Icon(
          imageVector = if (active) Icons.Filled.Check else Icons.Filled.Add,
          contentDescription = if (active) "Subscribed or pinned" else "Subscribe or pin",
        )
      }
    }
  }
}
