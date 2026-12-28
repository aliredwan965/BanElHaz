package com.bankelhazz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bankelhazz.data.BoardData
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.GameState
import com.bankelhazz.model.LogEntry
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.Player
import com.bankelhazz.model.PlayerType
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType
import com.bankelhazz.model.TurnPhase
import com.bankelhazz.model.WinCondition
import com.bankelhazz.ui.components.AnimatedLuxuryDice
import com.bankelhazz.ui.components.ArabFlagBadge
import com.bankelhazz.ui.components.BankElHazzEmblem
import com.bankelhazz.ui.components.BuildingTierBadge
import com.bankelhazz.ui.theme.BankColors

private enum class TileEdge { BOTTOM, RIGHT, TOP, LEFT, CORNER }

@Composable
fun GameBoardScreen(
    state: GameState,
    isDiceRolling: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onTileClick: (Tile) -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var logExpanded by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Background)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Main 34-tile board container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(BankColors.Background)
                .border(1.2.dp, BankColors.Border, RoundedCornerShape(12.dp))
        ) {
            LuxuryBoardPerimeter(
                state = state,
                isDiceRolling = isDiceRolling,
                onRollDice = onRollDice,
                onEndTurn = onEndTurn,
                onTileClick = onTileClick,
                onOpenManageAssets = onOpenManageAssets,
                onOpenRules = onOpenRules,
                onOpenSettings = onOpenSettings,
                logExpanded = logExpanded,
                onToggleLog = { logExpanded = !logExpanded }
            )
        }

        // Collapsible Event Log sidebar ("سجل الحركات")
        AnimatedVisibility(visible = logExpanded) {
            EventLogSidebar(
                logs = state.logs,
                turnNumber = state.turnNumber,
                onCollapse = { logExpanded = false },
                modifier = Modifier
                    .width(188.dp)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun LuxuryBoardPerimeter(
    state: GameState,
    isDiceRolling: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onTileClick: (Tile) -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    logExpanded: Boolean,
    onToggleLog: () -> Unit
) {
    // Explicit physical LTR layout ONLY for exact counter-clockwise perimeter coordinates
    // (Bottom-Left = Index 0, Bottom = 1..9 L->R, Bottom-Right = 10, Right = 11..16 B->T,
    //  Top-Right = 17, Top = 18..26 R->L, Top-Left = 27, Left = 28..33 T->B).
    // Every tile's internal text and the Center Arena restore strict RTL!
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
        ) {
            val boardW = maxWidth
            val boardH = maxHeight

            val cornerW = boardW * 0.125f
            val tileW = (boardW - cornerW * 2f) / 9f
            val cornerH = boardH * 0.165f
            val tileH = (boardH - cornerH * 2f) / 6f

            // Render all 34 tiles in their exact physical coordinates
            BoardData.tiles.forEach { tile ->
                val (x, y, w, h, edge) = tilePlacement(
                    index = tile.index,
                    boardW = boardW,
                    boardH = boardH,
                    cornerW = cornerW,
                    cornerH = cornerH,
                    tileW = tileW,
                    tileH = tileH
                )

                val playersHere = state.players.filter { !it.isBankrupt && it.position == tile.index }
                val propState = state.properties[tile.index]
                val owner = propState?.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
                val isHighlighted = state.highlightedTileIndex == tile.index

                Box(
                    modifier = Modifier
                        .offset(x = x, y = y)
                        .size(width = w, height = h)
                        .padding(1.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        BoardTileView(
                            tile = tile,
                            edge = edge,
                            owner = owner,
                            buildingTier = propState?.buildingTier ?: BuildingTier.NONE,
                            isMortgaged = propState?.isMortgaged == true,
                            isHighlighted = isHighlighted,
                            playersHere = playersHere,
                            clubPot = if (tile.type == TileType.CLUB && state.settings.clubFinesPotEnabled) state.clubFinesPot else 0,
                            onClick = { onTileClick(tile) }
                        )
                    }
                }
            }

            // Center Arena inside the perimeter (75% width x 67% height)
            Box(
                modifier = Modifier
                    .offset(x = cornerW, y = cornerH)
                    .size(width = boardW - cornerW * 2f, height = boardH - cornerH * 2f)
                    .padding(6.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CenterArenaContent(
                        state = state,
                        isDiceRolling = isDiceRolling,
                        onRollDice = onRollDice,
                        onEndTurn = onEndTurn,
                        onOpenManageAssets = onOpenManageAssets,
                        onOpenRules = onOpenRules,
                        onOpenSettings = onOpenSettings,
                        logExpanded = logExpanded,
                        onToggleLog = onToggleLog
                    )
                }
            }
        }
    }
}

private data class TilePlacement(
    val x: Dp,
    val y: Dp,
    val w: Dp,
    val h: Dp,
    val edge: TileEdge
)

