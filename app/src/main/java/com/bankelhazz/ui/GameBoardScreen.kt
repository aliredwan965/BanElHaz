package com.bankelhazz.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.bankelhazz.ui.components.CuteCarToken
import com.bankelhazz.ui.theme.BankColors
import kotlinx.coroutines.delay

private enum class TileEdge { BOTTOM, RIGHT, TOP, LEFT, CORNER }

private val GoldFrame = Color(0xFFD4A23E)
private val GoldSoft = Color(0xFFF3CA67)
private val CornerBronzeTop = Color(0xFFA77E36)
private val CornerBronzeBottom = Color(0xFF74521C)
private val TrainNavyTop = Color(0xFF213C66)
private val TrainNavyBottom = Color(0xFF13243E)

@Composable
fun GameBoardScreen(
    state: GameState,
    isDiceRolling: Boolean,
    isAnimatingMove: Boolean = false,
    isAiRunning: Boolean = false,
    debugNote: String = "",
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onTileClick: (Tile) -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var logDrawerOpen by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Background)
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        // Luxury outer double gold frame surrounding the entire 34-tile board
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(BankColors.Background)
                .border(1.2.dp, GoldFrame.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                .padding(4.dp)
        ) {
            LuxuryClockwiseBoard(
                state = state,
                isDiceRolling = isDiceRolling,
                onRollDice = onRollDice,
                onEndTurn = onEndTurn,
                onTileClick = onTileClick,
                onOpenManageAssets = onOpenManageAssets,
                onOpenRules = onOpenRules,
                onOpenSettings = onOpenSettings,
                onToggleLog = { logDrawerOpen = !logDrawerOpen }
            )
        }

        // Top-right golden Settings gear badge matching reference image
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(BankColors.Background.copy(alpha = 0.92f))
                .border(1.dp, GoldFrame, CircleShape)
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "الإعدادات",
                tint = GoldSoft,
                modifier = Modifier.size(16.dp)
            )
        }

        // Temporary on-screen debug telemetry line (bottom edge, crisp yellow text)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val p = state.currentPlayer
            val modalName = state.pendingAction::class.simpleName ?: "None"
            val noteSuffix = if (debugNote.isNotEmpty()) " [$debugNote]" else ""
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xD9000000))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "Turn:${state.currentPlayerIndex} name:${p.name} isAi:${p.isBot} phase:${state.phase.name} roll:$isDiceRolling move:$isAnimatingMove modal:$modalName aiJob:$isAiRunning$noteSuffix",
                    color = Color(0xFFFDE047),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Collapsible Event Log ("سجل الحركات") luxury overlay drawer
        AnimatedVisibility(
            visible = logDrawerOpen,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            EventLogDrawer(
                logs = state.logs,
                turnNumber = state.turnNumber,
                onClose = { logDrawerOpen = false },
                modifier = Modifier
                    .width(235.dp)
                    .fillMaxHeight()
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun LuxuryClockwiseBoard(
    state: GameState,
    isDiceRolling: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onTileClick: (Tile) -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLog: () -> Unit
) {
    // Explicit physical LTR layout ONLY for exact clockwise perimeter coordinates matching reference:
    // Index 0 (البداية) Bottom-Left -> UP Left Column (1..6) -> Index 7 (نادي الحظ) Top-Left ->
    // RIGHT Top Row (8..16) -> Index 17 (قطار الشرق السريع) Top-Right -> DOWN Right Column (18..23) ->
    // Index 24 (السجن) Bottom-Right -> LEFT Bottom Row (25..33).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boardW = maxWidth
            val boardH = maxHeight

            // Proportions tuned closely to reference image (11 columns x 8 rows)
            val cornerW = boardW * 0.132f
            val tileW = (boardW - cornerW * 2f) / 9f
            val cornerH = boardH * 0.165f
            val tileH = (boardH - cornerH * 2f) / 6f

            // Render all 34 tiles clockwise
            BoardData.tiles.forEach { tile ->
                val placement = clockwiseTilePlacement(
                    index = tile.index,
                    boardW = boardW,
                    boardH = boardH,
                    cornerW = cornerW,
                    cornerH = cornerH,
                    tileW = tileW,
                    tileH = tileH
                )

                val propState = state.properties[tile.index]
                val owner = propState?.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
                val isHighlighted = state.highlightedTileIndex == tile.index

                Box(
                    modifier = Modifier
                        .offset(x = placement.x, y = placement.y)
                        .size(width = placement.w, height = placement.h)
                        .padding(1.2.dp)
                ) {
                    ReferenceStyledTile(
                        tile = tile,
                        edge = placement.edge,
                        owner = owner,
                        buildingTier = propState?.buildingTier ?: BuildingTier.NONE,
                        isMortgaged = propState?.isMortgaged == true,
                        isHighlighted = isHighlighted,
                        clubPot = if (tile.type == TileType.CLUB && state.settings.clubFinesPotEnabled) state.clubFinesPot else 0,
                        onClick = { onTileClick(tile) }
                    )
                }
            }

            // Center Arena with ornate gold corner-notched frame (matching reference!)
            Box(
                modifier = Modifier
                    .offset(x = cornerW, y = cornerH)
                    .size(width = boardW - cornerW * 2f, height = boardH - cornerH * 2f)
                    .padding(6.dp)
            ) {
                CenterArenaReferenceLayout(
                    state = state,
                    isDiceRolling = isDiceRolling,
                    onRollDice = onRollDice,
                    onEndTurn = onEndTurn,
                    onOpenManageAssets = onOpenManageAssets,
                    onOpenRules = onOpenRules,
                    onOpenSettings = onOpenSettings,
                    onToggleLog = onToggleLog
                )
            }

            // Smooth Animated Cute Car Tokens Overlay (420ms EaseInOut glide + rotation + landing bounce)
            val activePlayers = state.players.filter { !it.isBankrupt }
            // Draw active player's car last so it always sits cleanly on top
            val orderedCars = activePlayers.sortedBy { if (it.id == state.currentPlayer.id) 1 else 0 }
            val carSize = 27.dp

            orderedCars.forEach { player ->
                val tilePlacement = clockwiseTilePlacement(
                    index = player.position,
                    boardW = boardW,
                    boardH = boardH,
                    cornerW = cornerW,
                    cornerH = cornerH,
                    tileW = tileW,
                    tileH = tileH
                )

                val sameTilePeers = activePlayers.filter { it.position == player.position }.sortedBy { it.id }
                val peerIdx = sameTilePeers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
                val (slotDx, slotDy) = carSlotOffset(peerIdx, sameTilePeers.size)

                val targetX = tilePlacement.x + (tilePlacement.w - carSize) / 2f + slotDx
                val targetY = tilePlacement.y + (tilePlacement.h - carSize) / 2f + slotDy

                AnimatedBoardCar(
                    player = player,
                    isActivePlayer = player.id == state.currentPlayer.id && state.winnerId == null,
                    targetX = targetX,
                    targetY = targetY,
                    carSize = carSize
                )
            }
        }
    }
}

