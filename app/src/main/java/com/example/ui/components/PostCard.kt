package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.FeedDensity
import com.example.data.model.RedditPost

@Composable
fun PostCard(
  post: RedditPost,
  density: FeedDensity,
  isSignedIn: Boolean,
  onPostClick: (RedditPost) -> Unit,
  onSubredditClick: (String) -> Unit,
  onUpvote: (RedditPost) -> Unit,
  onDownvote: (RedditPost) -> Unit,
  onBookmark: (RedditPost) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  ElevatedCard(
    modifier =
      modifier
        .fillMaxWidth()
        .testTag("post_card_${post.id}")
        .clickable { onPostClick(post) },
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
      ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier =
        Modifier.padding(
          horizontal = 16.dp,
          vertical = if (density == FeedDensity.COMPACT) 12.dp else 16.dp,
        )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          modifier = Modifier.clickable { onSubredditClick(post.subreddit) },
        ) {
          Text(
            text = post.subredditPrefixed,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }

        Text(
          text = "u/${post.author} · ${formatTimeAgo(post.createdUtc)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        if (post.strippedTrackerCount > 0) {
          Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = "Trackers stripped",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "-${post.strippedTrackerCount}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(if (density == FeedDensity.COMPACT) 8.dp else 10.dp))

      when (density) {
        FeedDensity.COMPACT -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              PostFlairAndBadges(post)
              Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
              if (!post.isSelf && post.domain.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = post.domain,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
            val thumb = post.previewImageUrl ?: post.thumbnailUrl
            if (thumb != null) {
              AsyncImage(
                model = thumb,
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier
                    .size(76.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
              )
            }
          }
        }

        FeedDensity.EDITORIAL -> {
          PostFlairAndBadges(post)
          Text(
            text = post.title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (post.selftext.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = post.selftext,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!post.isSelf && post.domain.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            ExternalDomainChip(
              domain = post.domain,
              onClick = { openCleanUrl(context, post.cleanUrl) },
            )
          }
        }

        FeedDensity.COZY -> {
          PostFlairAndBadges(post)
          Text(
            text = post.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (post.selftext.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = post.selftext,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val imageUrl = post.previewImageUrl
          if (imageUrl != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .aspectRatio(16f / 10f)
                  .clip(MaterialTheme.shapes.small)
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh),
              contentAlignment = Alignment.Center,
            ) {
              AsyncImage(
                model = imageUrl,
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth(),
              )
              if (post.isVideo) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.PlayCircle,
                    contentDescription = "Video post",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp).size(32.dp),
                  )
                }
              }
            }
          } else if (!post.isSelf && post.domain.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            ExternalDomainChip(
              domain = post.domain,
              onClick = { openCleanUrl(context, post.cleanUrl) },
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      PostActionBar(
        post = post,
        isSignedIn = isSignedIn,
        onUpvote = { onUpvote(post) },
        onDownvote = { onDownvote(post) },
        onCommentClick = { onPostClick(post) },
        onBookmarkClick = { onBookmark(post) },
        onShareClick = { shareCleanPost(context, post.title, post.cleanUrl.ifBlank { post.permalink }) },
      )
    }
  }
}

@Composable
private fun PostFlairAndBadges(post: RedditPost) {
  if (post.flairText.isNullOrBlank() && !post.isNsfw && !post.isStickied) return
  Row(
    modifier = Modifier.padding(bottom = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (post.isStickied) {
      BadgeTag(
        label = "Pinned",
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
      )
    }
    if (post.isNsfw) {
      BadgeTag(
        label = "18+",
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
    if (!post.flairText.isNullOrBlank()) {
      BadgeTag(
        label = post.flairText,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}

@Composable
private fun BadgeTag(
  label: String,
  containerColor: androidx.compose.ui.graphics.Color,
  contentColor: androidx.compose.ui.graphics.Color,
) {
  Surface(
    shape = MaterialTheme.shapes.extraSmall,
    color = containerColor,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}

@Composable
private fun ExternalDomainChip(
  domain: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.Link,
        contentDescription = "External link",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = domain,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      Icon(
        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
        contentDescription = "Open link",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
fun PostActionBar(
  post: RedditPost,
  isSignedIn: Boolean,
  onUpvote: () -> Unit,
  onDownvote: () -> Unit,
  onCommentClick: () -> Unit,
  onBookmarkClick: () -> Unit,
  onShareClick: () -> Unit,
) {
  val upColor by
    animateColorAsState(
      targetValue =
        if (post.userVote == 1) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      label = "upvote_color",
    )
  val downColor by
    animateColorAsState(
      targetValue =
        if (post.userVote == -1) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      label = "downvote_color",
    )

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    if (isSignedIn) {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onUpvote,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("upvote_btn_${post.id}"),
          ) {
            Icon(
              imageVector =
                if (post.userVote == 1) Icons.Filled.ArrowUpward else Icons.Outlined.ArrowUpward,
              contentDescription = "Upvote",
              tint = upColor,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = formatCompactNumber(post.score),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color =
              when (post.userVote) {
                1 -> MaterialTheme.colorScheme.primary
                -1 -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.onSurface
              },
          )
          IconButton(
            onClick = onDownvote,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("downvote_btn_${post.id}"),
          ) {
            Icon(
              imageVector =
                if (post.userVote == -1) Icons.Filled.ArrowDownward else Icons.Outlined.ArrowDownward,
              contentDescription = "Downvote",
              tint = downColor,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    } else {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Text(
          text = "${formatCompactNumber(post.score)} pts",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(50))
          .clickable(onClick = onCommentClick)
          .testTag("comments_btn_${post.id}"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Outlined.Comment,
          contentDescription = "Comments",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(17.dp),
        )
        Text(
          text = formatCompactNumber(post.numComments),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onBookmarkClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("bookmark_btn_${post.id}"),
      ) {
        Icon(
          imageVector =
            if (post.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = if (post.isSaved) "Remove bookmark" else "Bookmark post",
          tint =
            if (post.isSaved) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(2.dp))
      IconButton(
        onClick = onShareClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("share_btn_${post.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Share,
          contentDescription = "Share clean link",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
