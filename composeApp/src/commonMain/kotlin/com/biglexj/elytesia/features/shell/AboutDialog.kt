package com.biglexj.elytesia.features.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.painterResource
import ely_tesia.composeapp.generated.resources.Res
import ely_tesia.composeapp.generated.resources.ely_tesia_icon
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.biglexj.elytesia.update.UpdateChecker
import com.biglexj.elytesia.update.UpdateResult
import kotlinx.coroutines.launch

/**
 * Diálogo de Información "Acerca de la Aplicación" y Apoyo al Autor (Material 3 Expressive).
 * Ancho alineado con el estándar del ecosistema biglexj (660 dp máx. en escritorio, acotado a viewport - 48 dp).
 */
@Composable
fun AboutDialog(
    onDismissRequest: () -> Unit,
    onShowToast: ((String) -> Unit)? = null,
    onShowUpdateModal: ((UpdateResult) -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background.copy(alpha = 0.70f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                ),
            contentAlignment = Alignment.Center
        ) {
            val isLandscapeMobile = maxHeight < 500.dp
            val isDesktop = maxWidth >= 700.dp && !isLandscapeMobile
            val isCompact = !isDesktop
            val maxCustomWidth = (maxWidth - 48.dp).coerceAtLeast(1.dp).coerceAtMost(660.dp)
            val targetWidth = when {
                isDesktop -> maxCustomWidth
                isLandscapeMobile -> (maxWidth * 0.60f).coerceAtMost(maxCustomWidth)
                else -> (maxWidth * 0.80f).coerceAtMost(480.dp).coerceAtMost(maxCustomWidth)
            }

            val maxCustomHeight = if (!isDesktop && !isLandscapeMobile) {
                (maxHeight * 0.70f).coerceAtMost((maxHeight - 40.dp).coerceAtLeast(120.dp))
            } else {
                (maxHeight - 40.dp).coerceAtLeast(120.dp)
            }

            @OptIn(ExperimentalLayoutApi::class)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .width(targetWidth)
                    .heightIn(max = maxCustomHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(3.dp).background(colors.primary))
                    val cardPadding = if (isCompact) 10.dp else 14.dp
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(if (isCompact) 14.dp else 20.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                AboutAccessIcon("info", tint = colors.primary, sizeDp = 18)
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Acerca de Ely-Tesia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Información del producto, licencia y canales oficiales",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onDismissRequest,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Text("×", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceVariant.copy(alpha = 0.35f))
                                .border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .padding(cardPadding),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
                        ) {
                            Image(
                                painterResource(Res.drawable.ely_tesia_icon),
                                contentDescription = "Logo de Ely-Tesia",
                                modifier = Modifier.size(if (isCompact) 48.dp else 56.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Ely-Tesia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Suite de piano virtual y práctica MIDI multiplataforma.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ElyChip("v${UpdateChecker.currentVersion}", colors.primary)
                                    ElyChip("Multiplataforma", Color(0xFF38BDF8))
                                    ElyChip("Licencia MIT", Color(0xFF10B981))
                                    ElyChip("biglexj © 2026", colors.onSurfaceVariant)
                                }
                            }
                        }

                        UpdateCheckerSection(
                            updateState = updateState,
                            isCompact = isCompact,
                            onCheckUpdates = {
                                updateState = UpdateCheckState.Checking
                                scope.launch {
                                    val result = UpdateChecker.checkForUpdates()
                                    updateState = UpdateCheckState.Done(result)
                                    if (result.error == null) {
                                        if (result.isUpdateAvailable) {
                                            if (onShowUpdateModal != null) {
                                                onDismissRequest()
                                                onShowUpdateModal(result)
                                            }
                                        } else if (!result.isDevAhead) {
                                            onShowToast?.invoke("No se han encontrado actualizaciones")
                                        }
                                    }
                                }
                            },
                            onOpenRelease = { url -> runCatching { uriHandler.openUri(url) } }
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f))
                        ) {
                            Box(Modifier.padding(cardPadding)) {
                                EcosystemAboutSupport(
                                    "Ely-Tesia",
                                    "ely-tesia",
                                    "Ely-Tesia",
                                    "MIT",
                                    "Piano y MIDI con Kotlin + Compose Multiplatform."
                                ) { url -> runCatching { uriHandler.openUri(url) } }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElyChip(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

sealed class UpdateCheckState {
    object Idle : UpdateCheckState()
    object Checking : UpdateCheckState()
    data class Done(val result: UpdateResult) : UpdateCheckState()
}

@Composable
private fun UpdateCheckerSection(
    updateState: UpdateCheckState,
    isCompact: Boolean = false,
    onCheckUpdates: () -> Unit,
    onOpenRelease: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val checking = updateState is UpdateCheckState.Checking
    val done = (updateState as? UpdateCheckState.Done)?.result
    val hasError = done?.error != null
    val available = done?.error == null && done?.isUpdateAvailable == true

    val statusText = when {
        checking -> "Buscando actualizaciones…"
        hasError -> "No se pudo comprobar: ${done?.error.orEmpty()}"
        available -> "v${done?.latestVersion.orEmpty()} disponible · fuente oficial"
        done?.isDevAhead == true -> "Versión de desarrollo · publicada v${done.latestVersion}"
        done != null -> "No se han encontrado actualizaciones"
        else -> "Versión instalada · v${UpdateChecker.currentVersion}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.35f))
            .border(1.dp, colors.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(if (isCompact) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AboutAccessIcon("refresh", tint = colors.primary, sizeDp = 15)
                Text(
                    text = "Actualizaciones",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (hasError) colors.error else colors.onSurfaceVariant
            )
        }
        if (available && done != null) {
            Button(
                onClick = { onOpenRelease(done.releaseUrl) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Actualizar")
            }
        } else if (isCompact) {
            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = !checking,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                border = BorderStroke(1.dp, colors.outlineVariant),
                modifier = Modifier.defaultMinSize(minWidth = 42.dp, minHeight = 36.dp)
            ) {
                if (checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary
                    )
                } else {
                    AboutAccessIcon("search", tint = colors.primary, sizeDp = 16)
                }
            }
        } else {
            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = !checking,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Text(if (checking) "Buscando…" else if (hasError) "Reintentar" else "Buscar actualizaciones")
            }
        }
    }
}
