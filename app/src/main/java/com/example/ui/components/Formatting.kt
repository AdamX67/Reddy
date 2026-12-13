package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlin.math.abs

fun formatCompactNumber(value: Int): String {
  val absVal = abs(value)
  return when {
    absVal >= 1_000_000 -> String.format("%.1fm", value / 1_000_000f)
    absVal >= 1_000 -> String.format("%.1fk", value / 1_000f)
    else -> value.toString()
  }
}

fun formatCompactCount(value: Long): String {
  return when {
    value >= 1_000_000 -> String.format("%.1fm", value / 1_000_000f)
    value >= 1_000 -> String.format("%.1fk", value / 1_000f)
    else -> value.toString()
  }
}

fun formatTimeAgo(createdUtcSeconds: Long): String {
  if (createdUtcSeconds <= 0L) return "now"
  val nowSec = System.currentTimeMillis() / 1000L
  val diff = (nowSec - createdUtcSeconds).coerceAtLeast(0L)
  return when {
    diff < 60 -> "${diff}s"
    diff < 3_600 -> "${diff / 60}m"
    diff < 86_400 -> "${diff / 3_600}h"
    diff < 2_592_000 -> "${diff / 86_400}d"
    diff < 31_536_000 -> "${diff / 2_592_000}mo"
    else -> "${diff / 31_536_000}y"
  }
}

fun openCleanUrl(context: Context, url: String) {
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
  }
}

fun shareCleanPost(context: Context, title: String, url: String) {
  val sendIntent =
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, title)
      putExtra(Intent.EXTRA_TEXT, "$title\n$url")
    }
  context.startActivity(Intent.createChooser(sendIntent, "Share clean link"))
}