private fun carHeadingForTile(tileIndex: Int): Float = when (tileIndex) {
    in 0..6 -> 0f     // UP along Left Column
    in 7..16 -> 90f   // RIGHT along Top Row
    in 17..23 -> 180f // DOWN along Right Column
    else -> 270f      // LEFT along Bottom Row (24..33)
}

private fun carSlotOffset(slotIndex: Int, totalInTile: Int): Pair<Dp, Dp> = when (totalInTile) {
    1 -> 0.dp to 0.dp
    2 -> if (slotIndex == 0) (-9.dp to -4.dp) else (9.dp to 4.dp)
    3 -> when (slotIndex) {
        0 -> (-9.dp to -6.dp)
        1 -> (9.dp to -6.dp)
        else -> (0.dp to 7.dp)
    }
    else -> when (slotIndex % 4) {
        0 -> (-9.dp to -6.dp)
        1 -> (9.dp to -6.dp)
        2 -> (-9.dp to 6.dp)
        else -> (9.dp to 6.dp)
    }
}

@Composable
private fun AnimatedBoardCar(
    player: Player,
    isActivePlayer: Boolean,
    targetX: Dp,
    targetY: Dp,
    carSize: Dp
) {
    val animX by animateDpAsState(
        targetValue = targetX,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "car_x_${player.id}"
    )
    val animY by animateDpAsState(
        targetValue = targetY,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "car_y_${player.id}"
    )

    // Continuous shortest-path heading angle so crossing 270° -> 0° rotates smoothly +90°
    val desiredHeading = carHeadingForTile(player.position)
    var continuousHeading by remember(player.id) { mutableFloatStateOf(desiredHeading) }
    LaunchedEffect(desiredHeading) {
        val currentMod = ((continuousHeading % 360f) + 360f) % 360f
        val delta = ((desiredHeading - currentMod + 540f) % 360f) - 180f
        continuousHeading += delta
    }
    val animRotation by animateFloatAsState(
        targetValue = continuousHeading,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "car_rot_${player.id}"
    )

    // Snappy subtle bounce/scale on tile landing
    val bounceScale = remember(player.id) { Animatable(1f) }
    var lastPos by remember(player.id) { mutableStateOf(player.position) }
    LaunchedEffect(player.position) {
        if (player.position != lastPos) {
            lastPos = player.position
            delay(130L)
            bounceScale.animateTo(1.16f, animationSpec = tween(65, easing = FastOutSlowInEasing))
            bounceScale.animateTo(1.0f, animationSpec = tween(75, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = Modifier
            .offset(x = animX, y = animY)
            .size(carSize)
    ) {
        CuteCarToken(
            carColor = Color(player.tokenStyle.hexColor),
            isActivePlayer = isActivePlayer,
            rotationDegrees = animRotation,
            bounceScale = bounceScale.value,
            size = carSize
        )
    }
}

private data class TilePlacement(
    val x: Dp,
    val y: Dp,
    val w: Dp,
    val h: Dp,
    val edge: TileEdge
)

/**
 * Exact CLOCKWISE 34-tile perimeter geometry matching the attached reference board.
 */
private fun clockwiseTilePlacement(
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

        // Left Column (Bottom to Top, indices 1..6: القدس -> غزة -> حظك/محاكمة -> بيروت -> الرياض -> بغداد)
        in 1..6 -> {
            val rowFromTop = 5 - (index - 1)
            TilePlacement(0.dp, cornerH + tileH * rowFromTop, cornerW, tileH, TileEdge.LEFT)
        }

        // Index 7: Top-Left Corner (نادي الحظ)
        7 -> TilePlacement(0.dp, 0.dp, cornerW, cornerH, TileEdge.CORNER)

        // Top Row (Left to Right, indices 8..16: بني غازي -> عدن -> محاكمة -> البحرين -> حظك -> الدار البيضاء -> محطة البنزين -> تونس -> الجزائر)
        in 8..16 -> {
            val col = index - 8
            TilePlacement(cornerW + tileW * col, 0.dp, tileW, cornerH, TileEdge.TOP)
        }

        // Index 17: Top-Right Corner (قطار الشرق السريع)
        17 -> TilePlacement(boardW - cornerW, 0.dp, cornerW, cornerH, TileEdge.CORNER)

        // Right Column (Top to Bottom, indices 18..23: الإسكندرية -> حلب -> محاكمة -> أسوان -> دمشق -> القاهرة)
        in 18..23 -> {
            val rowFromTop = index - 18
            TilePlacement(boardW - cornerW, cornerH + tileH * rowFromTop, cornerW, tileH, TileEdge.RIGHT)
        }

        // Index 24: Bottom-Right Corner (السجن)
        24 -> TilePlacement(boardW - cornerW, boardH - cornerH, cornerW, cornerH, TileEdge.CORNER)

        // Bottom Row (Right to Left, indices 25..33: الخرطوم -> عمان -> الأقصر -> بورسعيد -> حظك -> صنعاء -> محاكمة -> الكويت -> قطر)
        else -> {
            val colFromLeft = 8 - (index - 25)
            TilePlacement(cornerW + tileW * colFromLeft, boardH - cornerH, tileW, cornerH, TileEdge.BOTTOM)
        }
    }
}

@Composable
private fun ReferenceStyledTile(
    tile: Tile,
    edge: TileEdge,
    owner: Player?,
    buildingTier: BuildingTier,
    isMortgaged: Boolean,
    isHighlighted: Boolean,
    clubPot: Int,
    onClick: () -> Unit
) {
    val highlightBorder = if (isHighlighted) BankColors.GoldLight else GoldFrame.copy(alpha = 0.72f)
    val borderWidth = if (isHighlighted) 2.2.dp else 0.9.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(3.dp))
            .border(borderWidth, highlightBorder, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
    ) {
        when (tile.type) {
            TileType.CITY -> CityTileBody(
                tile = tile,
                edge = edge,
                buildingTier = buildingTier,
                isMortgaged = isMortgaged,
                isHighlighted = isHighlighted
            )

            TileType.START -> StartCornerTile(isHighlighted = isHighlighted)

            TileType.CLUB -> ClubCornerTile(clubPot = clubPot, isHighlighted = isHighlighted)

            TileType.TRAIN_UTILITY -> TrainCornerTile(isMortgaged = isMortgaged, isHighlighted = isHighlighted)

            TileType.JAIL -> JailCornerTile(isHighlighted = isHighlighted)

            TileType.GAS_UTILITY -> GasStationTile(tile = tile, isMortgaged = isMortgaged)

            TileType.LUCK_CARD -> NeutralCardTile(
                label = "حظك",
                icon = Icons.Default.ConfirmationNumber,
                isHorizontal = false
            )

            TileType.COURT_CARD -> NeutralCardTile(
                label = "محاكمة",
                icon = Icons.Default.Gavel,
                isHorizontal = (edge == TileEdge.LEFT || edge == TileEdge.RIGHT)
            )

            TileType.CARD_CHOICE -> CardChoiceTile()
        }

        // Subtle owner color strip / dot indicator
        if (owner != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(owner.tokenStyle.hexColor))
                    .border(1.dp, Color.White, CircleShape)
            )
        }
    }
}