private fun tilePlacement(
    index: Int,
    boardW: Dp,
    boardH: Dp,
    cornerW: Dp,
    cornerH: Dp,
    tileW: Dp,
    tileH: Dp
): TilePlacement {
    return when (index) {
        // Index 0: Bottom-Left Corner (البداية)
        0 -> TilePlacement(0.dp, boardH - cornerH, cornerW, cornerH, TileEdge.CORNER)

        // Bottom Row (Left to Right, indices 1..9)
        in 1..9 -> {
            val col = index - 1
            TilePlacement(cornerW + tileW * col, boardH - cornerH, tileW, cornerH, TileEdge.BOTTOM)
        }

        // Index 10: Bottom-Right Corner (السجن)
        10 -> TilePlacement(boardW - cornerW, boardH - cornerH, cornerW, cornerH, TileEdge.CORNER)

        // Right Column (Bottom to Top, indices 11..16)
        in 11..16 -> {
            val rowFromTop = 5 - (index - 11)
            TilePlacement(boardW - cornerW, cornerH + tileH * rowFromTop, cornerW, tileH, TileEdge.RIGHT)
        }

        // Index 17: Top-Right Corner (قطار الشرق السريع)
        17 -> TilePlacement(boardW - cornerW, 0.dp, cornerW, cornerH, TileEdge.CORNER)

        // Top Row (Right to Left, indices 18..26)
        in 18..26 -> {
            val colFromLeft = 8 - (index - 18)
            TilePlacement(cornerW + tileW * colFromLeft, 0.dp, tileW, cornerH, TileEdge.TOP)
        }

        // Index 27: Top-Left Corner (نادي الحظ)
        27 -> TilePlacement(0.dp, 0.dp, cornerW, cornerH, TileEdge.CORNER)

        // Left Column (Top to Bottom, indices 28..33)
        else -> {
            val rowFromTop = index - 28
            TilePlacement(0.dp, cornerH + tileH * rowFromTop, cornerW, tileH, TileEdge.LEFT)
        }
    }
}

