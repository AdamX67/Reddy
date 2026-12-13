package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FeedDensity
import com.example.data.model.FeedSort
import com.example.data.model.RedditPost
import com.example.data.model.TopTimeframe
import com.example.ui.components.PostCard
import com.example.ui.viewmodel.FeedUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
  feedState: FeedUiState,
  density: FeedDensity,
  pinnedSubreddits: List<String>,
  isSignedIn: Boolean,
  rateLimitSecondsRemaining: Int,
  onSelectSubreddit: (String) -> Unit,
  onSelectSort: (FeedSort) -> Unit,
  onSelectTimeframe: (TopTimeframe) -> Unit,
  onForceRefresh: () -> Unit,
  onLoadMore: () -> Unit,
  onOpenPost: (RedditPost) -> Unit,
  onUpvote: (RedditPost) -> Unit,
  onDownvote: (RedditPost) -> Unit,
  onBookmark: (RedditPost) -> Unit,
  onOpenShield: () -> Unit,
  onOpenCustomize: () -> Unit,
) {
  var showSubredditSheet by remember { mutableStateOf(false) }
  var customSubInput by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  val shouldLoadMore by remember {
    derivedStateOf {
      val totalItems = listState.layoutInfo.totalItemsCount
      val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
      totalItems > 4 && lastVisible >= totalItems - 3
    }
  }

  LaunchedEffect(shouldLoadMore) {
    if (shouldLoadMore && !feedState.isLoadingMore && feedState.afterCursor != null) {
      onLoadMore()
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier =
          Modifier
            .testTag("subreddit_switcher_button")
            .clickable { showSubredditSheet = true },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text =
              if (feedState.currentSubreddit.equals("home", ignoreCase = true)) "Home Feed"
              else "r/${feedState.currentSubreddit}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "Switch community",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.tertiaryContainer,
          modifier =
            Modifier
              .testTag("feed_shield_pill")
              .clickable(onClick = onOpenShield),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Shield,
              contentDescription = "Ads blocked",
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "${feedState.sessionBlockedCount}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }

        IconButton(
          onClick = onForceRefresh,
          modifier = Modifier.testTag("manual_refresh_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Refresh,
            contentDescription = "Bypass cache and refresh feed",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }

        IconButton(
          onClick = onOpenCustomize,
          modifier = Modifier.testTag("feed_customize_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = "Customize Material You theme",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    // 429 Rate-limit countdown banner
    AnimatedVisibility(visible = rateLimitSecondsRemaining > 0) {
      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("rate_limit_countdown_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.HourglassBottom,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text =
              "Reddit 429 limit reached — pausing direct requests for ${rateLimitSecondsRemaining}s (using cache/mirror).",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }

    // Sort chips + data source indicator
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(bottom = 8.dp),
    ) {
      val availableSorts =
        if (isSignedIn) FeedSort.entries
        else FeedSort.entries.filter { it != FeedSort.BEST }
      items(availableSorts) { sort ->
        val selected = feedState.currentSort == sort
        FilterChip(
          selected = selected,
          onClick = { onSelectSort(sort) },
          label = { Text(sort.label, style = MaterialTheme.typography.labelMedium) },
          modifier = Modifier.testTag("sort_chip_${sort.apiPath}"),
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )
      }

      if (feedState.currentSort == FeedSort.TOP) {
        items(TopTimeframe.entries) { tf ->
          FilterChip(
            selected = feedState.timeframe == tf,
            onClick = { onSelectTimeframe(tf) },
            label = { Text(tf.label, style = MaterialTheme.typography.labelSmall) },
            modifier = Modifier.testTag("timeframe_chip_${tf.apiValue}"),
          )
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Text(
            text = feedState.dataSourceLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }

    PullToRefreshBox(
      isRefreshing = feedState.isRefreshing,
      onRefresh = onForceRefresh,
      modifier = Modifier.fillMaxSize(),
    ) {
      when {
        feedState.isLoading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator()
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = "Filtering sponsored posts...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        feedState.errorMessage != null && feedState.posts.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Couldn't reach Reddit",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = feedState.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(16.dp))
              Button(
                onClick = onForceRefresh,
                modifier = Modifier.testTag("retry_feed_button"),
              ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Retry")
              }
            }
          }
        }

        feedState.posts.isEmpty() -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "Nothing left after ad & keyword filtering",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(8.dp))
              Button(onClick = onForceRefresh) { Text("Refresh Feed") }
            }
          }
        }

        else -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
              state = listState,
              modifier = Modifier.widthIn(max = 680.dp).fillMaxSize().testTag("feed_list"),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
              verticalArrangement =
                Arrangement.spacedBy(if (density == FeedDensity.COMPACT) 8.dp else 12.dp),
            ) {
              items(feedState.posts, key = { it.id }) { post ->
                PostCard(
                  post = post,
                  density = density,
                  isSignedIn = isSignedIn,
                  onPostClick = onOpenPost,
                  onSubredditClick = onSelectSubreddit,
                  onUpvote = onUpvote,
                  onDownvote = onDownvote,
                  onBookmark = onBookmark,
                )
              }

              if (feedState.isLoadingMore) {
                item {
                  Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showSubredditSheet) {
    ModalBottomSheet(onDismissRequest = { showSubredditSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Jump to Community",
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = customSubInput,
            onValueChange = { customSubInput = it },
            placeholder = { Text("e.g. androiddev") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("custom_subreddit_input"),
          )
          Button(
            onClick = {
              val target = customSubInput.trim().removePrefix("r/")
              if (target.isNotEmpty()) {
                onSelectSubreddit(target)
                customSubInput = ""
                showSubredditSheet = false
              }
            },
            modifier = Modifier.testTag("go_subreddit_button"),
          ) {
            Text("Go")
          }
        }

        val quickList =
          if (isSignedIn) listOf("home") + pinnedSubreddits else pinnedSubreddits
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(quickList.distinct()) { sub ->
            FilterChip(
              selected = feedState.currentSubreddit.equals(sub, ignoreCase = true),
              onClick = {
                onSelectSubreddit(sub)
                showSubredditSheet = false
              },
              label = { Text(if (sub == "home") "Home" else "r/$sub") },
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
