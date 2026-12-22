package com.netxxus.go.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.CastDevice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastSheet(
    devices: List<CastDevice>,
    activeDeviceId: String?,
    onSelectDevice: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.Cast, null, tint = MaterialTheme.colorScheme.primary)
                Text("Transmitir a pantalla", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(4.dp))
            devices.forEach { dev ->
                val connected = dev.id == activeDeviceId
                ListItem(
                    headlineContent = { Text(dev.name) },
                    supportingContent = {
                        Text(
                            if (connected) "Transmitiendo ahora"
                            else if (dev.available) dev.room
                            else "No disponible"
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.Tv, null) },
                    trailingContent = { if (connected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable(enabled = dev.available) {
                        onSelectDevice(if (connected) null else dev.id)
                    },
                )
            }
            if (activeDeviceId != null) {
                OutlinedButton(
                    onClick = { onSelectDevice(null) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Desconectar transmisión")
                }
            }
        }
    }
}