/**
 * Full-color-filled city tile matching the reference board image,
 * with darker inner accent strip, crisp white Arabic city name, warm cream/gold جنيه price, and Arab flag.
 */
@Composable
private fun CityTileBody(
    tile: Tile,
    edge: TileEdge,
    buildingTier: BuildingTier,
    isMortgaged: Boolean,
    isHighlighted: Boolean
) {
    val baseColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Surface
    val fillColor = if (isMortgaged) baseColor.copy(alpha = 0.38f) else baseColor
    val innerShade = Color(0x33000000)
    val priceColor = if (tile.colorGroup?.isSoloGroup == true) Color(0xFFFFFBEB) else Color(0xFFFEF3C7)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        fillColor,
                        fillColor.copy(alpha = 0.86f)
                    )
                )
            )
    ) {
        // Darker inner-facing accent band (matches reference image's subtle bordered color band)
        when (edge) {
            TileEdge.LEFT -> Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(7.dp)
                    .align(Alignment.CenterEnd) // Right edge faces Center Arena in physical LTR
                    .background(innerShade)
            )
            TileEdge.RIGHT -> Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(7.dp)
                    .align(Alignment.CenterStart) // Left edge faces Center Arena
                    .background(innerShade)
            )
            TileEdge.TOP -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .align(Alignment.BottomCenter)
                    .background(innerShade)
            )
            TileEdge.BOTTOM -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .align(Alignment.TopCenter)
                    .background(innerShade)
            )
            TileEdge.CORNER -> Unit
        }

        // Subtle golden glow wash when landed on
        if (isHighlighted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x28F59E0B))
            )
        }

        when (edge) {
            TileEdge.LEFT -> {
                // Flag on outer-left, Name + Price on inner-right (exact match to reference!)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 4.dp, end = 9.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tile.flag?.let { ArabFlagBadge(flag = it, width = 18.dp, height = 12.dp) }
                        if (buildingTier != BuildingTier.NONE) {
                            BuildingTierBadge(tier = buildingTier, compact = true)
                        }
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start, // RTL start = right edge
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tile.name,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                lineHeight = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMortgaged) "مرهون" else "${tile.price} جنيه",
                                color = if (isMortgaged) Color(0xFFFCA5A5) else priceColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.8.sp,
                                lineHeight = 9.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            TileEdge.RIGHT -> {
                // Name + Price on inner-left, Flag on outer-right (exact match to reference!)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 9.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End, // RTL end = left edge
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tile.name,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.2.sp,
                                lineHeight = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isMortgaged) "مرهون" else "${tile.price} جنيه",
                                color = if (isMortgaged) Color(0xFFFCA5A5) else priceColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.8.sp,
                                lineHeight = 9.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tile.flag?.let { ArabFlagBadge(flag = it, width = 18.dp, height = 12.dp) }
                        if (buildingTier != BuildingTier.NONE) {
                            BuildingTierBadge(tier = buildingTier, compact = true)
                        }
                    }
                }
            }

            else -> {
                // Top & Bottom rows: Name at top, Price in middle, Flag centered at bottom (exact match!)
                val topPad = if (edge == TileEdge.BOTTOM) 8.dp else 3.dp
                val botPad = if (edge == TileEdge.TOP) 7.dp else 3.dp
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 2.dp, end = 2.dp, top = topPad, bottom = botPad),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tile.name,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.4.sp,
                            lineHeight = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isMortgaged) "مرهون" else "${tile.price} جنيه",
                            color = if (isMortgaged) Color(0xFFFCA5A5) else priceColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 7.4.sp,
                            lineHeight = 8.5.sp,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            tile.flag?.let { ArabFlagBadge(flag = it, width = 16.dp, height = 10.dp) }
                            if (buildingTier != BuildingTier.NONE) {
                                BuildingTierBadge(tier = buildingTier, compact = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bottom-Left Corner (Index 0): البداية — Golden-bronze panel with UPWARD arrow pointing toward القدس!
 */
@Composable
private fun StartCornerTile(isHighlighted: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(CornerBronzeTop, CornerBronzeBottom))
            )
            .padding(4.dp)
    ) {
        // L-shaped UPWARD gold arrow along left edge pointing UP toward القدس
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val arrowColor = Color(0xFFF6D377)

            // Vertical upward shaft on left pointing straight UP toward القدس
            val shaftX = w * 0.16f
            val arrowPath = Path().apply {
                moveTo(w * 0.84f, h * 0.86f)
                lineTo(shaftX + 5f, h * 0.86f)
                quadraticTo(shaftX, h * 0.86f, shaftX, h * 0.78f)
                lineTo(shaftX, h * 0.16f)
            }
            drawPath(
                path = arrowPath,
                color = arrowColor,
                style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Crisp upward arrowhead pointing straight UP to القدس
            val head = Path().apply {
                moveTo(shaftX, h * 0.06f)
                lineTo(shaftX - 5.5f, h * 0.22f)
                lineTo(shaftX + 5.5f, h * 0.22f)
                close()
            }
            drawPath(head, color = arrowColor)
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "البداية",
                    color = Color(0xFFFFF3C4),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                )
                Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = "البداية",
                    tint = Color(0xFFF6D377),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "+200 جنيه",
                    color = Color(0xFFFEF3C7),
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp
                )
            }
        }
        if (isHighlighted) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x22FFFFFF)))
        }
    }
}

