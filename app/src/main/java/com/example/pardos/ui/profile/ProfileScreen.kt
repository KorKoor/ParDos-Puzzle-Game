package com.korkoor.pardos.ui.profile

import com.korkoor.pardos.ui.prestige.tint
import com.korkoor.pardos.ui.design.ToyTextField
import com.korkoor.pardos.ui.design.ToyButton
import com.korkoor.pardos.ui.design.ToyTextButton
import com.korkoor.pardos.ui.design.pardosBackdrop
import com.korkoor.pardos.ui.design.SectionLabel
import com.korkoor.pardos.ui.design.Navy
import androidx.compose.foundation.border
import com.korkoor.pardos.ui.design.wobble
import com.korkoor.pardos.ui.design.lighten
import com.korkoor.pardos.ui.design.JellyCard
import com.korkoor.pardos.ui.design.ToyAlertDialog
import com.korkoor.pardos.ui.design.JellySurface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.korkoor.pardos.i18n.Text
import com.korkoor.pardos.ui.design.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.korkoor.pardos.data.local.ProfileManager
import com.korkoor.pardos.domain.model.UserProfile
import com.korkoor.pardos.domain.model.Record
import com.korkoor.pardos.ui.game.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit = {},
    onRecords: () -> Unit = {},
    onSettings: () -> Unit = {},
    onPrestige: () -> Unit = {},
    gameViewModel: GameViewModel = viewModel()
) {
    val context = LocalContext.current
    val profileManager = remember { ProfileManager(context) }

    var profile by remember { mutableStateOf(profileManager.getProfile()) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showBannerDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    // ESTADOS PARA LA VITRINA DE RÉCORDS
    val savedRecords by gameViewModel.allRecords.collectAsState(initial = emptyList())
    var showRecordSelector by remember { mutableStateOf(false) }
    var activeSlot by remember { mutableIntStateOf(0) }

    // ESTADO PARA EL RANKING
    var fullRanking by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    // Cargar amigos y armar el ranking al entrar
    LaunchedEffect(Unit) {
        profileManager.getFriendsProfiles { amigos ->
            val todos = amigos.toMutableList()
            todos.add(profile)
            // El podio es de prestigio: trofeos, colección, campaña y torre cuentan
            val ordenados = todos.sortedWith(compareByDescending<UserProfile> { it.prestige }.thenByDescending { it.playerLevel })
            fullRanking = ordenados
        }
    }

    // --- PALETA ZEN ---
    val fondoBeige = Color(0xFFFFFBF5)
    val cafeProfundo = com.korkoor.pardos.ui.design.Navy
    val cafeSuave = com.korkoor.pardos.ui.design.Navy.copy(alpha = 0.55f)
    val cremaPuro = Color(0xFFFFFFFF)
    val terracota = com.korkoor.pardos.ui.design.Terracotta
    val verdeMenta = com.korkoor.pardos.ui.design.Sage
    val dorado = com.korkoor.pardos.ui.design.Gold

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pardosBackdrop()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Brush.verticalGradient(listOf(cafeSuave.copy(alpha = 0.15f), Color.Transparent)))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // --- HEADER ---
            com.korkoor.pardos.ui.design.PardosTopBar(
                title = "Mi perfil",
                eyebrow = "Tu espacio zen",
                onBack = onBack,
                horizontalPadding = 0.dp,
                trailing = {
                    JellySurface(onClick = onSettings, shape = CircleShape, color = Color.White, shadowElevation = 6.dp, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Ajustes", tint = cafeProfundo)
                        }
                    }
                }
            )
            Spacer(Modifier.height(4.dp))

            AccountCard(onChanged = { profile = profileManager.getProfile() })
            Spacer(Modifier.height(16.dp))

            // --- PERFIL CARD PRINCIPAL ---
            JellySurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(36.dp),
                color = cremaPuro,
                shadowElevation = 20.dp,
                border = BorderStroke(1.dp, cafeSuave.copy(alpha = 0.1f))
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Banner del perfil con el avatar y su marco asomando por abajo
                    ProfileHero(
                        bannerId = profile.bannerId, avatarId = profile.avatarId,
                        onAvatarClick = { showAvatarDialog = true },
                        overlay = {
                            Row(
                                Modifier.align(Alignment.TopEnd).padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                JellySurface(
                                    onClick = { showBannerDialog = true }, shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.88f), shadowElevation = 4.dp
                                ) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Palette, null, tint = cafeProfundo, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("BANNER", fontSize = 10.sp, fontWeight = FontWeight.Black, color = cafeProfundo, letterSpacing = 1.sp)
                                    }
                                }
                                JellySurface(
                                    onClick = { showAvatarDialog = true }, shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.88f), shadowElevation = 4.dp
                                ) {
                                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Face, null, tint = cafeProfundo, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("AVATAR", fontSize = 10.sp, fontWeight = FontWeight.Black, color = cafeProfundo, letterSpacing = 1.sp)
                                    }
                                }
                            }
                        }
                    )
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp).padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // Nombre
                    JellySurface(
                        onClick = { showNameDialog = true },
                        color = cafeSuave.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.name, fontSize = 28.sp, fontWeight = FontWeight.Black, color = cafeProfundo)
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(Icons.Rounded.Edit, null, tint = cafeSuave, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    PrestigeMini(profile, onPrestige)
                    Spacer(modifier = Modifier.height(18.dp))

                    // Barra de XP
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                            Text("Nivel ${profile.playerLevel}", fontWeight = FontWeight.Black, color = verdeMenta, fontSize = 16.sp)
                            Text("${profile.currentXp} / ${profile.xpToNextLevel} XP", fontWeight = FontWeight.Bold, color = cafeSuave, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = if (profile.xpToNextLevel > 0) profile.currentXp.toFloat() / profile.xpToNextLevel.toFloat() else 0f,
                            modifier = Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(20.dp)),
                            color = verdeMenta, trackColor = fondoBeige
                        )
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 🔥 NUEVO: SECCIÓN DE ESTADÍSTICAS (RACHAS) 🔥
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Whatshot, // Fuego
                    title = "RACHA ACTUAL",
                    value = if (profile.currentStreak == 1) "1 día" else "${profile.currentStreak} días",
                    color = terracota
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.EmojiEvents, // Copa/Trofeo
                    title = "MEJOR RACHA",
                    value = if (profile.bestStreak == 1) "1 día" else "${profile.bestStreak} días",
                    color = dorado
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- SECCIÓN DE INSIGNIAS ---
            val prefs = context.getSharedPreferences("pardos_profile", android.content.Context.MODE_PRIVATE)
            val influencerUnlocked = prefs.getBoolean("badge_influencer_unlocked", false)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                BadgeItem(Icons.Rounded.Group, "Social", profile.friendsUids.isNotEmpty(), terracota)
                BadgeItem(Icons.Rounded.LocalFireDepartment, "Constante", profile.currentStreak >= 5, dorado)
                BadgeItem(Icons.Rounded.RecordVoiceOver, "Influencer", influencerUnlocked, Color(0xFF6C63FF))
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Acceso a los récords (antes estaba en la barra inferior del menú)
            JellySurface(
                onClick = onRecords,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Leaderboard, null, tint = terracota)
                    Spacer(Modifier.width(12.dp))
                    Text("Ver todos mis récords", fontWeight = FontWeight.Black, color = cafeProfundo, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, null, tint = cafeSuave)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))

            // Vitrina de cartas: lo mejor de tu colección, a la vista de tus amigos
            com.korkoor.pardos.ui.collection.CardShowcase()
            Spacer(modifier = Modifier.height(24.dp))

            // 🔥 SECCIÓN: VITRINA DE GLORIA 🔥
            SectionLabel("Vitrina de gloria", Modifier.align(Alignment.Start).padding(start = 4.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                profile.pinnedRecords.forEachIndexed { index, record ->
                    RecordSlot(
                        recordText = record,
                        color = when(index) {
                            0 -> terracota
                            1 -> verdeMenta
                            else -> Color(0xFF6C63FF)
                        },
                        modifier = Modifier.weight(1f),
                        onClick = {
                            activeSlot = index
                            showRecordSelector = true
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 🔥 SECCIÓN: RANKING ZEN 🔥
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionLabel("Podio de amigos", Modifier.padding(start = 4.dp))
                Icon(Icons.Rounded.Leaderboard, null, tint = terracota)
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (fullRanking.size <= 1) {
                JellySurface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = cremaPuro,
                    shadowElevation = 8.dp
                ) {
                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.korkoor.pardos.ui.design.CozyIcon(com.korkoor.pardos.ui.design.CozyKind.CROWN, Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Estás en 1er lugar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cafeProfundo)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("¡Invita amigos con tu código para que empiece la competencia!", textAlign = TextAlign.Center, fontSize = 12.sp, color = cafeSuave)
                    }
                }
            } else {
                JellySurface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 40.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = cremaPuro,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, cafeSuave.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        fullRanking.take(5).forEachIndexed { index, user ->
                            RankingRow(
                                rank = index + 1,
                                user = user,
                                isMe = user.uid == profile.uid,
                                cafeProfundo = cafeProfundo,
                                cafeSuave = cafeSuave
                            )
                        }
                    }
                }
            }
        }
    }

    // --- DIÁLOGOS ---
    if (showAvatarDialog) {
        AvatarSelectorDialog(
            currentAvatarId = profile.avatarId,
            onAvatarSelected = { nuevoId ->
                val profileConId = profileManager.getProfile().copy(avatarId = nuevoId)
                profileManager.saveProfile(profileConId)
                profile = profileConId
                showAvatarDialog = false
            },
            onDismissRequest = { showAvatarDialog = false }
        )
    }

    if (showBannerDialog) {
        BannerSelectorDialog(
            currentBannerId = profile.bannerId,
            avatarId = profile.avatarId,
            onBannerSelected = { id ->
                val updated = profileManager.getProfile().copy(bannerId = id)
                profileManager.saveProfile(updated)
                profile = updated
            },
            onDismissRequest = { showBannerDialog = false }
        )
    }

    if (showNameDialog) {
        var tempName by remember { mutableStateOf(profile.name) }
        ToyAlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = Color.White,
            title = { Text("Tu Identidad Zen", fontWeight = FontWeight.Black, color = com.korkoor.pardos.ui.design.Navy) },
            text = {
                ToyTextField(
                    value = tempName,
                    onValueChange = { if (it.length <= 15) tempName = it },
                    placeholder = "Tu nombre...",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                ToyTextButton(onClick = {
                    val profileConId = profileManager.getProfile().copy(name = tempName)
                    profileManager.saveProfile(profileConId)
                    profile = profileConId
                    showNameDialog = false
                }) { Text("GUARDAR", fontWeight = FontWeight.Black, color = Color(0xFFE07A5F)) }
            }
        )
    }

    // DIÁLOGO SELECTOR DE RÉCORDS PARA VITRINA
    if (showRecordSelector) {
        ToyAlertDialog(
            onDismissRequest = { showRecordSelector = false },
            containerColor = Color.White,
            title = { Text("Elegir para Vitrina", fontWeight = FontWeight.Black) },
            text = {
                if (savedRecords.isEmpty()) {
                    Text("Aún no tienes récords guardados.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(savedRecords) { rec ->
                            ListItem(
                                headlineContent = {
                                    Text("${rec.score} PTS", fontWeight = FontWeight.Bold)
                                },
                                supportingContent = {
                                    Text("Modo ${rec.mode}")
                                },
                                modifier = Modifier.clickable {
                                    val formattedText = "${rec.score} PTS\n${rec.mode}"
                                    profileManager.pinRecordToSlot(activeSlot, formattedText)
                                    profile = profileManager.getProfile()
                                    showRecordSelector = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ToyTextButton(onClick = { showRecordSelector = false }) {
                    Text("CANCELAR", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// 🔥 COMPONENTE DE ESTADÍSTICAS (RACHA)
@Composable
fun StatCard(modifier: Modifier, icon: ImageVector, title: String, value: String, color: Color) {
    JellySurface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, color.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Black, color = com.korkoor.pardos.ui.design.Navy)
            Spacer(modifier = Modifier.height(2.dp))
            Text(title, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.Gray, letterSpacing = 1.sp)
        }
    }
}

// COMPONENTE DE LA FILA DEL RANKING
@Composable
fun RankingRow(rank: Int, user: UserProfile, isMe: Boolean, cafeProfundo: Color, cafeSuave: Color) {
    val bgColor = if (isMe) Color(0xFF81B29A).copy(alpha = 0.1f) else Color.Transparent
    val borderColor = if (isMe) Color(0xFF81B29A) else Color.Transparent

    val (medalIcon, medalTint) = when (rank) {
        1 -> Icons.Rounded.EmojiEvents to Color(0xFFFFD700) // Oro
        2 -> Icons.Rounded.EmojiEvents to Color(0xFFC0C0C0) // Plata
        3 -> Icons.Rounded.EmojiEvents to Color(0xFFCD7F32) // Bronce
        else -> Icons.Rounded.StarBorder to cafeSuave.copy(alpha = 0.5f)
    }

    JellySurface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Número / Medalla
            Box(modifier = Modifier.width(30.dp), contentAlignment = Alignment.Center) {
                if (rank <= 3) {
                    Icon(medalIcon, contentDescription = null, tint = medalTint, modifier = Modifier.size(24.dp))
                } else {
                    Text("$rank", fontSize = 16.sp, fontWeight = FontWeight.Black, color = cafeSuave)
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Avatar en pequeño
            AvatarImage(user.avatarId, modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFF5F5F5))
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Nombre y (Tú)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = cafeProfundo, maxLines = 1)
                    if (isMe) {
                        Spacer(Modifier.width(6.dp))
                        JellySurface(color = Color(0xFF81B29A), shape = RoundedCornerShape(8.dp)) {
                            Text("TÚ", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                val t = com.korkoor.pardos.domain.prestige.ProfileTitles.byId(user.titleId)
                Text(t.name, fontSize = 10.sp, color = t.tint(), fontWeight = FontWeight.Bold)
            }

            // Prestigio (con su rango) y Platino
            if (user.platinum) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFF8E9AC4), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            com.korkoor.pardos.ui.prestige.RankDot(com.korkoor.pardos.domain.prestige.PrestigeRank.forScore(user.prestige), 20.dp)
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PRESTIGIO", fontSize = 8.sp, fontWeight = FontWeight.Black, color = cafeSuave)
                Text("${user.prestige}", fontSize = 18.sp, fontWeight = FontWeight.Black, color = cafeProfundo)
            }
        }
    }
}

@Composable
fun BadgeItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, unlocked: Boolean, activeColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.TopEnd) {
            JellyCard(
                modifier = Modifier.size(70.dp).then(if (unlocked) Modifier.wobble(2.5f, 2600) else Modifier),
                shape = CircleShape,
                fill = if (unlocked) activeColor.lighten(0.80f) else Color(0xFFEFE9DD),
                lip = if (unlocked) activeColor.copy(alpha = 0.55f) else Color(0xFFD6CCB8),
                lipHeight = 5.dp
            ) {
                Box(
                    Modifier.fillMaxSize().padding(5.dp)
                        .border(2.dp, if (unlocked) activeColor.copy(alpha = 0.7f) else Color(0xFFCBBFA8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (unlocked) activeColor else Navy.copy(alpha = 0.22f),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            if (!unlocked) {
                Box(
                    Modifier.size(22.dp).background(Navy.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp)) }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = if (unlocked) Navy else Navy.copy(alpha = 0.35f),
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun RecordSlot(
    recordText: String,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    JellySurface(
        onClick = onClick,
        modifier = modifier.height(90.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(
            2.dp,
            if (recordText.isEmpty()) Color.LightGray.copy(alpha = 0.3f) else color.copy(alpha = 0.4f)
        ),
        shadowElevation = 6.dp
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
            if (recordText.isEmpty()) {
                Icon(Icons.Rounded.Add, null, tint = Color.LightGray.copy(alpha = 0.6f))
            } else {
                Text(
                    text = recordText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = color,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

/** Rango, título y puntos de prestigio de un vistazo (toca para ver todo). */
@Composable
private fun PrestigeMini(profile: UserProfile, onClick: () -> Unit) {
    val rank = com.korkoor.pardos.domain.prestige.PrestigeRank.forScore(profile.prestige)
    val title = com.korkoor.pardos.domain.prestige.ProfileTitles.byId(profile.titleId)
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF241547), Color(0xFF3A2570))))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.korkoor.pardos.ui.prestige.RankBadge(rank, 52.dp, animate = false)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(rank.title.uppercase(), fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.sp)
            Text(title.name, fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD36E))
            Text("${profile.prestige} puntos de prestigio", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.65f))
        }
        if (profile.platinum) Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFBBCBF2), modifier = Modifier.size(26.dp))
        Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.7f))
    }
}
