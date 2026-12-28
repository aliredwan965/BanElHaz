package com.bankelhazz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.bankelhazz.model.DiceMode
import com.bankelhazz.model.GameCard
import com.bankelhazz.model.GameState
import com.bankelhazz.model.PendingAction
import com.bankelhazz.model.PlayerType
import com.bankelhazz.model.Tile
import com.bankelhazz.model.TileType
import com.bankelhazz.ui.components.ArabFlagBadge
import com.bankelhazz.ui.components.BuildingTierBadge
import com.bankelhazz.ui.theme.BankColors

/**
 * Property Deed / Tile Inspector Modal (صك الملكية).
 */
@Composable
fun PropertyDeedModal(
    tile: Tile,
    state: GameState,
    onBuild: (Int) -> Unit,
    onSellBuilding: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onSellProperty: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val prop = state.properties[tile.index]
    val owner = prop?.ownerId?.let { id -> state.players.firstOrNull { it.id == id } }
    val currentPlayer = state.currentPlayer
    val canManage = owner?.id == currentPlayer.id && !currentPlayer.isBot && state.winnerId == null
    val groupColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Gold

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 460.dp)
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.4.dp, groupColor, RoundedCornerShape(16.dp))
        ) {
            // Color header banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupColor.copy(alpha = 0.22f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            text = tile.name,
                            color = BankColors.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                        val subtitle = when {
                            tile.colorGroup != null -> "مجموعة ${tile.colorGroup.arabicName}"
                            tile.type == TileType.TRAIN_UTILITY -> "مرفق نقل — قطار"
                            tile.type == TileType.GAS_UTILITY -> "مرفق وقود"
                            else -> "خانة خاصة"
                        }
                        Text(text = subtitle, color = groupColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (tile.isPurchasable) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BankColors.Background)
                            .border(1.dp, BankColors.Gold, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${tile.price} جنيه",
                            color = BankColors.GoldLight,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tile.colorGroup?.isSoloGroup == true) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0x22EAB308))
                            .border(1.dp, Color(0xFFEAB308), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "★ استثناء الأقصر الذهبية: يمكنك البناء عليها فوراً عند امتلاكها منفردة دون الحاجة لمدن أخرى!",
                            color = Color(0xFFFDE047),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (tile.type == TileType.CITY) {
                    val ownsGroup = owner != null && tile.colorGroup != null &&
                        GameEngine.ownsFullColorGroup(state, owner.id, tile.colorGroup)

                    DeedRow("المالك الحالي", owner?.name ?: "متاح للشراء (البنك)", owner?.let { Color(it.tokenStyle.hexColor) } ?: BankColors.Success)
                    if (prop != null && prop.isMortgaged) {
                        DeedRow("الحالة", "مرهونة (لا تُحصّل إيجاراً)", BankColors.Danger)
                    } else if (prop != null && prop.buildingTier != BuildingTier.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("المبنى الحالي", color = BankColors.TextSecondary, fontSize = 12.sp)
                            BuildingTierBadge(tier = prop.buildingTier, compact = false)
                        }
                    }

                    HorizontalDivider(color = BankColors.Border)
                    Text("جدول الإيجارات والمباني", color = BankColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)

                    DeedRow("الإيجار الأساسي", "${tile.baseRent} جنيه")
                    if (tile.colorGroup?.isSoloGroup == false) {
                        DeedRow("إيجار كامل المجموعة", "${tile.fullGroupRent()} جنيه", if (ownsGroup && prop?.buildingTier == BuildingTier.NONE) BankColors.Gold else BankColors.TextPrimary)
                    }
                    DeedRow("مع كراج (بناء: ${tile.buildCost(BuildingTier.GARAGE)} جنيه)", "${tile.rentForTier(BuildingTier.GARAGE, true)} جنيه")
                    DeedRow("مع استراحة (بناء: ${tile.buildCost(BuildingTier.REST_HOUSE)} جنيه)", "${tile.rentForTier(BuildingTier.REST_HOUSE, true)} جنيه")
                    DeedRow("مع سوق (بناء: ${tile.buildCost(BuildingTier.MARKET)} جنيه)", "${tile.rentForTier(BuildingTier.MARKET, true)} جنيه")

                    HorizontalDivider(color = BankColors.Border)
                    DeedRow("قيمة الرهن (50%)", "${tile.mortgageValue()} جنيه")
                    DeedRow("فك الرهن (+10%)", "${tile.unmortgageCost()} جنيه")
                } else if (tile.type == TileType.TRAIN_UTILITY || tile.type == TileType.GAS_UTILITY) {
                    DeedRow("المالك الحالي", owner?.name ?: "متاح للشراء (البنك)", owner?.let { Color(it.tokenStyle.hexColor) } ?: BankColors.Success)
                    if (tile.type == TileType.TRAIN_UTILITY) {
                        DeedRow("رسوم التذكرة للمالك", "${BoardData.TRAIN_OWNER_FEE} جنيه")
                        DeedRow("رسوم التذكرة للبنك (غير مملوك)", "${BoardData.TRAIN_UNOWNED_FEE} جنيه")
                    } else {
                        DeedRow("رسوم الوقود للمالك", "مجموع النرد × ${BoardData.GAS_PER_PIP_FEE} جنيه")
                    }
                    DeedRow("قيمة الرهن", "${tile.mortgageValue()} جنيه")
                    DeedRow("فك الرهن", "${tile.unmortgageCost()} جنيه")
                    Text("ملاحظة: لا يمكن تشييد مباني على المرافق.", color = BankColors.TextSecondary, fontSize = 11.sp)
                } else {
                    val info = when (tile.type) {
                        TileType.START -> "خانة البداية: استلم +200 جنيه في كل مرة تمر بها أو تتوقف عندها."
                        TileType.JAIL -> "السجن: زيارة عابرة عند النزول العادي، أو الحبس عند أمر المحاكمة أو 3 دبل متتالية."
                        TileType.CLUB -> "نادي الحظ: استراحة آمنة. عند تفعيل صندوق الغرامات، يحصل الزائر على جميع غرامات البنك المتراكمة (الحالي: ${state.clubFinesPot} جنيه)."
                        TileType.LUCK_CARD -> "خانة حظك: اسحب بطاقة من رزمة حظك (12 بطاقة متنوعة)."
                        TileType.COURT_CARD -> "خانة محاكمة: اسحب بطاقة من رزمة محاكمة (12 بطاقة متنوعة)."
                        TileType.CARD_CHOICE -> "خانة الاختيار: اختر بنفسك سحب ورقة من حظك أو من محاكمة."
                        else -> ""
                    }
                    Text(text = info, color = BankColors.TextPrimary, fontSize = 12.5.sp, lineHeight = 19.sp)
                }

                // Owner management actions
                if (canManage) {
                    HorizontalDivider(color = BankColors.Border)
                    val canBuild = GameEngine.canBuildOn(state, currentPlayer.id, tile.index)
                    val nextTier = prop.buildingTier.next()
                    val canSellBld = GameEngine.canSellBuilding(state, currentPlayer.id, tile.index)
                    val canMort = GameEngine.canMortgage(state, currentPlayer.id, tile.index)
                    val canUnmort = GameEngine.canUnmortgage(state, currentPlayer.id, tile.index)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (tile.type == TileType.CITY && nextTier != null) {
                            Button(
                                onClick = { onBuild(tile.index) },
                                enabled = canBuild,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BankColors.Gold,
                                    contentColor = BankColors.Background
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
                            ) {
                                Text(
                                    "بناء ${nextTier.arabicName} (${tile.buildCost(nextTier)} ج)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        if (canSellBld) {
                            OutlinedButton(
                                onClick = { onSellBuilding(tile.index) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Gold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.GoldLight),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
                            ) {
                                Text("بيع ${prop.buildingTier.arabicName}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (prop.isMortgaged) {
                            OutlinedButton(
                                onClick = { onUnmortgage(tile.index) },
                                enabled = canUnmort,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Success),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Success),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
                            ) {
                                Text("فك رهن (${tile.unmortgageCost()} ج)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMortgage(tile.index) },
                                enabled = canMort,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, BankColors.Border),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
                            ) {
                                Text("رهن (+${tile.mortgageValue()} ج)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { onSellProperty(tile.index) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BankColors.Danger),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Danger),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp)
                        ) {
                            Text("بيع للبنك", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BankColors.Background)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.SurfaceElevated,
                        contentColor = BankColors.TextPrimary
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text("إغلاق", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeedRow(
    label: String,
    value: String,
    valueColor: Color = BankColors.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = BankColors.TextSecondary, fontSize = 11.5.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tile.flag?.let { ArabFlagBadge(flag = it, width = 28.dp, height = 18.dp) }
                    Column {
                        Text("فرصة استثمارية", color = BankColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(tile.name, color = BankColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    text = "${tile.price} جنيه",
                    color = BankColors.Gold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            groupColor
                        )
                    }
                } else if (tile.type == TileType.TRAIN_UTILITY) {
                    DeedRow("تذكرة القطار للمالك", "${BoardData.TRAIN_OWNER_FEE} جنيه")
                    Text("ملاحظة: عند التخطي تُدفع تذكرة بقيمة 25 جنيه للبنك.", color = BankColors.TextSecondary, fontSize = 11.sp)
                } else if (tile.type == TileType.GAS_UTILITY) {
                    DeedRow("رسوم المحطة للمالك", "مجموع النرد × 10 جنيه")
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BankColors.Gold,
                            contentColor = BankColors.Background
                        )
                    ) {
                        Text("شراء (${tile.price} جنيه)", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                Text(
                    text = "بطاقة ${card.deck.arabicName}",
                    color = accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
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
                Text(
                    text = "جارٍ تنفيذ البطاقة تلقائياً...",
                    color = BankColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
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

/**
 * Deck Choice Modal for Tile 31 ("أسحب ورقة حظك أو محاكمة").
 */
@Composable
fun ChooseCardDeckModal(
    onChooseDeck: (CardDeckType) -> Unit
) {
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
            Text(
                text = "أسحب ورقة حظك أو محاكمة",
                color = BankColors.Gold,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "اختر الرزمة التي ترغب بالسحب منها:",
                color = BankColors.TextSecondary,
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeckChoiceCard(
                    title = "حظك",
                    subtitle = "مكافآت ومفاجآت",
                    accent = BankColors.Gold,
                    icon = Icons.Default.AutoAwesome,
                    onClick = { onChooseDeck(CardDeckType.LUCK) },
                    modifier = Modifier.weight(1f)
                )
                DeckChoiceCard(
                    title = "محاكمة",
                    subtitle = "أحكام وغرامات",
                    accent = BankColors.CourtAccent,
                    icon = Icons.Default.Gavel,
                    onClick = { onChooseDeck(CardDeckType.COURT) },
                    modifier = Modifier.weight(1f)
                )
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
 * Jail Options Modal (السجن).
 */
@Composable
fun JailOptionsModal(
    state: GameState,
    onPayFine: () -> Unit,
    onUsePardon: () -> Unit,
    onWaitOrRoll: () -> Unit
) {
    val player = state.currentPlayer
    val canPayFine = player.cash >= BoardData.JAIL_FINE
    val hasPardon = player.jailPardonCards > 0
    val waitLabel = if (state.settings.diceMode == DiceMode.TWO_DICE) {
        "محاولة رمي دبل / انتظار (${player.jailTurnsRemaining} أدوار)"
    } else {
        "الانتظار في السجن (متبقي ${player.jailTurnsRemaining} دور)"
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 440.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.5.dp, BankColors.Danger, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BankColors.Danger, modifier = Modifier.size(22.dp))
                Text("${player.name} في السجن", color = BankColors.Danger, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = "لا يزال بإمكانك تحصيل الإيجار من مدنك أثناء وجودك في السجن. اختر طريقة الخروج:",
                color = BankColors.TextSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onPayFine,
                enabled = canPayFine,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BankColors.Gold,
                    contentColor = BankColors.Background
                )
            ) {
                Text("دفع كفالة (${BoardData.JAIL_FINE} جنيه) واللعب فوراً", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }

            if (hasPardon) {
                Button(
                    onClick = onUsePardon,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Success,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("استخدام بطاقة العفو (لديك ${player.jailPardonCards})", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }

            OutlinedButton(
                onClick = onWaitOrRoll,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BankColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary)
            ) {
                Text(waitLabel, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
            }
        }
    }
}

/**
 * Building & Asset Management Modal (إدارة المباني والأملاك).
 */
@Composable
fun ManagePropertiesModal(
    state: GameState,
    onBuild: (Int) -> Unit,
    onSellBuilding: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onSellProperty: (Int) -> Unit,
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
                .heightIn(max = 360.dp)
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
                Text("إدارة المباني والأملاك", color = BankColors.Gold, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text("رصيدك: ${player.cash} جنيه", color = BankColors.GoldLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (ownedProps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("لا تملك أي مدن أو مرافق بعد.", color = BankColors.TextSecondary, fontSize = 13.sp)
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ownedProps.forEach { prop ->
                        val tile = BoardData.tileAt(prop.tileIndex)
                        PropertyManageItem(
                            tile = tile,
                            state = state,
                            onBuild = { onBuild(tile.index) },
                            onSellBuilding = { onSellBuilding(tile.index) },
                            onMortgage = { onMortgage(tile.index) },
                            onUnmortgage = { onUnmortgage(tile.index) },
                            onSellProperty = { onSellProperty(tile.index) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Gold,
                        contentColor = BankColors.Background
                    )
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
    onBuild: () -> Unit,
    onSellBuilding: () -> Unit,
    onMortgage: () -> Unit,
    onUnmortgage: () -> Unit,
    onSellProperty: () -> Unit
) {
    val player = state.currentPlayer
    val prop = state.properties[tile.index] ?: return
    val groupColor = tile.colorGroup?.let { Color(it.hexColor) } ?: BankColors.Border
    val canBuild = GameEngine.canBuildOn(state, player.id, tile.index)
    val nextTier = prop.buildingTier.next()
    val canSellBld = GameEngine.canSellBuilding(state, player.id, tile.index)
    val canMort = GameEngine.canMortgage(state, player.id, tile.index)
    val canUnmort = GameEngine.canUnmortgage(state, player.id, tile.index)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.dp, groupColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 8.dp, height = 18.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(groupColor)
                )
                tile.flag?.let { ArabFlagBadge(flag = it, width = 20.dp, height = 13.dp) }
                Text(tile.name, color = BankColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (prop.isMortgaged) {
                    Text("(مرهونة)", color = BankColors.Danger, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                } else {
                    BuildingTierBadge(tier = prop.buildingTier, compact = false)
                }
            }
            Text("إيجار: ${GameEngine.calculateRent(state, tile)} ج", color = BankColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (tile.type == TileType.CITY && nextTier != null) {
                SmallActionChip(
                    label = "بناء ${nextTier.arabicName} (${tile.buildCost(nextTier)} ج)",
                    enabled = canBuild,
                    accent = BankColors.Gold,
                    onClick = onBuild
                )
            }
            if (canSellBld) {
                SmallActionChip(
                    label = "بيع مبنى (+${tile.sellBuildingRefund(prop.buildingTier)} ج)",
                    enabled = true,
                    accent = BankColors.GoldLight,
                    onClick = onSellBuilding
                )
            }
            if (prop.isMortgaged) {
                SmallActionChip(
                    label = "فك رهن (${tile.unmortgageCost()} ج)",
                    enabled = canUnmort,
                    accent = BankColors.Success,
                    onClick = onUnmortgage
                )
            } else {
                SmallActionChip(
                    label = "رهن (+${tile.mortgageValue()} ج)",
                    enabled = canMort,
                    accent = BankColors.TextSecondary,
                    onClick = onMortgage
                )
            }
            SmallActionChip(
                label = "بيع للبنك",
                enabled = true,
                accent = BankColors.Danger,
                onClick = onSellProperty
            )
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
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = if (enabled) accent else BankColors.TextMuted,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Debt Resolution Modal (raise cash via mortgage/sell or declare bankruptcy).
 */
@Composable
fun DebtResolutionModal(
    debt: PendingAction.DebtResolution,
    state: GameState,
    onSellBuilding: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onSellProperty: (Int) -> Unit,
    onSettleDebt: () -> Unit,
    onDeclareBankruptcy: () -> Unit
) {
    val player = state.currentPlayer
    val canPay = player.cash >= debt.amountOwed
    val ownedProps = state.properties.values.filter { it.ownerId == player.id }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 380.dp, max = 540.dp)
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.6.dp, BankColors.Danger, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = BankColors.Danger)
                Text("تسوية مستحقات مالية", color = BankColors.Danger, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                text = "المطلوب من ${player.name}: ${debt.amountOwed} جنيه (${debt.reason}) — رصيدك الحالي: ${player.cash} جنيه",
                color = BankColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (ownedProps.isEmpty()) {
                    Text(
                        "لا تملك أصولاً لرهنها أو بيعها.",
                        color = BankColors.TextSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    ownedProps.forEach { prop ->
                        val tile = BoardData.tileAt(prop.tileIndex)
                        PropertyManageItem(
                            tile = tile,
                            state = state,
                            onBuild = {},
                            onSellBuilding = { onSellBuilding(tile.index) },
                            onMortgage = { onMortgage(tile.index) },
                            onUnmortgage = {},
                            onSellProperty = { onSellProperty(tile.index) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDeclareBankruptcy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BankColors.Danger),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Danger)
                ) {
                    Text("إعلان الإفلاس", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
                Button(
                    onClick = onSettleDebt,
                    enabled = canPay,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Success,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("سداد ${debt.amountOwed} جنيه", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Clean luxury notice modal for rent paid / club pot / triples jail.
 */
@Composable
fun InfoNoticeModal(
    notice: PendingAction.InfoNotice,
    onDismiss: () -> Unit
) {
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
            Text(
                text = notice.message,
                color = BankColors.TextPrimary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BankColors.Gold,
                    contentColor = BankColors.Background
                )
            ) {
                Text("حسناً", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
        }
    }
}

/**
 * Game Over Modal (انتهت اللعبة).
 */
@Composable
fun GameOverModal(
    gameOver: PendingAction.GameOver,
    state: GameState,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val winner = state.players.firstOrNull { it.id == gameOver.winnerId }
    val ranked = state.players.sortedWith(
        compareByDescending<com.bankelhazz.model.Player> { it.id == gameOver.winnerId }
            .thenByDescending { !it.isBankrupt }
            .thenByDescending { it.cash }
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
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BankColors.Gold, modifier = Modifier.size(40.dp))
            Text(
                text = "انتهت اللعبة — مبروك ${winner?.name ?: ""}!",
                color = BankColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = gameOver.reason,
                color = BankColors.TextPrimary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BankColors.SurfaceElevated)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ranked.forEachIndexed { idx, p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${idx + 1}.", color = BankColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(p.tokenStyle.symbol, color = Color(p.tokenStyle.hexColor), fontSize = 13.sp)
                            Text(p.name, color = BankColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Text(
                            text = if (p.isBankrupt) "مفلس" else "${p.cash} جنيه (أصول ${GameEngine.calculateNetWorth(state, p.id)} ج)",
                            color = if (p.isBankrupt) BankColors.Danger else BankColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Gold,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("لعب مجدداً", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}
