package com.kp.p2pvid.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kp.p2pvid.R

private const val GITHUB_URL = "https://github.com/sergiocastrovale/p2pvid"
private const val KOFI_URL = "https://ko-fi.com/sergiocastrovale"

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val uris = LocalUriHandler.current
    // openUri throws if no app can handle the link
    fun open(url: String) {
        runCatching { uris.openUri(url) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("About P2Pvid") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Peer-to-peer video calls between two Android devices on the same Wi-Fi or hotspot. No account, no server, no internet.")
                Spacer(Modifier.height(16.dp))
                Text("Built by Sérgio Castro")
                Spacer(Modifier.height(8.dp))
                LinkRow(painterResource(R.drawable.ic_github), "Github") { open(GITHUB_URL) }
                LinkRow(rememberVectorPainter(Icons.Outlined.AttachMoney), "Support this app") { open(KOFI_URL) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

/** Icon + link, flush with the body text above (TextButton would indent it). */
@Composable
private fun LinkRow(icon: Painter, label: String, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Spacer(Modifier.width(12.dp))
        Text(label, color = color, style = MaterialTheme.typography.labelLarge)
    }
}
