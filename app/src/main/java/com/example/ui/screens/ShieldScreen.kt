package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LifetimeShieldStats
import com.example.data.model.AdBlockRuleConfig
import com.example.data.model.BlockedItemLog

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldScreen(
  rules: AdBlockRuleConfig,
  lifetimeStats: LifetimeShieldStats,
  sessionBlockedCount: Int,
  sessionTrackersStripped: Int,
  blockedLogs: List<BlockedItemLog>,
  onToggleSponsored: (Boolean) -> Unit,
  onToggleAdDomains: (Boolean) -> Unit,
  onToggleStripTrackers: (Boolean) -> Unit,
  onToggleAutoMod: (Boolean) -> Unit,
  onAddKeyword: (String) -> Unit,
  onRemoveKeyword: (String) -> Unit,
  onAddDomain: (String) -> Unit,
  onRemoveDomain: (String) -> Unit,
  onClearLog: () -> Unit,
) {
  var keywordInput by remember { mutableStateOf("") }
  var domainInput by remember { mutableStateOf("") }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        ElevatedCard(shape = MaterialTheme.shapes.large) {
          Column {
            Image(
              painter = painterResource(id = R.drawable.img_shield_hero),
              contentDescription = "Ad-free reading shield illustration",
              contentScale = ContentScale.Crop,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(150.dp)
                  .clip(MaterialTheme.shapes.medium),
            )
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Outlined.VerifiedUser,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Ad & Tracker Shield",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text =
                  "Every feed request is scrubbed before rendering to strip promoted listings, ad domains, and URL tracking tags.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(14.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ShieldMetricPill(
                  label = "Sponsored Blocked",
                  value = "${lifetimeStats.totalAdsBlocked}",
                  sublabel = "+$sessionBlockedCount this session",
                  modifier = Modifier.weight(1f),
                )
                ShieldMetricPill(
                  label = "Trackers Stripped",
                  value = "${lifetimeStats.totalTrackersStripped}",
                  sublabel = "+$sessionTrackersStripped this session",
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      item {
        ElevatedCard(shape = MaterialTheme.shapes.medium) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Filtering Rules",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            RuleSwitchRow(
              title = "Block Sponsored & Promoted Posts",
              subtitle = "Removes native promoted listings & ad flairs from all feeds",
              checked = rules.blockSponsoredPosts,
              onCheckedChange = onToggleSponsored,
              testTag = "switch_block_sponsored",
            )
            RuleSwitchRow(
              title = "Block Ad Network Domains",
              subtitle = "Drops posts linking to known ad & click-tracking hosts",
              checked = rules.blockAdDomains,
              onCheckedChange = onToggleAdDomains,
              testTag = "switch_block_ad_domains",
            )
            RuleSwitchRow(
              title = "Strip Tracking Parameters",
              subtitle = "Removes utm_*, rdt, share_id, and ref tags from shared links",
              checked = rules.stripTrackingParams,
              onCheckedChange = onToggleStripTrackers,
              testTag = "switch_strip_trackers",
            )
            RuleSwitchRow(
              title = "Hide AutoModerator Posts",
              subtitle = "Filters pinned AutoModerator threads from feed listings",
              checked = rules.blockAutoModerator,
              onCheckedChange = onToggleAutoMod,
              testTag = "switch_block_automod",
            )
          }
        }
      }

      item {
        ElevatedCard(shape = MaterialTheme.shapes.medium) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Custom Muted Keywords & Domains",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = keywordInput,
                onValueChange = { keywordInput = it },
                placeholder = { Text("Mute keyword (e.g. giveaway)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("mute_keyword_input"),
              )
              FilledTonalButton(
                onClick = {
                  onAddKeyword(keywordInput)
                  keywordInput = ""
                },
                modifier = Modifier.testTag("add_keyword_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add keyword")
              }
            }

            if (rules.mutedKeywords.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                rules.mutedKeywords.forEach { kw ->
                  InputChip(
                    selected = true,
                    onClick = { onRemoveKeyword(kw) },
                    label = { Text(kw) },
                    trailingIcon = {
                      Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove $kw",
                        modifier = Modifier.size(16.dp),
                      )
                    },
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = domainInput,
                onValueChange = { domainInput = it },
                placeholder = { Text("Mute domain (e.g. spam.example)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("mute_domain_input"),
              )
              FilledTonalButton(
                onClick = {
                  onAddDomain(domainInput)
                  domainInput = ""
                },
                modifier = Modifier.testTag("add_domain_button"),
              ) {
                Icon(Icons.Filled.Add, contentDescription = "Add domain")
              }
            }

            if (rules.mutedDomains.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                rules.mutedDomains.forEach { dom ->
                  InputChip(
                    selected = true,
                    onClick = { onRemoveDomain(dom) },
                    label = { Text(dom) },
                    trailingIcon = {
                      Icon(
                        Icons.Filled.Close,
                        contentDescription = "Remove $dom",
                        modifier = Modifier.size(16.dp),
                      )
                    },
                  )
                }
              }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Recent Shield Log (${blockedLogs.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          if (blockedLogs.isNotEmpty()) {
            TextButton(onClick = onClearLog) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
              Spacer(modifier = Modifier.size(4.dp))
              Text("Clear")
            }
          }
        }
      }

      if (blockedLogs.isEmpty()) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  "No sponsored posts intercepted in this session yet — your feeds are clean!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(blockedLogs, key = { "${it.id}_${it.timestampMillis}" }) { log ->
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${log.subreddit} · ${log.domain}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                  shape = MaterialTheme.shapes.extraSmall,
                  color = MaterialTheme.colorScheme.errorContainer,
                ) {
                  Text(
                    text = log.reason.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = log.titlePreview,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ShieldMetricPill(
  label: String,
  value: String,
  sublabel: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Text(
        text = sublabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
      )
    }
  }
}

@Composable
private fun RuleSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