@Composable
private fun BoardTileView(
    tile: Tile,
    edge: TileEdge,
    owner: Player?,
    buildingTier: BuildingTier,
    isMortgaged: Boolean,
    isHighlighted: Boolean,
    playersHere: List<Player>,
    clubPot: Int,
    onClick: () -> Unit
) {
    val borderColor = when {
        isHighlighted -> BankColors.Gold
        owner != null -> Color(owner.tokenStyle.hexColor).copy(alpha = 0.72f)
        else -> BankColors.Border
    }
    val borderWidth = if (isHighlighted) 1.8.dp else 0.8.dp
    val bgColor = if (isHighlighted) Color(0xFF28241C) else BankColors.Surface

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        // Group color strip facing inward for cities
        tile.colorGroup?.let { group ->
            val groupColor = Color(group.hexColor)
            when (edge) {
                TileEdge.BOTTOM -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .align(Alignment.TopCenter)
                        .background(groupColor)
                )
                TileEdge.TOP -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .align(Alignment.BottomCenter)
                        .background(groupColor)
                )
                TileEdge.LEFT -> Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(5.dp)
                        .align(Alignment.CenterStart) // RTL Start = Right edge (inward)
                        .background(groupColor)
                )
                TileEdge.RIGHT -> Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(5.dp)
                        .align(Alignment.CenterEnd) // RTL End = Left edge (inward)
                        .background(groupColor)
                )
                TileEdge.CORNER -> Unit
            }
        }

        // Tile body content
        val contentPadding = when (edge) {
            TileEdge.BOTTOM -> PaddingValues(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp)
            TileEdge.TOP -> PaddingValues(top = 2.dp, bottom = 6.dp, start = 2.dp, end = 2.dp)
            TileEdge.LEFT -> PaddingValues(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
            TileEdge.RIGHT -> PaddingValues(start = 2.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
            TileEdge.CORNER -> PaddingValues(3.dp)
        }

        if (tile.type == TileType.CITY) {
            val isSideColumn = edge == TileEdge.LEFT || edge == TileEdge.RIGHT
            if (isSideColumn) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = tile.name,
                            color = BankColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            lineHeight = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMortgaged) "مرهون" else "${tile.price} ج",
                            color = if (isMortgaged) BankColors.Danger else BankColors.GoldLight,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 7.5.sp,
                            lineHeight = 8.5.sp
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tile.flag?.let { ArabFlagBadge(flag = it, width = 15.dp, height = 10.dp) }
                        if (buildingTier != BuildingTier.NONE) {
                            BuildingTierBadge(tier = buildingTier, compact = true)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tile.flag?.let { ArabFlagBadge(flag = it, width = 14.dp, height = 9.dp) }
                        if (buildingTier != BuildingTier.NONE) {
                            BuildingTierBadge(tier = buildingTier, compact = true)
                        }
                    }
                    Text(
                        text = tile.name,
                        color = BankColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isMortgaged) "مرهون" else "${tile.price} ج",
                        color = if (isMortgaged) BankColors.Danger else BankColors.GoldLight,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 7.2.sp,
                        lineHeight = 8.sp
                    )
                }
            }
        } else {
            // Corner or special neutral slate tile
            val (icon, tint) = specialTileIcon(tile.type)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tile.name,
                    tint = tint,
                    modifier = Modifier.size(if (edge == TileEdge.CORNER) 15.dp else 12.dp)
                )
                Text(
                    text = tile.name,
                    color = BankColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (edge == TileEdge.CORNER) 8.2.sp else 7.5.sp,
                    lineHeight = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val sub = when {
                    clubPot > 0 -> "$clubPot ج"
                    tile.isPurchasable -> if (isMortgaged) "مرهون" else "${tile.price} ج"
                    tile.type == TileType.START -> "+200 ج"
                    else -> ""
                }
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        color = if (isMortgaged) BankColors.Danger else BankColors.Gold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        lineHeight = 8.sp
                    )
                }
            }
        }

        // Owner dot badge at top-end corner
        if (owner != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(owner.tokenStyle.hexColor))
                    .border(0.6.dp, Color.White, CircleShape)
            )
        }

        // Player tokens standing on this tile
        if (playersHere.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy((-3).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                playersHere.forEach { p ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(p.tokenStyle.hexColor))
                            .border(1.2.dp, BankColors.Background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = p.tokenStyle.symbol,
                            color = BankColors.Background,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

private fun specialTileIcon(type: TileType): Pair<ImageVector, Color> = when (type) {
    TileType.START -> Icons.Default.Flag to BankColors.Success
    TileType.JAIL -> Icons.Default.Lock to BankColors.Danger
    TileType.TRAIN_UTILITY -> Icons.Default.DirectionsTransit to BankColors.Gold
    TileType.GAS_UTILITY -> Icons.Default.LocalGasStation to BankColors.Gold
    TileType.CLUB -> Icons.Default.Weekend to BankColors.Success
    TileType.LUCK_CARD -> Icons.Default.AutoAwesome to BankColors.Gold
    TileType.COURT_CARD -> Icons.Default.Gavel to BankColors.CourtAccent
    TileType.CARD_CHOICE -> Icons.Default.Style to BankColors.GoldLight
    TileType.CITY -> Icons.Default.Apartment to BankColors.Gold
}

@Composable
private fun CenterArenaContent(
    state: GameState,
    isDiceRolling: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    logExpanded: Boolean,
    onToggleLog: () -> Unit
) {
    val activePlayer = state.currentPlayer
    val isHumanTurn = activePlayer.type == PlayerType.HUMAN && state.winnerId == null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF15181D))
            .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Bar: Emblem + Quick Tools (Rules, Settings, Log Toggle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BankElHazzEmblem(compact = true)
                if (state.settings.clubFinesPotEnabled && state.clubFinesPot > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x22F59E0B))
                            .border(0.8.dp, BankColors.Gold, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "نادي الحظ: ${state.clubFinesPot} جنيه",
                            color = BankColors.GoldLight,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TopMiniIconButton(Icons.Default.Apartment, "المباني والأملاك", enabled = isHumanTurn, onClick = onOpenManageAssets)
                TopMiniIconButton(Icons.AutoMirrored.Filled.MenuBook, "القوانين", onClick = onOpenRules)
                TopMiniIconButton(Icons.Default.Settings, "الإعدادات", onClick = onOpenSettings)
                TopMiniIconButton(
                    icon = if (logExpanded) Icons.Default.ChevronLeft else Icons.Default.History,
                    desc = "سجل الحركات",
                    onClick = onToggleLog
                )
            }
        }

        // Middle Area: Left/Right Split — Scoreboard ("رأس المال") + Compact Player Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Sleek Minimal "رأس المال" Scoreboard Panel
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BankColors.Surface)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("رأس المال", color = BankColors.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    val targetLabel = if (state.settings.winCondition == WinCondition.TARGET_WEALTH) {
                        "المستهدف: ${state.settings.targetWealth} جنيه"
                    } else {
                        "آخر لاعب غير مفلس"
                    }
                    Text(targetLabel, color = BankColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }

                state.players.forEach { p ->
                    val target = state.settings.targetWealth.coerceAtLeast(1)
                    val rawProgress = if (state.settings.winCondition == WinCondition.TARGET_WEALTH) {
                        (p.cash.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    } else {
                        if (p.isBankrupt) 0f else 1f
                    }
                    val animProgress by animateFloatAsState(
                        targetValue = rawProgress,
                        animationSpec = tween(350),
                        label = "progress_${p.id}"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = p.name,
                                color = if (p.isBankrupt) BankColors.TextMuted else BankColors.TextPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = if (p.id == activePlayer.id) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (p.isBankrupt) "مفلس" else "${p.cash} جنيه",
                                color = if (p.isBankrupt) BankColors.Danger else BankColors.GoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = Color(p.tokenStyle.hexColor),
                            trackColor = BankColors.Background
                        )
                    }
                }
            }

            // Compact Player Profile Cards Grid
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                state.players.forEach { p ->
                    val isCurrent = p.id == activePlayer.id && state.winnerId == null
                    val ownedCount = state.properties.values.count { it.ownerId == p.id }
                    CompactPlayerCard(
                        player = p,
                        ownedCount = ownedCount,
                        isCurrentTurn = isCurrent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom Control Deck: Circular Turn Indicator + 3D Animated Dice + Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BankColors.Surface)
                .border(1.dp, BankColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Circular turn indicator ("دور [PlayerName]")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(activePlayer.tokenStyle.hexColor).copy(alpha = 0.22f))
                        .border(2.dp, Color(activePlayer.tokenStyle.hexColor), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activePlayer.tokenStyle.symbol,
                        color = Color(activePlayer.tokenStyle.hexColor),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column {
                    Text(
                        text = "دور ${activePlayer.name}",
                        color = BankColors.GoldLight,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val statusHint = when {
                        activePlayer.type == PlayerType.AI -> "يفكر الذكاء الاصطناعي..."
                        state.phase == TurnPhase.MOVING -> "جارٍ التحرك..."
                        state.hasExtraTurn && state.phase == TurnPhase.POST_ACTION -> "دبل! لديك دور إضافي"
                        state.phase == TurnPhase.POST_ACTION -> "يمكنك البناء أو إنهاء الدور"
                        else -> "اضغط لرمي النرد"
                    }
                    Text(
                        text = statusHint,
                        color = BankColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            // 3D Animated Dice (1 or 2 dice dynamically)
            AnimatedLuxuryDice(
                values = state.lastDiceValues,
                isRolling = isDiceRolling,
                dieSize = 32.dp
            )

            // Primary Action Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isHumanTurn && state.phase == TurnPhase.POST_ACTION && state.pendingAction == PendingAction.None) {
                    OutlinedButton(
                        onClick = onOpenManageAssets,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, BankColors.Gold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.GoldLight),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("المباني", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onEndTurn,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BankColors.Gold,
                            contentColor = BankColors.Background
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (state.hasExtraTurn) "دور إضافي!" else "إنهاء الدور",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Button(
                        onClick = onRollDice,
                        enabled = isHumanTurn && state.phase == TurnPhase.WAITING_FOR_ROLL && state.pendingAction == PendingAction.None && !isDiceRolling,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BankColors.Gold,
                            contentColor = BankColors.Background,
                            disabledContainerColor = BankColors.Border,
                            disabledContentColor = BankColors.TextMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("ارمِ النرد", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPlayerCard(
    player: Player,
    ownedCount: Int,
    isCurrentTurn: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = Color(player.tokenStyle.hexColor)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isCurrentTurn) accent.copy(alpha = 0.14f) else BankColors.Surface)
            .border(
                width = if (isCurrentTurn) 1.4.dp else 0.8.dp,
                color = if (isCurrentTurn) accent else BankColors.Border,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f))
                    .border(1.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(player.tokenStyle.symbol, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = player.name,
                        color = if (player.isBankrupt) BankColors.TextMuted else BankColors.TextPrimary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (player.inJail) {
                        Text("🔒", fontSize = 9.sp)
                    }
                    if (player.jailPardonCards > 0) {
                        Text("★${player.jailPardonCards}", color = BankColors.Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "$ownedCount أملاك",
                    color = BankColors.TextSecondary,
                    fontSize = 9.sp
                )
            }
        }
        Text(
            text = if (player.isBankrupt) "مفلس" else "${player.cash} ج",
            color = if (player.isBankrupt) BankColors.Danger else BankColors.GoldLight,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun TopMiniIconButton(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(BankColors.Surface)
            .border(0.8.dp, BankColors.Border, RoundedCornerShape(6.dp))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) BankColors.GoldLight else BankColors.TextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun EventLogSidebar(
    logs: List<LogEntry>,
    turnNumber: Int,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BankColors.Surface)
            .border(1.dp, BankColors.Border, RoundedCornerShape(12.dp))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("سجل الحركات", color = BankColors.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                Text("الجولة #$turnNumber", color = BankColors.TextSecondary, fontSize = 10.sp)
            }
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = "إخفاء السجل", tint = BankColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(logs, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(BankColors.SurfaceElevated)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(entry.accentHex))
                    )
                    Text(
                        text = entry.message,
                        color = BankColors.TextPrimary,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}
