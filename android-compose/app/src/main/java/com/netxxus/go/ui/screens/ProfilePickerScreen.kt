package com.netxxus.go.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.AgeRating
import com.netxxus.go.model.Profile
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.components.ProfileAvatarBadge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePickerScreen(
    profiles: List<Profile>,
    activeProfileId: String,
    parentalPin: String,
    onSelectProfile: (String) -> Unit,
    onAddProfile: (String, Color, Boolean, AgeRating, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var pinTarget by remember { mutableStateOf<Profile?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newIsKids by remember { mutableStateOf(false) }
    var newPinProtected by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Cerrar")
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                NetxxusMark(size = 38.dp, showWordmark = true)

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Elegí un perfil", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Cada persona tiene su propia lista y control parental.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    profiles.forEach { profile ->
                        val isActive = profile.id == activeProfileId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                if (profile.pinProtected && !isActive) {
                                    pinTarget = profile
                                    pinInput = ""
                                    pinError = null
                                } else {
                                    onSelectProfile(profile.id)
                                }
                            },
                        ) {
                            Box {
                                ProfileAvatarBadge(
                                    name = profile.name,
                                    bgColor = profile.avatarBg,
                                    size = 90.dp,
                                    modifier = Modifier.border(
                                        width = if (isActive) 3.5.dp else 2.5.dp,
                                        color = if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.65f),
                                        shape = CircleShape,
                                    ),
                                )
                                if (profile.pinProtected) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = "Con PIN",
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(5.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                } else if (profile.isKids) {
                                    Icon(
                                        Icons.Filled.Shield,
                                        contentDescription = "Modo Kids",
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(5.dp),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(profile.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (profile.isKids) "Kids · 7+" else "Máx. ${profile.maxRating.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (profiles.size < 6) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                newName = ""
                                newIsKids = false
                                newPinProtected = false
                                showCreateDialog = true
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Agregar perfil", modifier = Modifier.size(32.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("Agregar perfil", style = MaterialTheme.typography.titleMedium)
                            Text("Nuevo usuario", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // Diálogo PIN parental
    pinTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            title = { Text("PIN parental requerido") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ingresá el PIN de 4 dígitos para entrar a ${target.name}.")
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4) pinInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pinError != null,
                        supportingText = { pinError?.let { Text(it) } },
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == parentalPin) {
                        val id = target.id
                        pinTarget = null
                        onSelectProfile(id)
                    } else {
                        pinError = "PIN incorrecto (demo: $parentalPin)"
                    }
                }) { Text("Ingresar") }
            },
            dismissButton = {
                TextButton(onClick = { pinTarget = null }) { Text("Cancelar") }
            },
        )
    }

    // Diálogo crear perfil
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Nuevo perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Perfil Kids (7+)")
                        Switch(checked = newIsKids, onCheckedChange = { newIsKids = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Proteger con PIN")
                        Switch(checked = newPinProtected, onCheckedChange = { newPinProtected = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        onAddProfile(
                            newName,
                            Color(0xFFA78BFA),
                            newIsKids,
                            if (newIsKids) AgeRating.R7 else AgeRating.R18,
                            newPinProtected,
                        )
                        showCreateDialog = false
                    },
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
