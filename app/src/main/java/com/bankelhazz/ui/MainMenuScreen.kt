package com.bankelhazz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bankelhazz.model.ColorGroup
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.GameState
import com.bankelhazz.model.WinCondition
import com.bankelhazz.ui.components.BankElHazzEmblem
import com.bankelhazz.ui.theme.BankColors

@Composable
fun MainMenuScreen(
    savedGame: GameState?,
    settings: GameSettings,
    onNewGame: () -> Unit,
    onResumeGame: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Background)
            .padding(24.dp)
    ) {
        // Subtle luxury outer frame
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, BankColors.Border, RoundedCornerShape(18.dp))
                .background(BankColors.Background)
                .padding(horizontal = 32.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Right Side (RTL start): Emblem, Luxury Showcase & Group Palette Strip
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.Start
                ) {
                    BankElHazzEmblem(compact = false)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "لعبة اللوح العربية الكلاسيكية",
                        color = BankColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "امتلك أشهر المدن العربية، شيّد الكراجات والاستراحات والأسواق، ونافس حتى تحقيق المستهدف أو السيطرة الكاملة على اللوحة.",
                        color = BankColors.TextSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // 9 Color Group luxury bar preview
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColorGroup.entries.forEach { group ->
                            Box(
                                modifier = Modifier
                                    .size(width = 22.dp, height = 7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(group.hexColor))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quick current settings summary pills
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MenuInfoChip("النرد: ${settings.diceMode.arabicName}")
                        val goalLabel = if (settings.winCondition == WinCondition.RICHEST_NET_WORTH) {
                            "المستهدف: ${settings.targetWealth} جنيه"
                        } else {
                            "آخر لاعب غير مفلس"
                        }
                        MenuInfoChip(goalLabel)
                    }
                }

                // Left Side (RTL end): Action Panel
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BankColors.Surface)
                        .border(1.dp, BankColors.Border, RoundedCornerShape(14.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = onNewGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BankColors.Gold,
                            contentColor = BankColors.Background
                        )
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("لعب الآن", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }

                    if (savedGame != null && savedGame.winnerId == null) {
                        OutlinedButton(
                            onClick = onResumeGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, BankColors.Gold),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BankColors.GoldLight,
                                containerColor = Color(0x18F59E0B)
                            )
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "متابعة اللعبة (جولة ${savedGame.turnNumber} • ${savedGame.activePlayers.size} لاعبين)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenRules,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BankColors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BankColors.TextPrimary,
                                containerColor = BankColors.SurfaceElevated
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp), tint = BankColors.Gold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("القوانين", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BankColors.Border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = BankColors.TextPrimary,
                                containerColor = BankColors.SurfaceElevated
                            )
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(17.dp), tint = BankColors.Gold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الإعدادات", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuInfoChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(BankColors.Surface)
            .border(1.dp, BankColors.Border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = BankColors.GoldLight,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
