package com.biglexj.elytesia.features.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun AboutAccessIcon(name: String, tint: Color = LocalContentColor.current, sizeDp: Int = 16) {
    if (name == "web") {
        val brand = remember {
            ImageVector.Builder("biglexj-web", sizeDp.dp, sizeDp.dp, 84f, 120f)
                .addPath(
                    pathData = PathParser().parsePathString("M17,4.887C20.09,3.103 23.91,3.103 27,4.887L73.5,31.734C78.753,34.767 82,40.39 82,46.456L82,79.381C82,82.236 80.472,84.882 78,86.309L54.25,100.021C54.022,100.153 53.763,100.222 53.5,100.222C52.677,100.222 52,99.545 52,98.722L52,60.928C52,56.646 49.708,52.677 46,50.536L5.5,27.153C3.337,25.904 2,23.589 2,21.091L2,19.321C2,15.752 3.91,12.444 7,10.66L17,4.887Z").toNodes(),
                    fill = SolidColor(Color.Black),
                )
                .addPath(
                    pathData = PathParser().parsePathString("M43.5,72.38C43.956,72.116 44.473,71.978 45,71.978C46.646,71.978 48,73.332 48,74.978L48,97.552C48,100.05 46.663,102.366 44.5,103.614L22.913,116.078C20.819,117.286 18.444,117.922 16.027,117.922C8.47,117.922 2.252,111.704 2.252,104.147C2.252,99.233 4.882,94.677 9.138,92.219L43.5,72.38Z").toNodes(),
                    fill = SolidColor(Color.Black),
                )
                .addPath(
                    pathData = PathParser().parsePathString("M2,40.488C2,39.281 2.993,38.288 4.2,38.288C4.586,38.288 4.966,38.39 5.3,38.583L26.167,50.631C29.773,52.712 32.002,56.572 32.002,60.736C32.002,64.9 29.773,68.76 26.167,70.841L5.3,82.889C4.966,83.082 4.586,83.184 4.2,83.184C2.993,83.184 2,82.191 2,80.984L2,40.488Z").toNodes(),
                    fill = SolidColor(Color.Black),
                )
                .build()
        }
        Icon(brand, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
        return
    }
    val data = when (name) {
        "heart" -> "M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.6a5.5 5.5 0 0 0 0-7.8Z"
        "coffee" -> "M18 8h1a3 3 0 1 1 0 6h-1M3 8h15v9a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4ZM6 1v3m4-3v3m4-3v3"
        "github" -> "M9 19c-4.3 1.3-4.3-2.2-6-2.7m12 5v-3.9a3.4 3.4 0 0 0-.9-2.6c3-.3 6.2-1.5 6.2-6.8A5.3 5.3 0 0 0 19 4.3a4.9 4.9 0 0 0-.1-3.7S17.7.2 15 2a12.7 12.7 0 0 0-6 0C6.3.2 5.1.6 5.1.6A4.9 4.9 0 0 0 5 4.3a5.3 5.3 0 0 0-1.4 3.7c0 5.3 3.2 6.5 6.2 6.8a3.4 3.4 0 0 0-.8 2.6v3.9"
        "bug" -> "M9 3l1 3m5-3-1 3M6 13H2m20 0h-4M6 9 3 7m15 2 3-2M6 17l-3 3m15-3 3 3M12 8v12m-6-9a6 6 0 0 1 12 0v4a6 6 0 0 1-12 0Z"
        "shield" -> "M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Zm-4-10 3 3 5-6"
        "info" -> "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Zm0-10v4m0-8h.01"
        "refresh" -> "M21 12a9 9 0 1 1-2.64-6.36M21 3v6h-6"
        "search" -> "M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16Zm10 2-4.35-4.35"
        else -> "M15 3h6v6m0-6L10 14M9 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-4"
    }
    val image = remember(data) {
        ImageVector.Builder(name, sizeDp.dp, sizeDp.dp, 24f, 24f)
            .addPath(pathData = PathParser().parsePathString(data).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f)
            .build()
    }
    Icon(image, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
}

/** Distribución de apoyo oficial alineada con Prisma Upscaler. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EcosystemAboutSupport(appName: String, appId: String, repository: String,
    license: String, technical: String, openUrl: (String) -> Unit) {
    var showLicense by remember { mutableStateOf(false) }
    val pink = Color(0xFFEC4899)
    val amber = Color(0xFFF59E0B)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AboutAccessIcon("heart", tint = pink, sizeDp = 15)
            Text("Apoyo Oficial & Canales de la Comunidad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "$appName es un proyecto abierto de biglexj. Si te resulta útil, puedes apoyar su desarrollo continuo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BoxWithConstraints {
            val card: @Composable (Modifier, String, Color, String, String, String) -> Unit = { modifier, icon, accent, title, note, url ->
                Row(
                    modifier = modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                        .clickable { openUrl(url) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AboutAccessIcon(icon, tint = accent, sizeDp = 17)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    AboutAccessIcon("external", tint = MaterialTheme.colorScheme.onSurfaceVariant, sizeDp = 13)
                }
            }
            if (maxWidth >= 480.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    card(Modifier.weight(1f), "heart", pink, "Donaciones Oficiales", "Yape, Plin y transferencias directas", "https://www.biglexj.com/donaciones")
                    card(Modifier.weight(1f), "coffee", amber, "Buy Me a Coffee", "Apoyo para café y servidores", "https://buymeacoffee.com/biglexj")
                }
            } else {
                val compactCard: @Composable (Modifier, String, Color, String, String, String) -> Unit = { modifier, icon, accent, title, note, url ->
                    Column(
                        modifier = modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                            .clickable { openUrl(url) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AboutAccessIcon(icon, tint = accent, sizeDp = 14)
                            }
                            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    compactCard(Modifier.weight(1f), "heart", pink, "Donaciones", "Yape, Plin y más", "https://www.biglexj.com/donaciones")
                    compactCard(Modifier.weight(1f), "coffee", amber, "Coffee", "Café y servidores", "https://buymeacoffee.com/biglexj")
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(Triple("web", "biglexj.com", "https://biglexj.com/desarrollo/$appId"),
                Triple("github", "@biglexj", "https://github.com/biglexj"),
                Triple("external", "Repositorio", "https://github.com/biglexj/$repository"),
                Triple("bug", "Reportar", "https://github.com/biglexj/$repository/issues")).forEach { (icon, label, url) ->
                OutlinedButton(
                    onClick = { openUrl(url) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    AboutAccessIcon(icon, sizeDp = 14); Spacer(Modifier.width(5.dp)); Text(label)
                }
            }
        }
        TextButton(onClick = { showLicense = !showLicense }) {
            AboutAccessIcon("shield", sizeDp = 15); Spacer(Modifier.width(6.dp))
            Text(if (showLicense) "Ocultar licencia e información técnica" else "Licencia e información técnica")
        }
        if (showLicense) Text("$appName · $license · biglexj. $technical", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