/**
 * Top-Left Corner (Index 7): نادي الحظ — Golden-bronze panel with trophy crest.
 */
@Composable
private fun ClubCornerTile(clubPot: Int, isHighlighted: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(CornerBronzeTop, CornerBronzeBottom))
            )
            .padding(4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "نادي الحظ",
                    color = Color(0xFFFFF3C4),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "نادي الحظ",
                    tint = Color(0xFFF6D377),
                    modifier = Modifier.size(22.dp)
                )
                if (clubPot > 0) {
                    Text(
                        text = "$clubPot جنيه",
                        color = Color(0xFFFEF3C7),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.sp
                    )
                }
            }
        }
        if (isHighlighted) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x22FFFFFF)))
        }
    }
}

/**
 * Top-Right Corner (Index 17): قطار الشرق السريع — Deep navy blue with golden express train.
 */
@Composable
private fun TrainCornerTile(isMortgaged: Boolean, isHighlighted: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(TrainNavyTop, TrainNavyBottom))
            )
            .padding(4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "قطار الشرق\nالسريع",
                    color = GoldSoft,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    textAlign = TextAlign.Center
                )
                Icon(
                    imageVector = Icons.Default.DirectionsTransit,
                    contentDescription = "قطار الشرق السريع",
                    tint = GoldSoft,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (isMortgaged) "مرهون" else "200 جنيه",
                    color = if (isMortgaged) BankColors.Danger else Color(0xFFFEF3C7),
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp
                )
            }
        }
        if (isHighlighted) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x22F59E0B)))
        }
    }
}

