package com.netxxus.go.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.AgeRating
import com.netxxus.go.model.Profile
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.components.ProfileAvatarBadge

/**
 * Pantalla horizontal "¿Quién está viendo?" para Android TV (control remoto D-pad).
 * Inspirada en la estructura de perfiles con anillo blanco de foco y botón "Administrar perfiles".
 */
@Composable
fun TvProfilePickerScreen(
    profiles: List<Profile>,
    activeProfileId: String,
    parentalPin: String,
    onSelectProfile: (String) -> Unit,
    onAddProfile: (String, Color, Boolean, AgeRating, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var manageMode by remember { mutableStateOf(false) }
    var pinTargetProfile by remember { mutableStateOf<Profile?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    TvAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Cabecera con marca Netxxus Go y título
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                NetxxusMark(size = 34.dp, showWordmark = true)
                Text(
                    text = if (manageMode) "Administrar perfiles" else "¿Quién está viendo?",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }

            // Fila horizontal única de avatares con foco blanco D-pad + "Agregar perfil"
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.Top,
            ) {
                profiles.forEach { profile ->
                    val isActive = profile.id == activeProfileId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(124.dp)
                                .tvFocusHighlight(
                                    shape = CircleShape,
                                    focusedScale = 1.12f,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = if (isActive) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                                    borderWidth = 4.dp,
                                    onClick = {
                                        if (!manageMode) {
                                            if (profile.pinProtected && !isActive) {
                                                pinTargetProfile = profile
                                                pinInput = ""
                                                pinError = false
                                            } else {
                                                onSelectProfile(profile.id)
                                            }
                                        }
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ProfileAvatarBadge(
                                name = profile.name,
                                bgColor = profile.avatarBg,
                                size = 114.dp,
                            )
                            if (profile.pinProtected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.8f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Protegido con PIN",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Activo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = Color.White,
                            )
                            if (profile.isKids) {
                                Text(
                                    text = "Modo Kids",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else if (manageMode) {
                                Text(
                                    text = "Máx. ${profile.maxRating.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f),
                                )
                            }
                        }
                    }
                }

                // Círculo "+ Agregar perfil"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .tvFocusHighlight(
                                shape = CircleShape,
                                focusedScale = 1.12f,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                borderWidth = 4.dp,
                                onClick = { showAddDialog = true },
                            )
                            .background(Color(0xFF1F2624)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Agregar perfil",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Text(
                        text = "Agregar perfil",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
            }

            // Botón inferior centrado "Administrar perfiles"
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { manageMode = !manageMode },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Text(
                        text = if (manageMode) "Listo" else "Administrar perfiles",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (!manageMode) {
                    TextButton(
                        onClick = onClose,
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.72f)),
                    ) {
                        Text("Volver")
                    }
                }
            }
        }
    }

    // Diálogo de PIN parental para perfiles protegidos
    pinTargetProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pinTargetProfile = null },
            title = { Text("Ingresá el PIN para ${target.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.take(4); pinError = false },
                        label = { Text("PIN de 4 dígitos") },
                        singleLine = true,
                        isError = pinError,
                    )
                    if (pinError) {
                        Text("PIN incorrecto", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput == parentalPin) {
                        onSelectProfile(target.id)
                        pinTargetProfile = null
                    } else {
                        pinError = true
                    }
                }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { pinTargetProfile = null }) { Text("Cancelar") }
            },
        )
    }

    // Diálogo para agregar un nuevo perfil
    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var isKids by remember { mutableStateOf(false) }
        val swatchColors = listOf(Color(0xFFE14968), Color(0xFF17C98F), Color(0xFF4E79E8), Color(0xFFF5C731))
        var chosenColor by remember { mutableStateOf(swatchColors.first()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nuevo perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        swatchColors.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .tvFocusHighlight(
                                        shape = CircleShape,
                                        focusedScale = 1.15f,
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = if (chosenColor == c) Color.White else Color.Transparent,
                                        onClick = { chosenColor = c },
                                    )
                                    .background(c)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = isKids, onCheckedChange = { isKids = it })
                        Text("Perfil infantil (Modo Kids)")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onAddProfile(
                            name,
                            chosenColor,
                            isKids,
                            if (isKids) AgeRating.R7 else AgeRating.R18,
                            false,
                        )
                        showAddDialog = false
                    },
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") }
            },
        )
    }
}
