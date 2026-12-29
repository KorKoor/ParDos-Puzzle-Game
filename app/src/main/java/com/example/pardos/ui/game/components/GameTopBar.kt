package com.korkoor.pardos.ui.game.components

import com.korkoor.pardos.ui.design.JellySurface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import com.korkoor.pardos.i18n.Text
import com.korkoor.pardos.ui.design.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.korkoor.pardos.R

// ✅ IMPORTANTE: Importamos el Enum que definimos en BoardDisplay
import com.korkoor.pardos.ui.game.components.ShapeType

@Composable
fun GameTopBar(
    selectedShapeType: String,
    onShapeSelected: (String) -> Unit,
    onBackToMenu: () -> Unit,
    uiScale: Float = 1f,
    modifier: Modifier = Modifier
) {
    val controlScale = uiScale.coerceIn(0.8f, 1.1f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp * controlScale, vertical = 6.dp * controlScale),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            // Pasamos la forma seleccionada actual
            ShapeSelector(selectedShapeType, onShapeSelected, controlScale)
        }

        Spacer(modifier = Modifier.width(6.dp * controlScale))

        MuteButton(controlScale)
        Spacer(modifier = Modifier.width(8.dp * controlScale))

        // Botón de Salir
        JellySurface(
            color = Color(0xFFE07A5F).copy(alpha = 0.15f),
            shape = CircleShape,
            modifier = Modifier
                .size(48.dp * controlScale)
                .zIndex(10f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE07A5F).copy(alpha = 0.2f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        onClick = onBackToMenu
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close_game),
                    tint = Color(0xFFE07A5F),
                    modifier = Modifier.size(20.dp * controlScale)
                )
            }
        }
    }
}

/** Silencio rápido: apaga (o enciende) efectos y música a la vez, sin salir de la partida. */
@Composable
private fun MuteButton(uiScale: Float) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember { com.korkoor.pardos.data.local.SettingsManager(context) }
    val sound by settings.soundEnabled.collectAsState()
    val music by settings.musicEnabled.collectAsState()
    val on = sound || music
    JellySurface(
        color = Color.White.copy(alpha = 0.85f),
        shape = CircleShape,
        modifier = Modifier.size(48.dp * uiScale).zIndex(10f),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.korkoor.pardos.ui.design.Navy.copy(alpha = 0.06f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = {
                        val turnOn = !on
                        settings.setSound(turnOn)
                        settings.setMusic(turnOn)
                        if (turnOn) com.korkoor.pardos.audio.GameAudio.play(com.korkoor.pardos.audio.Sfx.UI_ON)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (on) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = if (on) "Silenciar" else "Activar sonido",
                tint = if (on) com.korkoor.pardos.ui.design.Navy.copy(alpha = 0.7f) else Color(0xFFE07A5F),
                modifier = Modifier.size(20.dp * uiScale)
            )
        }
    }
}

@Composable
private fun ShapeSelector(current: String, onShapeSelected: (String) -> Unit, uiScale: Float) {
    var expanded by remember { mutableStateOf(false) }

    // ✅ CORRECCIÓN: Usamos 'ShapeType.entries' para obtener la lista real de formas.
    // Esto asegura que los nombres ("Cuadrado", "Hexágono") coincidan exactamente con BoardDisplay.
    val shapes = ShapeType.entries

    Box {
        JellySurface(
            onClick = { expanded = true },
            color = Color.White.copy(alpha = 0.85f),
            shape = RoundedCornerShape(20.dp * uiScale),
            shadowElevation = 4.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, com.korkoor.pardos.ui.design.Navy.copy(alpha = 0.05f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp * uiScale, vertical = 8.dp * uiScale),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Category,
                    contentDescription = null,
                modifier = Modifier.size(16.dp * uiScale),
                    tint = Color(0xFF81B29A)
                )
                Spacer(Modifier.width(8.dp * uiScale))

                // Mostramos el nombre actual
                Text(
                    text = current.uppercase(),
                    fontWeight = FontWeight.ExtraBold,
                    color = com.korkoor.pardos.ui.design.Navy,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )

                Spacer(Modifier.width(4.dp * uiScale))
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp * uiScale),
                    tint = com.korkoor.pardos.ui.design.Navy.copy(alpha = 0.4f)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(20.dp))
                .padding(4.dp)
        ) {
            shapes.forEach { shapeEnum ->
                val shapeName = shapeEnum.displayName // "Cuadrado", "Hexágono", etc.

                DropdownMenuItem(
                    text = {
                        Text(
                            text = shapeName,
                            color = if (current == shapeName) Color(0xFF81B29A) else com.korkoor.pardos.ui.design.Navy,
                            fontWeight = if (current == shapeName) FontWeight.Black else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        if (current == shapeName) {
                            Box(Modifier.size(6.dp).background(Color(0xFF81B29A), CircleShape))
                        }
                    },
                    onClick = {
                        // ✅ ENVIAMOS EL NOMBRE CORRECTO AL VIEWMODEL/SCREEN
                        onShapeSelected(shapeName)
                        expanded = false
                    }
                )
            }
        }
    }
}
