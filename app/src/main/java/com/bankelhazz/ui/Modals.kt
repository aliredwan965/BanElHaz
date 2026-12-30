package com.bankelhazz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bankelhazz.data.BoardData
import com.bankelhazz.engine.GameEngine
import com.bankelhazz.model.BuildingTier
import com.bankelhazz.model.CardDeckType
import com.bankelhazz.model.GameCard
import com.bankelhazz.model.GameState
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.Player
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType
import com.bankelhazz.ui.components.ArabFlagBadge
import com.bankelhazz.ui.components.BuildingTierBadge
import com.bankelhazz.ui.theme.BankColors

/**
 * Property Deed Modal ("سند المدينة") with direct/upgrade buildings (جراج/استراحة/سوق),
 * 75% return, Mortgage (25% rent + group building return), Direct Sale, and Secret Auction.
 */
@Composable
fun PropertyDeedModal(
    tile: Tile,
    state: GameState,
    onBuildTier: (Int, BuildingTier) -> Unit,
    onReturnBuilding: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onProposeDirectSale: (Int, Int, Int) -> Unit,
    onStartSecretAuction: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val prop = state.properties[tile.index]
    val owner = prop?.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
    val currentPlayer = state.currentPlayer
    val canManage = owner?.id == currentPlayer.id && !currentPlayer.isBot && state.winnerId == null
    val groupColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Gold

    var showDirectSalePicker by remember { mutableStateOf(false) }
    val potentialBuyers = remember(state.players, currentPlayer.id) {
        state.activePlayers.filter { it.id != currentPlayer.id }
    }
    var selectedBuyerId by remember(potentialBuyers) { mutableIntStateOf(potentialBuyers.firstOrNull()?.id ?: -1) }
    var directSalePrice by remember(tile.index) { mutableIntStateOf(tile.price.coerceAtLeast(100)) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 350.dp, max = 480.dp)
                .heightIn(max = 365.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.5.dp, groupColor, RoundedCornerShape(16.dp))
        ) {
            // Color header banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupColor.copy(alpha = 0.24f))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tile.flag?.let { ArabFlagBadge(flag = it, width = 26.dp, height = 17.dp) }
                    Column {
                        Text(
                            text = "سند ${tile.name}",
                            color = BankColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp
                        )
                        val subtitle = when {
                            tile.colorGroup != null -> "مجموعة ${tile.colorGroup.arabicName}"
                            tile.type == TileType.GAS_UTILITY -> "مرفق — محطة البنزين"
                            else -> "خانة خاصة"
                        }
                        Text(
                            text = subtitle,
                            color = if (tile.colorGroup?.useDarkText == true) BankColors.GoldLight else groupColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (tile.isPurchasable) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BankColors.Background)
                            .border(1.dp, BankColors.Gold, RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text("${tile.price} جنيه", color = BankColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (tile.colorGroup?.isSoloGroup == true) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x22E5E7EB))
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(8.dp))
                            .padding(7.dp)
                    ) {
                        Text(
                            text = "★ الأقصر (الأبيض): مدينة منفردة — يُسمح بالبناء عليها فوراً بمجرد امتلاكها!",
                            color = Color(0xFFF3F4F6),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (tile.type == TileType.CITY) {
                    val ownsGroup = owner != null && tile.colorGroup != null &&
                        GameEngine.ownsFullColorGroup(state, owner.id, tile.colorGroup)

                    DeedRow("المالك الحالي", owner?.name ?: "متاح للشراء (البنك)", owner?.let { Color(it.tokenStyle.hexColor) } ?: BankColors.Success)
                    if (prop != null && prop.isMortgaged) {
                        DeedRow("الحالة", "مرهونة (تُحصّل ربع الإيجار الأساسي: ${tile.mortgagedRent()} ج)", BankColors.Danger)
                    } else if (prop != null && prop.buildingTier != BuildingTier.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المبنى الحالي", color = BankColors.TextSecondary, fontSize = 11.5.sp)
                            BuildingTierBadge(tier = prop.buildingTier, compact = false)
                        }
                    }

                    HorizontalDivider(color = BankColors.Border)
                    Text("جدول الإيجارات والمباني (جراج ← استراحة ← سوق)", color = BankColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)

                    DeedRow("الإيجار الأساسي", "${tile.baseRent} جنيه")
                    if (tile.colorGroup?.isSoloGroup == false) {
                        DeedRow("كامل المجموعة (${tile.colorGroup.arabicName})", "${tile.fullGroupRent()} جنيه", if (ownsGroup && prop?.buildingTier == BuildingTier.NONE) BankColors.Gold else BankColors.TextPrimary)
                    }
                    DeedRow("جراج (تكلفة: ${tile.buildCost(BuildingTier.GARAGE)} ج)", "${tile.rentForTier(BuildingTier.GARAGE, true)} جنيه")
                    DeedRow("استراحة (تكلفة: ${tile.buildCost(BuildingTier.REST_HOUSE)} ج)", "${tile.rentForTier(BuildingTier.REST_HOUSE, true)} جنيه")
                    DeedRow("سوق (تكلفة: ${tile.buildCost(BuildingTier.MARKET)} ج)", "${tile.rentForTier(BuildingTier.MARKET, true)} جنيه")
                    DeedRow("إيجار عند الرهن (ربع الأساسي 25%)", "${tile.mortgagedRent()} جنيه", BankColors.TextSecondary)

                    HorizontalDivider(color = BankColors.Border)
                    DeedRow("قيمة الرهن (50%)", "${tile.mortgageValue()} جنيه")
                    DeedRow("فك الرهن (+10%)", "${tile.unmortgageCost()} جنيه")
                } else if (tile.type == TileType.GAS_UTILITY) {
                    DeedRow("المالك الحالي", owner?.name ?: "متاح للشراء (البنك)", owner?.let { Color(it.tokenStyle.hexColor) } ?: BankColors.Success)
                    DeedRow("سعر الشراء", "${BoardData.GAS_STATION_PRICE} جنيه")
                    DeedRow("رسوم الوقود للمالك", "${BoardData.GAS_STATION_FEE} جنيه")
                    DeedRow("رسوم عند الرهن (25%)", "${tile.mortgagedRent()} جنيه")
                    DeedRow("قيمة الرهن (50%)", "${tile.mortgageValue()} جنيه")
                    DeedRow("فك الرهن (+10%)", "${tile.unmortgageCost()} جنيه")
                    Text("ملاحظة: محطة البنزين لا يمكن البناء عليها.", color = BankColors.TextSecondary, fontSize = 10.5.sp)
                } else {
                    val info = when (tile.type) {
                        TileType.START -> "خانة البداية: اقبض +250 جنيهاً في كل مرة تمر بها أو تتوقف عندها."
                        TileType.CLUB -> {
                            val members = state.clubMemberIds.mapNotNull { id -> state.players.firstOrNull { it.id == id }?.name }
                            val memberText = if (members.isEmpty()) "لا يوجد أعضاء بعد" else members.joinToString("، ")
                            "النادي: عضوية دائمة (150 جنيه) لأول لاعبين فقط (الأعضاء: $memberText). غير الأعضاء يدفعون 20 جنيهاً كل زيارة."
                        }
                        TileType.EXPRESS_BUS -> "الأتوبيس السريع: من يتوقف هنا يتحرك ضعف رقم النرد في دوره القادم!"
                        TileType.JAIL -> "السجن: النزول هنا أو بطاقة محاكمة يوقفك دوراً واحداً ثم تخرج تلقائياً مجاناً، وبطاقة الأمان تحميك تلقائياً."
                        TileType.LUCK_CARD -> "خانة حظك: اسحب البطاقة العلوية ثم تُعاد لأسفل الرزمة."
                        TileType.COURT_CARD -> "خانة محاكمة: اسحب البطاقة العلوية ثم تُعاد لأسفل الرزمة."
                        TileType.CARD_CHOICE -> "خانة الاختيار: اختر بنفسك سحب ورقة من حظك أو من محاكمة."
                        else -> ""
                    }
                    Text(text = info, color = BankColors.TextPrimary, fontSize = 12.sp, lineHeight = 18.sp)
                }

                // Owner management actions (Direct/Upgrade build, 75% return, Mortgage, Direct Sale, Secret Auction)
                if (canManage) {
                    HorizontalDivider(color = BankColors.Border)

                    if (tile.type == TileType.CITY) {
                        val higherTiers = prop.buildingTier.higherTiers()
                        if (higherTiers.isNotEmpty()) {
                            Text(
                                text = if (prop.buildingTier == BuildingTier.NONE) "بناء مباشر:" else "ترقية (ادفع الفرق فقط):",
                                color = BankColors.GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                higherTiers.forEach { target ->
                                    val cost = tile.upgradeCost(prop.buildingTier, target)
                                    val enabled = GameEngine.canBuildTier(state, currentPlayer.id, tile.index, target)
                                    Button(
                                        onClick = { onBuildTier(tile.index, target) },
                                        enabled = enabled,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(7.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BankColors.Gold,
                                            contentColor = BankColors.Background
                                        ),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                                    ) {
                                        Text("${target.arabicName} ($cost ج)", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        if (GameEngine.canReturnBuilding(state, currentPlayer.id, tile.index)) {
                            val refund = tile.returnBuildingRefund(prop.buildingTier)
                            OutlinedButton(
                                onClick = { onReturnBuilding(tile.index) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Gold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.GoldLight),
                                contentPadding = PaddingValues(6.dp)
                            ) {
                                Text("إعادة ${prop.buildingTier.arabicName} للبنك (+$refund جنيه • 75%)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Mortgage / Unmortgage + Direct Sale + Secret Auction
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (prop.isMortgaged) {
                            OutlinedButton(
                                onClick = { onUnmortgage(tile.index) },
                                enabled = GameEngine.canUnmortgage(state, currentPlayer.id, tile.index),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Success),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Success),
                                contentPadding = PaddingValues(6.dp)
                            ) {
                                Text("فك رهن (${tile.unmortgageCost()} ج)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMortgage(tile.index) },
                                enabled = GameEngine.canMortgage(state, currentPlayer.id, tile.index),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Danger),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Danger),
                                contentPadding = PaddingValues(6.dp)
                            ) {
                                Text("رهن (+${tile.mortgageValue()} ج)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        val canTrade = GameEngine.canSellOrAuction(state, currentPlayer.id, tile.index)
                        OutlinedButton(
                            onClick = { showDirectSalePicker = !showDirectSalePicker },
                            enabled = canTrade,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (canTrade) BankColors.Gold else BankColors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.GoldLight),
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Text("بيع مباشر", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onStartSecretAuction(tile.index)
                            },
                            enabled = canTrade,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (canTrade) BankColors.Success else BankColors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Success),
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Text("مزاد سري", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (prop.isMortgaged) {
                        Text(
                            text = "لا يمكن بيع المدينة المرهونة أو طرحها للمزاد قبل فك الرهن.",
                            color = BankColors.TextSecondary,
                            fontSize = 10.sp
                        )
                    }

                    // Inline Direct Sale Proposal Picker
                    if (showDirectSalePicker && potentialBuyers.isNotEmpty() && !prop.isMortgaged) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BankColors.SurfaceElevated)
                                .border(1.dp, BankColors.Gold, RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("اختر المشتري والسعر المقترح:", color = BankColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                potentialBuyers.forEach { buyer ->
                                    SegmentedChoiceChip(
                                        label = "${buyer.name} (${buyer.cash}ج)",
                                        selected = selectedBuyerId == buyer.id,
                                        onClick = { selectedBuyerId = buyer.id }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    SmallActionChip("-50 ج", directSalePrice > 50, BankColors.GoldLight) { directSalePrice = (directSalePrice - 50).coerceAtLeast(50) }
                                    Text("$directSalePrice جنيه", color = BankColors.Gold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    SmallActionChip("+50 ج", true, BankColors.GoldLight) { directSalePrice += 50 }
                                }
                                Button(
                                    onClick = {
                                        if (selectedBuyerId >= 0) {
                                            onDismiss()
                                            onProposeDirectSale(tile.index, selectedBuyerId, directSalePrice)
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("إرسال العرض", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BankColors.Background)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.SurfaceElevated, contentColor = BankColors.TextPrimary),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 5.dp)
                ) {
                    Text("إغلاق", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeedRow(label: String, value: String, valueColor: Color = BankColors.TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = BankColors.TextSecondary, fontSize = 11.sp)
        Text(text = value, color = valueColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Buy / Skip Confirmation Modal when landing on an unowned property.
 */
@Composable
fun BuyPropertyModal(
    tile: Tile,
    state: GameState,
    onBuy: () -> Unit,
    onSkip: () -> Unit
) {
    val player = state.currentPlayer
    val canAfford = player.cash >= tile.price
    val groupColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Gold

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.5.dp, groupColor, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupColor.copy(alpha = 0.24f))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tile.flag?.let { ArabFlagBadge(flag = it, width = 28.dp, height = 18.dp) }
                    Column {
                        Text("فرصة شراء", color = BankColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(tile.name, color = BankColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text("${tile.price} جنيه", color = BankColors.Gold, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DeedRow("رصيد ${player.name} الحالي", "${player.cash} جنيه", BankColors.GoldLight)
                DeedRow(
                    "الرصيد بعد الشراء",
                    if (canAfford) "${player.cash - tile.price} جنيه" else "رصيد غير كافٍ",
                    if (canAfford) BankColors.Success else BankColors.Danger
                )
                if (tile.type == TileType.CITY) {
                    DeedRow("الإيجار الأساسي", "${tile.baseRent} جنيه")
                    tile.colorGroup?.let { group ->
                        val totalInGroup = BoardData.tilesInGroup(group).size
                        val ownedInGroup = BoardData.tilesInGroup(group).count { state.properties[it.index]?.ownerId == player.id }
                        DeedRow(
                            "المجموعة (${group.arabicName})",
                            if (group.isSoloGroup) "مدينة منفردة — بناء فوري!" else "تملك $ownedInGroup من $totalInGroup",
                            if (group.useDarkText) BankColors.GoldLight else groupColor
                        )
                    }
                } else if (tile.type == TileType.GAS_UTILITY) {
                    DeedRow("رسوم المحطة للمالك", "${BoardData.GAS_STATION_FEE} جنيه")
                    Text("ملاحظة: لا يمكن البناء على محطة البنزين.", color = BankColors.TextSecondary, fontSize = 10.5.sp)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BankColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary)
                    ) {
                        Text("تخطي", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onBuy,
                        enabled = canAfford,
                        modifier = Modifier.weight(1.3f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
                    ) {
                        Text("شراء (${tile.price} جنيه)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * Club Membership Modal ("النادي"): Buy 150 جنيه permanent membership (max 2 players) OR pay 20 جنيه entry.
 */
@Composable
fun ClubMembershipModal(
    state: GameState,
    onBuyMembership: () -> Unit,
    onPayEntry: () -> Unit
) {
    val spotsLeft = (BoardData.CLUB_MAX_MEMBERS - state.clubMemberIds.size).coerceAtLeast(0)
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 330.dp, max = 430.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.6.dp, BankColors.Gold, RoundedCornerShape(16.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BankColors.Gold, modifier = Modifier.size(32.dp))
            Text("النادي", color = BankColors.Gold, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = "يتبقى $spotsLeft مقعد للعضوية الدائمة (${BoardData.CLUB_MEMBERSHIP_PRICE} جنيه مرة واحدة وبعدها الدخول مجاني دائماً)، أو ادفع تذكرة دخول ${BoardData.CLUB_NON_MEMBER_FEE} جنيه.",
                color = BankColors.TextPrimary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Button(
                onClick = onBuyMembership,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
            ) {
                Text("شراء عضوية دائمة (${BoardData.CLUB_MEMBERSHIP_PRICE} جنيه)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onPayEntry,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BankColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary)
            ) {
                Text("دفع تذكرة دخول (${BoardData.CLUB_NON_MEMBER_FEE} جنيه)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }
    }
}

/**
 * Direct Sale Proposal Modal (for Human buyer to accept or decline).
 */
@Composable
fun DirectSaleOfferModal(
    offer: PendingAction.DirectSaleOffer,
    state: GameState,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val tile = BoardData.tileAt(offer.tileIndex)
    val seller = state.players.firstOrNull { it.id == offer.sellerId }
    val buyer = state.players.firstOrNull { it.id == offer.buyerId }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 330.dp, max = 430.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.6.dp, BankColors.Gold, RoundedCornerShape(16.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.Handshake, contentDescription = null, tint = BankColors.Gold, modifier = Modifier.size(30.dp))
            Text("عرض بيع مباشر", color = BankColors.Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                text = "يعرض ${seller?.name ?: ""} بيع «${tile.name}» على ${buyer?.name ?: ""} بمبلغ ${offer.price} جنيه.",
                color = BankColors.TextPrimary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BankColors.Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Danger)
                ) {
                    Text("رفض", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onAccept,
                    enabled = (buyer?.cash ?: 0) >= offer.price,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.Success, contentColor = BankColors.Background)
                ) {
                    Text("قبول (${offer.price} ج)", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/**
 * Secret Auction Modal ("مزاد سري"):
 * - Collects secret bids from any human opponents (AI bids are already computed realistically).
 * - Displays all bids to the seller so they choose which bid to accept or cancel.
 */
@Composable
fun SecretAuctionModal(
    auction: PendingAction.SecretAuction,
    state: GameState,
    onSubmitHumanBid: (Int, Int) -> Unit,
    onAcceptBid: (Int) -> Unit,
    onCancelAuction: () -> Unit
) {
    val tile = BoardData.tileAt(auction.tileIndex)
    val seller = state.players.firstOrNull { it.id == auction.sellerId }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 350.dp, max = 460.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.6.dp, BankColors.Gold, RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🔨 مزاد سري على ${tile.name}", color = BankColors.Gold, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

            if (!auction.biddingComplete && auction.pendingHumanBidderIds.isNotEmpty()) {
                val bidderId = auction.pendingHumanBidderIds.first()
                val bidder = state.players.first { it.id == bidderId }
                var bidAmount by remember(bidderId) { mutableIntStateOf(minOf(tile.price, bidder.cash).coerceAtLeast(0)) }

                Text(
                    text = "دور ${bidder.name} لتقديم عرض سري (رصيدك: ${bidder.cash} جنيه):",
                    color = BankColors.TextPrimary,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SmallActionChip("-50 ج", bidAmount >= 50, BankColors.GoldLight) { bidAmount = (bidAmount - 50).coerceAtLeast(0) }
                    Text("$bidAmount جنيه", color = BankColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    SmallActionChip("+50 ج", bidAmount + 50 <= bidder.cash, BankColors.GoldLight) { bidAmount = (bidAmount + 50).coerceAtMost(bidder.cash) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSubmitHumanBid(bidderId, 0) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, BankColors.Border)
                    ) {
                        Text("انسحاب", color = BankColors.TextSecondary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onSubmitHumanBid(bidderId, bidAmount) },
                        enabled = bidAmount > 0 && bidAmount <= bidder.cash,
                        modifier = Modifier.weight(1.2f),
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
                    ) {
                        Text("تقديم العرض السري", fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
                // Seller reviews all submitted bids and chooses one!
                Text(
                    text = "العروض السرية المقدّمة لـ ${seller?.name ?: ""} — اختر العرض الذي تقبله:",
                    color = BankColors.TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                val sortedBids = auction.submittedBids.entries.sortedByDescending { it.value }
                if (sortedBids.isEmpty()) {
                    Text("لم يتقدم أحد بعرض شراء.", color = BankColors.Danger, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        sortedBids.forEach { (bidderId, amount) ->
                            val bidder = state.players.firstOrNull { it.id == bidderId }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BankColors.SurfaceElevated)
                                    .border(1.dp, BankColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${bidder?.avatar?.badgeEmoji ?: ""} ${bidder?.name ?: ""}: $amount جنيه",
                                    color = BankColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp
                                )
                                Button(
                                    onClick = { onAcceptBid(bidderId) },
                                    shape = RoundedCornerShape(7.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.Success, contentColor = BankColors.Background),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("قبول", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onCancelAuction,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, BankColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary)
                ) {
                    Text("إلغاء المزاد والاحتفاظ بالمدينة", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

/**
 * Luxury Card Modal for حظك and محاكمة decks.
 */
@Composable
fun CardDrawnModal(
    card: GameCard,
    isAiTurn: Boolean = false,
    onExecute: () -> Unit
) {
    val isLuck = card.deck == CardDeckType.LUCK
    val accent = if (isLuck) BankColors.Gold else BankColors.CourtAccent
    val icon = if (isLuck) Icons.Default.AutoAwesome else Icons.Default.Gavel

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 320.dp, max = 420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.8.dp, accent, RoundedCornerShape(16.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Text("بطاقة ${card.deck.arabicName}", color = accent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }

            Text(
                text = card.title,
                color = BankColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BankColors.SurfaceElevated)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = card.description,
                    color = BankColors.TextPrimary,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center
                )
            }

            if (isAiTurn) {
                Text("جارٍ تنفيذ البطاقة تلقائياً...", color = BankColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            } else {
                Button(
                    onClick = onExecute,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (isLuck) BankColors.Background else Color.White
                    )
                ) {
                    Text("تنفيذ البطاقة", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun ChooseCardDeckModal(onChooseDeck: (CardDeckType) -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.5.dp, BankColors.Gold, RoundedCornerShape(16.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("أسحب ورقة حظك أو محاكمة", color = BankColors.Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Text("اختر الرزمة التي ترغب بالسحب منها:", color = BankColors.TextSecondary, fontSize = 12.sp)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DeckChoiceCard("حظك", "مكافآت وأمان", BankColors.Gold, Icons.Default.AutoAwesome, { onChooseDeck(CardDeckType.LUCK) }, Modifier.weight(1f))
                DeckChoiceCard("محاكمة", "أحكام وغرامات", BankColors.CourtAccent, Icons.Default.Gavel, { onChooseDeck(CardDeckType.COURT) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DeckChoiceCard(
    title: String,
    subtitle: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.5.dp, accent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
        Text(title, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(subtitle, color = BankColors.TextSecondary, fontSize = 11.sp)
    }
}

/**
 * Building & Asset Management Modal ("إدارة المباني والأملاك").
 */
@Composable
fun ManagePropertiesModal(
    state: GameState,
    onBuildTier: (Int, BuildingTier) -> Unit,
    onReturnBuilding: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onStartSecretAuction: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val player = state.currentPlayer
    val ownedProps = state.properties.values
        .filter { it.ownerId == player.id }
        .sortedBy { it.tileIndex }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 380.dp, max = 560.dp)
                .heightIn(max = 365.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.4.dp, BankColors.Gold, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("إدارة المباني والأملاك", color = BankColors.Gold, fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("رصيدك: ${player.cash} جنيه", color = BankColors.GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (ownedProps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا تملك أي مدن أو مرافق بعد.", color = BankColors.TextSecondary, fontSize = 13.sp)
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ownedProps.forEach { prop ->
                        val tile = BoardData.tileAt(prop.tileIndex)
                        PropertyManageItem(
                            tile = tile,
                            state = state,
                            onBuildTier = { tier -> onBuildTier(tile.index, tier) },
                            onReturnBuilding = { onReturnBuilding(tile.index) },
                            onMortgage = { onMortgage(tile.index) },
                            onUnmortgage = { onUnmortgage(tile.index) },
                            onAuction = {
                                onDismiss()
                                onStartSecretAuction(tile.index)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
                ) {
                    Text("تم", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun PropertyManageItem(
    tile: Tile,
    state: GameState,
    onBuildTier: (BuildingTier) -> Unit,
    onReturnBuilding: () -> Unit,
    onMortgage: () -> Unit,
    onUnmortgage: () -> Unit,
    onAuction: () -> Unit
) {
    val player = state.currentPlayer
    val prop = state.properties[tile.index] ?: return
    val groupColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Border
    val higherTiers = if (tile.type == TileType.CITY) prop.buildingTier.higherTiers() else emptyList()
    val canReturn = GameEngine.canReturnBuilding(state, player.id, tile.index)
    val canMort = GameEngine.canMortgage(state, player.id, tile.index)
    val canUnmort = GameEngine.canUnmortgage(state, player.id, tile.index)
    val canTrade = GameEngine.canSellOrAuction(state, player.id, tile.index)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.dp, groupColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier.size(width = 8.dp, height = 16.dp).clip(RoundedCornerShape(3.dp)).background(groupColor)
                )
                tile.flag?.let { ArabFlagBadge(flag = it, width = 20.dp, height = 13.dp) }
                Text(tile.name, color = BankColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                if (prop.isMortgaged) {
                    Text("(مرهونة)", color = BankColors.Danger, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                } else {
                    BuildingTierBadge(tier = prop.buildingTier, compact = false)
                }
            }
            Text("إيجار: ${GameEngine.calculateRent(state, tile)} ج", color = BankColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        if (higherTiers.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                higherTiers.forEach { target ->
                    val cost = tile.upgradeCost(prop.buildingTier, target)
                    SmallActionChip(
                        label = "${target.arabicName} ($cost ج)",
                        enabled = GameEngine.canBuildTier(state, player.id, tile.index, target),
                        accent = BankColors.Gold,
                        onClick = { onBuildTier(target) }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (canReturn) {
                SmallActionChip(
                    label = "إعادة مبنى (+${tile.returnBuildingRefund(prop.buildingTier)} ج)",
                    enabled = true,
                    accent = BankColors.GoldLight,
                    onClick = onReturnBuilding
                )
            }
            if (prop.isMortgaged) {
                SmallActionChip("فك رهن (${tile.unmortgageCost()} ج)", canUnmort, BankColors.Success, onUnmortgage)
            } else {
                SmallActionChip("رهن (+${tile.mortgageValue()} ج)", canMort, BankColors.Danger, onMortgage)
            }
            if (canTrade) {
                SmallActionChip("مزاد سري", true, BankColors.Success, onAuction)
            }
        }
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) accent.copy(alpha = 0.18f) else BankColors.Background)
            .border(1.dp, if (enabled) accent else BankColors.Border, RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (enabled) accent else BankColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun InfoNoticeModal(notice: PendingAction.InfoNotice, onDismiss: () -> Unit) {
    val accent = Color(notice.accentHex)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 310.dp, max = 400.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.4.dp, accent, RoundedCornerShape(16.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(notice.title, color = accent, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(notice.message, color = BankColors.TextPrimary, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 19.sp)
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
            ) {
                Text("حسناً", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun GameOverModal(
    gameOver: PendingAction.GameOver,
    state: GameState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val winner = state.players.firstOrNull { it.id == gameOver.winnerId }
    val ranked = state.players.sortedWith(
        compareByDescending<Player> { it.id == gameOver.winnerId }
            .thenByDescending { !it.isBankrupt }
            .thenByDescending { GameEngine.calculateNetWorth(state, it.id) }
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.dp, max = 480.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(BankColors.Surface)
                .border(2.dp, BankColors.Gold, RoundedCornerShape(18.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BankColors.Gold, modifier = Modifier.size(38.dp))
            Text(
                text = "انتهت اللعبة — مبروك ${winner?.name ?: ""}!",
                color = BankColors.Gold,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(gameOver.reason, color = BankColors.TextPrimary, fontSize = 12.5.sp, textAlign = TextAlign.Center)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BankColors.SurfaceElevated)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ranked.forEachIndexed { idx, p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("${idx + 1}.", color = BankColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            Text(p.avatar.badgeEmoji, fontSize = 12.sp)
                            Text(p.name, color = BankColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Text(
                            text = if (p.isBankrupt) "مفلس" else "${p.cash} ج (صافي ${GameEngine.calculateNetWorth(state, p.id)} ج)",
                            color = if (p.isBankrupt) BankColors.Danger else BankColors.GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BankColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary)
                ) {
                    Text("القائمة الرئيسية", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
                Button(
                    onClick = onPlayAgain,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BankColors.Gold, contentColor = BankColors.Background)
                ) {
                    Text("لعب مجدداً", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}