/**
 * Bottom-Right Corner (Index 24): السجن — Dark slate with steel bars, padlock & golden warning badge.
 */
@Composable
private fun JailCornerTile(isHighlighted: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Surface)
    ) {
        // Golden corner warning ribbon at bottom-right matching reference
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tri = Path().apply {
                moveTo(w, h * 0.56f)
                lineTo(w, h)
                lineTo(w * 0.62f, h)
                close()
            }
            drawPath(tri, color = GoldFrame)

            // Steel jail bars graphic
            val barLeft = w * 0.24f
            val barRight = w * 0.72f
            val barTop = h * 0.14f
            val barBot = h * 0.58f
            val barColor = Color(0xFF8B98A9)
            drawLine(barColor, Offset(barLeft - 3f, barTop), Offset(barRight + 3f, barTop), strokeWidth = 2.6f)
            drawLine(barColor, Offset(barLeft - 3f, barBot), Offset(barRight + 3f, barBot), strokeWidth = 2.6f)
            for (i in 0..4) {
                val x = barLeft + (barRight - barLeft) * (i / 4f)
                drawLine(barColor, Offset(x, barTop), Offset(x, barBot), strokeWidth = 2f)
            }
            // Small golden padlock in center of bars
            drawRoundRect(
                color = GoldSoft,
                topLeft = Offset(w * 0.44f, h * 0.32f),
                size = Size(w * 0.14f, h * 0.16f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "السجن",
                color = GoldSoft,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
            )
        }
        if (isHighlighted) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x22F59E0B)))
        }
    }
}

