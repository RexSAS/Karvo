package com.karvo.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karvo.R
import com.karvo.ui.theme.AlpineTile

/** Opens the share sheet with a message about Karvo and its link, to edit before sending. */
private fun shareKarvo(context: Context) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_karvo_message))
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
fun ShareKarvoButton(modifier: Modifier = Modifier, onShared: () -> Unit = {}) {
    val context = LocalContext.current
    val gold = accentGold()
    Button(
        onClick = { shareKarvo(context); onShared() },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = if (gold.luminance() > .4f) Color(0xFF2B1C00) else Color.White),
    ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.share_karvo))
    }
}

/** The card in Settings. */
@Composable
fun ShareKarvoCard() {
    AlpineTile(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Kevin(KevinPose.Idle, Modifier.width(84.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.share_karvo_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.share_karvo_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ShareKarvoButton(Modifier.fillMaxWidth())
        }
    }
}
