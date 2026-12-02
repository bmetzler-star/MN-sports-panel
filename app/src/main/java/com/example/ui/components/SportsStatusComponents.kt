package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.GameStatus
import com.example.ui.theme.FinalEmerald
import com.example.ui.theme.FinalEmeraldContainer
import com.example.ui.theme.FinalLossContainer
import com.example.ui.theme.FinalLossCoral
import com.example.ui.theme.FinalNeutralChip
import com.example.ui.theme.FrostSecondary
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.LiveCrimsonContainer
import com.example.ui.theme.ScheduledCyan
import com.example.ui.theme.ScheduledCyanContainer

@Composable
fun rememberSvgImageLoader(): ImageLoader {
  val context = LocalContext.current
  return remember(context) {
    ImageLoader.Builder(context)
      .components { add(SvgDecoder.Factory()) }
      .crossfade(true)
      .build()
  }
}

@Composable
fun LivePulseDot(
  modifier: Modifier = Modifier,
  color: Color = LiveCrimson,
  dotSize: Dp = 8.dp,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.95f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulse_scale",
    )
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.65f,
      targetValue = 0f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "pulse_alpha",
    )

  Box(
    modifier = modifier.size(dotSize * 2),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(dotSize)
          .scale(pulseScale)
          .clip(CircleShape)
          .background(color.copy(alpha = pulseAlpha)),
    )
    Box(
      modifier = Modifier.size(dotSize).clip(CircleShape).background(color),
    )
  }
}

@Composable
fun GameStatusPill(
  status: GameStatus,
  detailText: String? = null,
  didMnWin: Boolean? = null,
  modifier: Modifier = Modifier,
) {
  val (containerColor, borderColor, contentColor, labelText) =
    when (status) {
      GameStatus.LIVE ->
        QuadStyle(
          container = LiveCrimsonContainer,
          border = LiveCrimson.copy(alpha = 0.75f),
          content = IceWhite,
          label =
            if (!detailText.isNullOrBlank()) {
              "${stringResource(R.string.status_live)} • $detailText"
            } else {
              stringResource(R.string.status_live)
            },
        )
      GameStatus.FINAL -> {
        val winSuffix =
          when (didMnWin) {
            true -> " • W"
            false -> " • L"
            null -> ""
          }
        val bg =
          when (didMnWin) {
            true -> FinalEmeraldContainer
            false -> FinalLossContainer
            null -> FinalNeutralChip
          }
        val border =
          when (didMnWin) {
            true -> FinalEmerald.copy(alpha = 0.6f)
            false -> FinalLossCoral.copy(alpha = 0.6f)
            null -> FrostSecondary.copy(alpha = 0.35f)
          }
        val fg =
          when (didMnWin) {
            true -> FinalEmerald
            false -> FinalLossCoral
            null -> IceWhite
          }
        QuadStyle(
          container = bg,
          border = border,
          content = fg,
          label = "${stringResource(R.string.status_final)}$winSuffix",
        )
      }
      GameStatus.SCHEDULED ->
        QuadStyle(
          container = ScheduledCyanContainer,
          border = ScheduledCyan.copy(alpha = 0.5f),
          content = ScheduledCyan,
          label =
            if (!detailText.isNullOrBlank()) {
              "${stringResource(R.string.status_scheduled)} • $detailText"
            } else {
              stringResource(R.string.status_scheduled)
            },
        )
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      when (status) {
        GameStatus.LIVE -> {
          LivePulseDot(dotSize = 6.dp)
          Spacer(modifier = Modifier.width(4.dp))
        }
        GameStatus.FINAL -> {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
        }
        GameStatus.SCHEDULED -> {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(12.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
        }
      }
      Text(
        text = labelText,
        style = MaterialTheme.typography.labelSmall,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private data class QuadStyle(
  val container: Color,
  val border: Color,
  val content: Color,
  val label: String,
)

@Composable
fun TeamLogoBadge(
  logoUrl: String?,
  fallbackMonogram: String,
  contentDescription: String,
  badgeSurface: Color,
  accentColor: Color,
  imageLoader: ImageLoader,
  size: Dp = 52.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val shape = RoundedCornerShape(14.dp)

  Box(
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(badgeSurface.copy(alpha = 0.88f))
        .border(1.5.dp, accentColor.copy(alpha = 0.55f), shape)
        .padding(6.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (!logoUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model =
          ImageRequest.Builder(context)
            .data(logoUrl)
            .crossfade(true)
            .build(),
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size - 12.dp),
        loading = { MonogramFallback(monogram = fallbackMonogram, accentColor = accentColor) },
        error = { MonogramFallback(monogram = fallbackMonogram, accentColor = accentColor) },
      )
    } else {
      MonogramFallback(monogram = fallbackMonogram, accentColor = accentColor)
    }
  }
}

@Composable
fun OpponentMiniLogo(
  logoUrl: String?,
  abbrev: String,
  contentDescription: String,
  imageLoader: ImageLoader,
  size: Dp = 28.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), CircleShape)
        .padding(3.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (!logoUrl.isNullOrBlank()) {
      SubcomposeAsyncImage(
        model = ImageRequest.Builder(context).data(logoUrl).crossfade(true).build(),
        imageLoader = imageLoader,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size - 6.dp),
        loading = {
          Text(
            text = abbrev.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = IceWhite,
            maxLines = 1,
          )
        },
        error = {
          Text(
            text = abbrev.take(3),
            style = MaterialTheme.typography.labelSmall,
            color = IceWhite,
            maxLines = 1,
          )
        },
      )
    } else {
      Text(
        text = abbrev.take(3),
        style = MaterialTheme.typography.labelSmall,
        color = IceWhite,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun MonogramFallback(monogram: String, accentColor: Color) {
  Text(
    text = monogram.take(3),
    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
    color = accentColor,
    maxLines = 1,
  )
}
