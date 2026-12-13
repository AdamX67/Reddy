package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AuthSession
import com.example.data.model.CornerStyle
import com.example.data.model.FeedDensity
import com.example.data.model.FontScalePreset
import com.example.data.model.PaletteStyle
import com.example.data.model.RedditPost
import com.example.data.model.ThemeCustomization
import com.example.data.model.ThemeMode
import com.example.ui.components.PostCard
import com.example.ui.components.formatCompactNumber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileStudioScreen(
  authSession: AuthSession,
  customization: ThemeCustomization,
  localBookmarks: List<RedditPost>,
  savedPosts: List<RedditPost>,
  isSavedLoading: Boolean,
  onLoginClick: () -> Unit,
  onBrowseWithoutAccountClick: () -> Unit,
  onSignOutClick: () -> Unit,
  onLoadSavedPosts: () -> Unit,
  onOpenPost: (RedditPost) -> Unit,
  onSelectSubreddit: (String) -> Unit,
  onUpvote: (RedditPost) -> Unit,
  onDownvote: (RedditPost) -> Unit,
  onBookmark: (RedditPost) -> Unit,
  onUpdateThemeMode: (ThemeMode) -> Unit,
  onUpdatePalette: (PaletteStyle) -> Unit,
  onUpdateDensity: (FeedDensity) -> Unit,
  onUpdateCornerStyle: (CornerStyle) -> Unit,
  onUpdateFontScale: (FontScalePreset) -> Unit,
) {
  var showRemoteSaved by remember { mutableStateOf(false) }
  var showLocalBookmarks by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        ElevatedCard(shape = MaterialTheme.shapes.large) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            if (authSession.isSignedIn) {
              val account = authSession.account
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                if (account?.iconUrl != null) {
                  AsyncImage(
                    model = account.iconUrl,
                    contentDescription = account.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                  )
                } else {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = account?.let { "u/${it.username}" } ?: "Logged in (Session Active)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      if (account != null)
                        "${formatCompactNumber(account.totalKarma)} karma · ${formatCompactNumber(account.linkKarma)} post · ${formatCompactNumber(account.commentKarma)} comment"
                      else "WebView session cookies active",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                OutlinedButton(
                  onClick = {
                    showRemoteSaved = !showRemoteSaved
                    if (showRemoteSaved) onLoadSavedPosts()
                  },
                  modifier = Modifier.weight(1f).testTag("toggle_saved_posts_button"),
                ) {
                  Icon(Icons.Outlined.BookmarkBorder, contentDescription = null)
                  Spacer(modifier = Modifier.size(6.dp))
                  Text(if (showRemoteSaved) "Hide Saved" else "Reddit Saved")
                }

                OutlinedButton(
                  onClick = onSignOutClick,
                  modifier = Modifier.weight(1f).testTag("sign_out_button"),
                ) {
                  Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Log Out")
                }
              }
            } else {
              Text(
                text = "Reddit Session Login",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "Log in directly via Reddit's web page inside an in-app WebView using session cookies — zero API keys or developer accounts needed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Button(
                onClick = onLoginClick,
                modifier = Modifier.fillMaxWidth().testTag("reddit_webview_login_button"),
              ) {
                Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text("Log in to Reddit")
              }

              OutlinedButton(
                onClick = onBrowseWithoutAccountClick,
                modifier = Modifier.fillMaxWidth().testTag("browse_without_account_button"),
              ) {
                Text(
                  if (authSession.browseWithoutAccount) "Browsing Without Account (Active)"
                  else "Browse without account",
                )
              }
            }
          }
        }
      }

      // On-device local bookmarks card (works with or without account)
      item {
        ElevatedCard(shape = MaterialTheme.shapes.medium) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Device Bookmarks (${localBookmarks.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Stored locally on your device — no login required.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = { showLocalBookmarks = !showLocalBookmarks },
                modifier = Modifier.testTag("toggle_local_bookmarks_button"),
              ) {
                Text(if (showLocalBookmarks) "Hide" else "View")
              }
            }
          }
        }
      }

      if (showLocalBookmarks) {
        if (localBookmarks.isEmpty()) {
          item {
            Text(
              text = "No bookmarks yet. Tap the bookmark icon on any post to save it locally.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(localBookmarks, key = { "local_${it.id}" }) { post ->
            PostCard(
              post = post,
              density = customization.feedDensity,
              isSignedIn = authSession.isSignedIn,
              onPostClick = onOpenPost,
              onSubredditClick = onSelectSubreddit,
              onUpvote = onUpvote,
              onDownvote = onDownvote,
              onBookmark = onBookmark,
            )
          }
        }
      }

      if (showRemoteSaved && authSession.isSignedIn) {
        item {
          Text(
            text = "Your Reddit Account Saved Posts",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        if (isSavedLoading) {
          item {
            Box(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator()
            }
          }
        } else if (savedPosts.isEmpty()) {
          item {
            Text(
              text = "No saved posts found on your Reddit account.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(savedPosts, key = { "saved_${it.id}" }) { post ->
            PostCard(
              post = post,
              density = customization.feedDensity,
              isSignedIn = authSession.isSignedIn,
              onPostClick = onOpenPost,
              onSubredditClick = onSelectSubreddit,
              onUpvote = onUpvote,
              onDownvote = onDownvote,
              onBookmark = onBookmark,
            )
          }
        }
      }

      // Material You Customization Studio
      item {
        ElevatedCard(shape = MaterialTheme.shapes.large) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.ColorLens,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Material You Studio",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text(
                text = "Color Palette",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                PaletteStyle.entries.forEach { palette ->
                  val selected = customization.paletteStyle == palette
                  val swatchColor =
                    when (palette) {
                      PaletteStyle.DYNAMIC -> MaterialTheme.colorScheme.primary
                      PaletteStyle.TERRACOTTA -> Color(0xFFB33D1B)
                      PaletteStyle.SAGE -> Color(0xFF2E6B3E)
                      PaletteStyle.COBALT -> Color(0xFF1B5FA7)
                      PaletteStyle.LAVENDER -> Color(0xFF6B4FA2)
                    }
                  Surface(
                    shape = MaterialTheme.shapes.small,
                    color =
                      if (selected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier =
                      Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onUpdatePalette(palette) }
                        .testTag("palette_${palette.name.lowercase()}"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        contentAlignment = Alignment.Center,
                      ) {
                        if (selected) {
                          Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                          )
                        }
                      }
                      Text(
                        text = palette.label,
                        style = MaterialTheme.typography.labelMedium,
                      )
                    }
                  }
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Surface Mode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                  FilterChip(
                    selected = customization.themeMode == mode,
                    onClick = { onUpdateThemeMode(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Feed Layout",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedDensity.entries.forEach { density ->
                  FilterChip(
                    selected = customization.feedDensity == density,
                    onClick = { onUpdateDensity(density) },
                    label = { Text(density.label) },
                    modifier = Modifier.testTag("density_${density.name.lowercase()}"),
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Corner Roundness",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CornerStyle.entries.forEach { corner ->
                  FilterChip(
                    selected = customization.cornerStyle == corner,
                    onClick = { onUpdateCornerStyle(corner) },
                    label = { Text(corner.label) },
                    modifier = Modifier.testTag("corner_${corner.name.lowercase()}"),
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Shantell Sans Text Scale",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontScalePreset.entries.forEach { scale ->
                  FilterChip(
                    selected = customization.fontScale == scale,
                    onClick = { onUpdateFontScale(scale) },
                    label = { Text(scale.label) },
                    modifier = Modifier.testTag("font_scale_${scale.name.lowercase()}"),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
