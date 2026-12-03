package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CandyCyanAccent
import com.example.ui.theme.CandyGoldAccent
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumVoid
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextSecondary

@Composable
fun GameOverDialog(
  score: Int,
  bestScore: Int,
  isNewRecord: Boolean,
  maxCombo: Int,
  powerUpsTriggered: Int,
  onRestart: () -> Unit,
) {
  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 380.dp)
          .border(
            width = 2.dp,
            brush = Brush.linearGradient(listOf(CandyPinkPrimary, CandyGoldAccent)),
            shape = RoundedCornerShape(28.dp),
          )
          .testTag("game_over_dialog"),
      shape = RoundedCornerShape(28.dp),
      color = PlumDeep,
      tonalElevation = 12.dp,
    ) {
      Column(
        modifier =
          Modifier.background(
              Brush.verticalGradient(listOf(SurfaceCardElevated, PlumDeep, PlumVoid))
            )
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(listOf(CandyGoldAccent, CandyPinkPrimary))
              ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = PlumVoid,
            modifier = Modifier.size(36.dp),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = stringResource(R.string.game_over_title),
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
          textAlign = TextAlign.Center,
        )

        if (isNewRecord) {
          Spacer(modifier = Modifier.height(6.dp))
          Surface(
            shape = RoundedCornerShape(50),
            color = CandyGoldAccent.copy(alpha = 0.20f),
            modifier = Modifier.border(1.dp, CandyGoldAccent, RoundedCornerShape(50)),
          ) {
            Text(
              text = stringResource(R.string.game_over_new_record),
              style = MaterialTheme.typography.labelSmall,
              color = CandyGoldAccent,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
          text = stringResource(R.string.game_over_final_score),
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
        Text(
          text = score.toString(),
          style = MaterialTheme.typography.displayLarge,
          color = CandyGoldAccent,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.testTag("game_over_score_text"),
        )

        Spacer(modifier = Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GameOverStatCard(
            label = stringResource(R.string.game_over_best_score),
            value = bestScore.toString(),
            icon = Icons.Rounded.EmojiEvents,
            accent = CandyGoldAccent,
            modifier = Modifier.weight(1f),
          )
          GameOverStatCard(
            label = stringResource(R.string.game_over_max_combo),
            value = "${maxOf(1, maxCombo)}x",
            icon = Icons.Rounded.AutoAwesome,
            accent = CandyPinkPrimary,
            modifier = Modifier.weight(1f),
          )
          GameOverStatCard(
            label = stringResource(R.string.game_over_blasters),
            value = powerUpsTriggered.toString(),
            icon = Icons.Rounded.Bolt,
            accent = CandyCyanAccent,
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Button(
          onClick = onRestart,
          modifier =
            Modifier.fillMaxWidth().height(54.dp).testTag("restart_button"),
          shape = RoundedCornerShape(18.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CandyPinkPrimary,
              contentColor = Color.White,
            ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = stringResource(R.string.action_play_again),
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun GameOverStatCard(
  label: String,
  value: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = PlumVoid.copy(alpha = 0.65f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
        maxLines = 1,
      )
    }
  }
}
