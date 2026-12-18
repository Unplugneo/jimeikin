package com.wanderwildwood.jimeikin.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.text.TextMMD
import com.wanderwildwood.jimeikin.R
import com.wanderwildwood.jimeikin.data.DlnaCast
import com.wanderwildwood.jimeikin.data.DlnaRenderer
import kotlinx.coroutines.launch

/**
 * Where a station plays: this phone, or a speaker on the home network that answered a search.
 *
 * The search runs when the dialog opens and takes about three seconds; it says so meanwhile
 * rather than showing an empty list. While a speaker plays, its volume can be nudged from
 * here, since the phone's own volume keys turn the phone, not the speaker.
 */
@Composable
fun PlayOnDialog(
    playingOn: DlnaRenderer?,
    onPick: (DlnaRenderer) -> Unit,
    onThisPhone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(true) }
    var found by remember { mutableStateOf<List<DlnaRenderer>>(emptyList()) }
    var round by remember { mutableIntStateOf(0) }
    var volume by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(round) {
        searching = true
        found = DlnaCast.discover(context)
        searching = false
    }

    EInkDialog(onDismiss = onDismiss) {
        TextMMD(
            text = stringResource(R.string.play_on_title),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HouseButton(
                label = stringResource(R.string.play_on_phone),
                onClick = onThisPhone,
                on = playingOn == null,
                modifier = Modifier.fillMaxWidth(),
            )
            // The one playing is listed even before the search finds it again.
            val speakers = (listOfNotNull(playingOn) + found).distinctBy { it.udn }
            speakers.forEach { speaker ->
                HouseButton(
                    label = speaker.name,
                    onClick = { onPick(speaker) },
                    on = speaker.udn == playingOn?.udn,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            when {
                searching -> TextMMD(stringResource(R.string.play_on_searching), style = MaterialTheme.typography.bodySmall)
                found.isEmpty() -> {
                    TextMMD(stringResource(R.string.play_on_none), style = MaterialTheme.typography.bodySmall)
                    HouseButton(
                        label = stringResource(R.string.play_on_again),
                        onClick = { round++ },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (playingOn?.renderingControlUrl != null) {
                Spacer(Modifier.height(4.dp))
                TextMMD(
                    text = volume?.let { stringResource(R.string.play_on_volume, it) }
                        ?: stringResource(R.string.play_on_volume_unknown),
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    HouseButton(
                        label = stringResource(R.string.play_on_quieter),
                        onClick = { scope.launch { DlnaCast.nudgeVolume(-VOLUME_STEP)?.let { volume = it } } },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    HouseButton(
                        label = stringResource(R.string.play_on_louder),
                        onClick = { scope.launch { DlnaCast.nudgeVolume(VOLUME_STEP)?.let { volume = it } } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        TextMMD(stringResource(R.string.play_on_note), style = MaterialTheme.typography.labelSmall)
    }
}

/** One press of Quieter or Louder, out of the speaker's 100. */
private const val VOLUME_STEP = 5