/**
 * Neutral dark slate tile for محطة البنزين (index 14).
 */
@Composable
private fun GasStationTile(tile: Tile, isMortgaged: Boolean) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BankColors.Surface)
                .padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "محطة البنزين",
                color = GoldSoft,
                fontWeight = FontWeight.Bold,
                fontSize = 7.4.sp,
                lineHeight = 8.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.LocalGasStation,
                contentDescription = "محطة البنزين",
                tint = GoldFrame,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isMortgaged) "مرهون" else "${tile.price} جنيه",
                color = if (isMortgaged) BankColors.Danger else Color(0xFFFEF3C7),
                fontWeight = FontWeight.Bold,
                fontSize = 7.4.sp
            )
        }
    }
}

/**
 * Neutral dark slate tile with ornate double gold frame for حظك and محاكمة.
 */
@Composable
private fun NeutralCardTile(
    label: String,
    icon: ImageVector,
    isHorizontal: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Surface)
            .padding(2.5.dp)
            .border(0.7.dp, GoldFrame.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            if (isHorizontal) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = label,
                        color = GoldSoft,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.5.sp
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = GoldFrame,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = GoldFrame,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = GoldSoft,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.5.sp
                    )
                }
            }
        }
    }
}

/**
 * Neutral dark slate tile for index 3: أسحب ورقة حظك أو محاكمة.
 */
