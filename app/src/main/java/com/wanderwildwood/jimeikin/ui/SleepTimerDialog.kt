package com.wanderwildwood.jimeikin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.jimeikin.R
import com.wanderwildwood.jimeikin.playback.SleepClock

/**
 * The sleep timer's choices: off, or pause the music in 30, 60 or 90 minutes. One tap sets it
 * and closes. The one in force is filled; choosing a time again starts it over from now.
 */
@Composable
fun SleepTimerDialog(minutesLeft: Int?, onChoose: (Int?) -> Unit, onDismiss: () -> Unit) {
    EInkDialog(onDismiss = onDismiss) {
        TextMMD(
            text = stringResource(R.string.player_sleep_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        TextMMD(
            text = if (minutesLeft == null) stringResource(R.string.player_sleep_explain)
            else stringResource(R.string.player_sleep_running, minutesLeft),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SleepClock.CHOICES.forEach { minutes ->
                HouseButton(
                    label = stringResource(R.string.player_sleep_choice, minutes),
                    onClick = { onChoose(minutes) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            HouseButton(
                label = stringResource(R.string.player_sleep_off),
                onClick = { onChoose(null) },
                on = minutesLeft == null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
