package com.biglexj.elytesia.features.theme


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.biglexj.elytesia.theme.ElyThemeDefinition
import com.biglexj.elytesia.theme.ThemeMode
import com.biglexj.elytesia.theme.toComposeColor
import com.biglexj.elytesia.theme.LocalElyThemeEffects
import com.biglexj.elytesia.theme.isPlatformDynamicColorAvailable

@Composable
internal fun ThemeManagerPanel(
    themes: List<ElyThemeDefinition>,
    selectedThemeId: String,
    colorMode: ThemeMode,
    useDynamicColor: Boolean,
    canImport: Boolean,
    canExport: Boolean,
    onSelect: (String) -> Unit,
    onSelectColorMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onImport: () -> Unit,
    onExport: (ElyThemeDefinition) -> Unit,
    onDelete: (ElyThemeDefinition) -> Unit,
    modifier: Modifier = Modifier
) {
    val expressiveMotion = LocalElyThemeEffects.current.expressiveMotion
    val dynamicColorAvailable = isPlatformDynamicColorAvailable()
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Modo de color",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val showLabels = maxWidth >= 240.dp
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    ThemeMode.AUTO to "Sistema",
                    ThemeMode.LIGHT to "Claro",
                    ThemeMode.DARK to "Oscuro"
                ).forEach { (modeOption, label) ->
                    val active = colorMode == modeOption
                    val containerColor = if (active) colors.primaryContainer else Color.Transparent
                    val contentColor = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
                    val borderColor = if (active) colors.primary else colors.outlineVariant
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(containerColor)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable { onSelectColorMode(modeOption) }
                            .semantics { contentDescription = "Modo $label" }
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColorModeIcon(mode = modeOption, tint = contentColor)
                        if (showLabels) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Text(
            "Tema de la aplicación",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (dynamicColorAvailable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Color dinámico de Interfaz",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Aplica paletas tonales dinámicas (Semilla / Sistema)",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = useDynamicColor, onCheckedChange = onToggleDynamicColor)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onImport,
                enabled = canImport,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Importar", fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { themes.firstOrNull { it.id == selectedThemeId }?.let(onExport) },
                enabled = canExport,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) { Text("Exportar", fontSize = 11.sp, maxLines = 1, softWrap = false) }
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(themes, key = ElyThemeDefinition::id) { theme ->
                val selected = theme.id == selectedThemeId
                val targetContainer = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                val targetBorder = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                val targetContent = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                val containerColor = if (expressiveMotion) animateColorAsState(targetContainer, spring()).value else targetContainer
                val borderColor = if (expressiveMotion) animateColorAsState(targetBorder, spring()).value else targetBorder
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            borderColor,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(theme.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = containerColor,
                        contentColor = targetContent
                    )
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(theme.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = targetContent)
                                Text("${theme.author} · ${theme.license}", fontSize = 9.sp, color = targetContent.copy(alpha = 0.78f))
                            }
                            if (!theme.builtIn) {
                                TextButton(
                                    onClick = { onDelete(theme) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = targetContent)
                                ) { Text("Eliminar", fontSize = 9.sp) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(
                                theme.material.primary, theme.material.secondary, theme.music.leftHand,
                                theme.music.rightHand, theme.music.blackKeyPressed, theme.music.wrongNote
                            ).forEach { hex ->
                                Box(
                                    Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))
                                        .background(hex.toComposeColor())
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                                )
                            }
                        }
                        if (theme.description.isNotBlank()) {
                            Text(theme.description, fontSize = 10.sp, maxLines = 2, color = targetContent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorModeIcon(mode: ThemeMode, tint: Color, sizeDp: Int = 16) {
    val pathData = when (mode) {
        ThemeMode.AUTO -> "M3 4h18v12H3zM8 20h8M12 16v4"
        ThemeMode.LIGHT -> "M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"
        ThemeMode.DARK -> "M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79Z"
    }
    val vector = remember(mode) {
        ImageVector.Builder(mode.name, sizeDp.dp, sizeDp.dp, 24f, 24f)
            .addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f
            )
            .build()
    }
    Icon(vector, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
}