@Composable
private fun CardChoiceTile() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Surface)
            .padding(2.5.dp)
            .border(0.7.dp, GoldFrame.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Golden "?" card icon on outer-left matching reference
            Box(
                modifier = Modifier
                    .size(width = 16.dp, height = 20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(GoldFrame),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QuestionMark,
                    contentDescription = null,
                    tint = BankColors.Background,
                    modifier = Modifier.size(13.dp)
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "أسحب ورقة",
                        color = GoldSoft,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.4.sp,
                        lineHeight = 9.5.sp
                    )
                    Text(
                        text = "حظك أو محاكمة",
                        color = Color(0xFFD1D5DB),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 6.8.sp,
                        lineHeight = 8.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Center Arena closely matching the reference image:
 * - Ornate gold corner-notched border
 * - Left: Stacked Player Profile Cards (with avatar ring, custom name, and جنيه balance)
 * - Center: Sleek "رأس المال" scoreboard on top + Circular golden "دور [PlayerName]" turn ring below
 * - Right: Neoclassical golden "بنك الحظ" bank emblem on top + 3D ivory-gold Dice below
 */
@Composable
private fun CenterArenaReferenceLayout(
    state: GameState,
    isDiceRolling: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenManageAssets: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleLog: () -> Unit
) {
    val activePlayer = state.currentPlayer
    val isHumanTurn = !activePlayer.isBot && state.winnerId == null
    val canRollNow = isHumanTurn && state.phase == TurnPhase.WAITING_FOR_ROLL && state.pendingAction == PendingAction.None && !isDiceRolling
    val canEndNow = isHumanTurn && state.phase == TurnPhase.POST_ACTION && state.pendingAction == PendingAction.None

    Box(modifier = Modifier.fillMaxSize()) {
        // Inner dark slate radial feel + ornate gold border with corner notches
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1D222C), Color(0xFF13161C)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.65f
                )
            )
            // Outer thin gold frame
            drawRect(
                color = GoldFrame.copy(alpha = 0.55f),
                topLeft = Offset(1f, 1f),
                size = Size(w - 2f, h - 2f),
                style = Stroke(width = 1.1f)
            )
            // Inner gold corner notches
            val n = 12f
            val notchColor = GoldFrame.copy(alpha = 0.72f)
            // Top-left notch
            drawLine(notchColor, Offset(n, 0f), Offset(n, n), 1.1f)
            drawLine(notchColor, Offset(0f, n), Offset(n, n), 1.1f)
            // Top-right notch
            drawLine(notchColor, Offset(w - n, 0f), Offset(w - n, n), 1.1f)
            drawLine(notchColor, Offset(w, n), Offset(w - n, n), 1.1f)
            // Bottom-left notch
            drawLine(notchColor, Offset(n, h), Offset(n, h - n), 1.1f)
            drawLine(notchColor, Offset(0f, h - n), Offset(n, h - n), 1.1f)
            // Bottom-right notch
            drawLine(notchColor, Offset(w - n, h), Offset(w - n, h - n), 1.1f)
            drawLine(notchColor, Offset(w, h - n), Offset(w - n, h - n), 1.1f)
        }

        // Physical Left -> Center -> Right 3-column composition matching reference image!
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // LEFT COLUMN: Player Profile Cards (exact match to reference!)
            val playerColumnsCompact = state.players.size > 2
            Column(
                modifier = Modifier
                    .weight(0.82f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(if (playerColumnsCompact) 5.dp else 10.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                state.players.forEach { p ->
                    val isCurrent = p.id == activePlayer.id && state.winnerId == null
                    val ownedCount = state.properties.values.count { it.ownerId == p.id }
                    ReferencePlayerProfileCard(
                        player = p,
                        ownedCount = ownedCount,
                        isCurrentTurn = isCurrent,
                        compact = playerColumnsCompact,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    )
                }
            }

            // CENTER COLUMN: "رأس المال" Scoreboard (Top) + Circular Turn Indicator & Action Controls (Bottom)
            Column(
                modifier = Modifier
                    .weight(1.12f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Sleek "رأس المال" Scoreboard Panel
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xE6222832))
                            .border(1.dp, Color(0xFF394252), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "رأس المال",
                            color = BankColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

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
                                label = "score_prog_${p.id}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = p.name,
                                        color = if (p.isBankrupt) BankColors.TextMuted else BankColors.TextPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = if (p.id == activePlayer.id) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (p.isBankrupt) "مفلس" else "${p.cash} جنيه",
                                        color = if (p.isBankrupt) BankColors.Danger else GoldSoft,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                // Sleek horizontal golden gradient progress bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF13171E))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animProgress)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(GoldFrame, GoldSoft)
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        val goalText = if (state.settings.winCondition == WinCondition.TARGET_WEALTH) {
                            "المستهدف: ${state.settings.targetWealth} جنيه"
                        } else {
                            "آخر لاعب غير مفلس"
                        }
                        Text(
                            text = goalText,
                            color = BankColors.TextPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }
                }

                // Circular Turn Ring ("دور [PlayerName]") matching reference image!
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1D222B))
                                .border(
                                    width = if (canRollNow) 2.4.dp else 1.8.dp,
                                    brush = Brush.sweepGradient(
                                        listOf(GoldSoft, GoldFrame, Color(0xFF423A27), GoldSoft)
                                    ),
                                    shape = CircleShape
                                )
                                .clickable(enabled = canRollNow, onClick = onRollDice)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "دور",
                                    color = BankColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = activePlayer.name,
                                    color = GoldSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Contextual action buttons cleanly tucked right below the turn ring
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canEndNow) {
                                OutlinedButton(
                                    onClick = onOpenManageAssets,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, GoldFrame),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldSoft),
                                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("المباني", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onEndTurn,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BankColors.Gold,
                                        contentColor = BankColors.Background
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(
                                        text = if (state.hasExtraTurn) "دور إضافي!" else "إنهاء الدور",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else if (canRollNow) {
                                Button(
                                    onClick = onRollDice,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BankColors.Gold,
                                        contentColor = BankColors.Background
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("ارمِ النرد", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            } else if (activePlayer.isBot) {
                                Text(
                                    text = "يفكر الذكاء الاصطناعي...",
                                    color = BankColors.TextSecondary,
                                    fontSize = 9.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT COLUMN: Neoclassical Golden "بنك الحظ" Emblem (Top) + 3D Ivory-Gold Dice (Bottom) + Compact Utility Icons
            Column(
                modifier = Modifier
                    .weight(1.06f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Quick unobtrusive luxury toolbar (Assets, Rules, Event Log) at top-right of Center Arena
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArenaMiniButton(Icons.Default.Apartment, "المباني والأملاك", enabled = isHumanTurn, onClick = onOpenManageAssets)
                        ArenaMiniButton(Icons.AutoMirrored.Filled.MenuBook, "القوانين", onClick = onOpenRules)
                        ArenaMiniButton(Icons.Default.History, "سجل الحركات", onClick = onToggleLog)
                        ArenaMiniButton(Icons.Default.Settings, "الإعدادات", onClick = onOpenSettings)
                    }
                }

                // Prominent Golden Bank Pediment Emblem
                BankElHazzEmblem(compact = true)

                // 3D Ivory-Cream & Gold Dice (tappable to roll!)
                Box(
                    modifier = Modifier.padding(bottom = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedLuxuryDice(
                        values = state.lastDiceValues,
                        isRolling = isDiceRolling,
                        dieSize = 44.dp,
                        clickable = canRollNow,
                        onClick = onRollDice
                    )
                }
            }
        }
    }
}

/**
 * Luxury Player Profile Card on the left of Center Arena matching the attached reference image.
 */
@Composable
private fun ReferencePlayerProfileCard(
    player: Player,
    ownedCount: Int,
    isCurrentTurn: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = Color(player.tokenStyle.hexColor)
    val borderColor = if (isCurrentTurn) GoldSoft else GoldFrame.copy(alpha = 0.55f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (compact) {
            // Compact horizontal card for 3-4 players
            Row(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isCurrentTurn) Color(0xFF232833) else Color(0xE61A1E26))
                    .border(if (isCurrentTurn) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (player.type == PlayerType.AI) Icons.Default.SmartToy else Icons.Default.Person,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = player.name,
                        color = if (player.isBankrupt) BankColors.TextMuted else BankColors.TextPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (player.isBankrupt) "مفلس" else "${player.cash} جنيه",
                        color = if (player.isBankrupt) BankColors.Danger else GoldSoft,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = player.tokenStyle.symbol,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            // Portrait luxury profile card for 2 players (exact match to reference image!)
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrentTurn) Color(0xFF222833) else Color(0xE61A1E26))
                    .border(if (isCurrentTurn) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        .border(2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (player.type == PlayerType.AI) Icons.Default.SmartToy else Icons.Default.Person,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = player.name,
                    color = if (player.isBankrupt) BankColors.TextMuted else BankColors.TextPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (player.isBankrupt) "مفلس" else "${player.cash} جنيه",
                    color = if (player.isBankrupt) BankColors.Danger else GoldSoft,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$ownedCount أملاك",
                        color = BankColors.TextSecondary,
                        fontSize = 8.5.sp
                    )
                    if (player.inJail) Text("🔒", fontSize = 8.5.sp)
                    if (player.jailPardonCards > 0) Text("★${player.jailPardonCards}", color = GoldSoft, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ArenaMiniButton(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC1E2229))
            .border(0.8.dp, if (enabled) GoldFrame.copy(alpha = 0.65f) else BankColors.Border, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) GoldSoft else BankColors.TextMuted,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun EventLogDrawer(
    logs: List<LogEntry>,
    turnNumber: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xF51A1E26))
                .border(1.3.dp, GoldFrame, RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("سجل الحركات", color = GoldSoft, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                    Text("الجولة #$turnNumber", color = BankColors.TextSecondary, fontSize = 10.sp)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق السجل", tint = GoldSoft, modifier = Modifier.size(18.dp))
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
                            .padding(horizontal = 8.dp, vertical = 5.dp),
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
}
