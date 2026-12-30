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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bankelhazz.model.AvatarStyle
import com.bankelhazz.model.DiceMode
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.PlayerSetupConfig
import com.bankelhazz.model.PlayerType
import com.bankelhazz.model.TokenStyle
import com.bankelhazz.model.WinCondition
import com.bankelhazz.ui.components.CuteCarToken
import com.bankelhazz.ui.theme.BankColors

@Composable
fun SetupScreen(
    initialSettings: GameSettings,
    onBack: () -> Unit,
    onStartGame: (List<PlayerSetupConfig>, GameSettings) -> Unit
) {
    var playerCount by remember { mutableIntStateOf(2) }
    val defaultNames = remember {
        listOf("لاعب 1", "نبيه (AI)", "سلمى (AI)", "طارق (AI)", "ليلى (AI)", "كريم (AI)")
    }
    val playerNames = remember {
        mutableStateListOf("لاعب 1", "نبيه (AI)", "سلمى (AI)", "طارق (AI)", "ليلى (AI)", "كريم (AI)")
    }
    val playerTypes = remember {
        mutableStateListOf(
            PlayerType.HUMAN,
            PlayerType.AI,
            PlayerType.AI,
            PlayerType.AI,
            PlayerType.AI,
            PlayerType.AI
        )
    }
    val playerTokens = remember {
        mutableStateListOf(
            TokenStyle.GOLD_CROWN,
            TokenStyle.CYAN_COMPASS,
            TokenStyle.RUBY_DIAMOND,
            TokenStyle.EMERALD_STAR,
            TokenStyle.SAPPHIRE_SHIELD,
            TokenStyle.AMETHYST_CREST
        )
    }
    val playerAvatars = remember {
        mutableStateListOf(
            AvatarStyle.ENTREPRENEUR,
            AvatarStyle.ROBOT_AI,
            AvatarStyle.INVESTOR,
            AvatarStyle.CAPTAIN,
            AvatarStyle.ARCHITECT,
            AvatarStyle.DIPLOMAT
        )
    }

    var diceMode by remember { mutableStateOf(initialSettings.diceMode) }
    var startingCash by remember { mutableIntStateOf(initialSettings.startingCash) }
    var winCondition by remember { mutableStateOf(initialSettings.winCondition) }
    var targetWealth by remember { mutableIntStateOf(initialSettings.targetWealth) }

    val allNamesValid = (0 until playerCount).all { playerNames[it].trim().isNotEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BankColors.Background)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BankColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.TextPrimary),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("رجوع", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = "إعداد اللعبة",
                    color = BankColors.Gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Button(
                onClick = {
                    val configs = (0 until playerCount).map { idx ->
                        PlayerSetupConfig(
                            name = playerNames[idx].trim().ifEmpty { defaultNames[idx] },
                            type = playerTypes[idx],
                            tokenStyle = playerTokens[idx],
                            avatar = playerAvatars[idx],
                            isAi = (playerTypes[idx] == PlayerType.AI)
                        )
                    }
                    val finalSettings = initialSettings.copy(
                        startingCash = startingCash,
                        diceMode = diceMode,
                        winCondition = winCondition,
                        targetWealth = targetWealth
                    )
                    onStartGame(configs, finalSettings)
                },
                enabled = allNamesValid,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BankColors.Gold,
                    contentColor = BankColors.Background,
                    disabledContainerColor = BankColors.Border,
                    disabledContentColor = BankColors.TextMuted
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 9.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("تدوير عجلة البداية", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main 2-column content
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Right column (RTL): 2–6 Players configuration
            Column(
                modifier = Modifier
                    .weight(1.22f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BankColors.Surface)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عدد اللاعبين (2–6)",
                        color = BankColors.GoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(2, 3, 4, 5, 6).forEach { count ->
                            SegmentedChoiceChip(
                                label = "$count",
                                selected = playerCount == count,
                                onClick = { playerCount = count }
                            )
                        }
                    }
                }

                Text(
                    text = "انقر على السيارة لتغيير اللون، وعلى الشخصية لتغيير الأفاتار:",
                    color = BankColors.TextSecondary,
                    fontSize = 10.5.sp
                )

                for (index in 0 until playerCount) {
                    PlayerConfigRow(
                        index = index,
                        name = playerNames[index],
                        type = playerTypes[index],
                        token = playerTokens[index],
                        avatar = playerAvatars[index],
                        onNameChange = { playerNames[index] = it },
                        onTypeChange = { newType ->
                            playerTypes[index] = newType
                            if (newType == PlayerType.HUMAN && playerNames[index].contains("(AI)")) {
                                playerNames[index] = "لاعب ${index + 1}"
                            } else if (newType == PlayerType.AI && playerNames[index] == "لاعب ${index + 1}") {
                                playerNames[index] = defaultNames[index]
                            }
                        },
                        onCycleToken = {
                            val allTokens = TokenStyle.entries
                            val nextIdx = (allTokens.indexOf(playerTokens[index]) + 1) % allTokens.size
                            playerTokens[index] = allTokens[nextIdx]
                        },
                        onCycleAvatar = {
                            val allAvatars = AvatarStyle.entries
                            val nextIdx = (allAvatars.indexOf(playerAvatars[index]) + 1) % allAvatars.size
                            playerAvatars[index] = allAvatars[nextIdx]
                        }
                    )
                }

                if (!allNamesValid) {
                    Text(
                        text = "يرجى إدخال اسم لكل لاعب قبل بدء اللعب.",
                        color = BankColors.Danger,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Left column (RTL): Rules & Match Settings
            Column(
                modifier = Modifier
                    .weight(0.78f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BankColors.Surface)
                    .border(1.dp, BankColors.Border, RoundedCornerShape(14.dp))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "قواعد الجولة",
                    color = BankColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )

                SettingGroupBlock("وضع النرد") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SegmentedChoiceChip(
                            label = "نرد واحد (1–6)",
                            selected = diceMode == DiceMode.ONE_DIE,
                            onClick = { diceMode = DiceMode.ONE_DIE },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedChoiceChip(
                            label = "نردين (2–12)",
                            selected = diceMode == DiceMode.TWO_DICE,
                            onClick = { diceMode = DiceMode.TWO_DICE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingGroupBlock("رأس المال الابتدائي (الافتراضي 1200 جنيه)") {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(1000, 1200, 1500, 2000).forEach { amount ->
                            SegmentedChoiceChip(
                                label = "$amount ج",
                                selected = startingCash == amount,
                                onClick = { startingCash = amount },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                SettingGroupBlock("نهاية اللعبة") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SegmentedChoiceChip(
                            label = "آخر لاعب متبقٍ",
                            selected = winCondition == WinCondition.LAST_STANDING,
                            onClick = { winCondition = WinCondition.LAST_STANDING },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedChoiceChip(
                            label = "أعلى صافي ثروة",
                            selected = winCondition == WinCondition.RICHEST_NET_WORTH,
                            onClick = { winCondition = WinCondition.RICHEST_NET_WORTH },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (winCondition == WinCondition.RICHEST_NET_WORTH) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3000, 5000, 7000).forEach { target ->
                                SegmentedChoiceChip(
                                    label = "$target ج",
                                    selected = targetWealth == target,
                                    onClick = { targetWealth = target },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(BankColors.SurfaceElevated)
                        .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
                        .padding(9.dp)
                ) {
                    Text(
                        text = "• المرور بالبداية: +250 جنيه\n• النادي: عضوية (150 ج لأول لاعبين) أو دخول 20 ج\n• محطة البنزين: 300 ج (رسوم 40 ج)\n• الأتوبيس السريع: ضعف النرد القادم",
                        color = BankColors.TextSecondary,
                        fontSize = 10.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerConfigRow(
    index: Int,
    name: String,
    type: PlayerType,
    token: TokenStyle,
    avatar: AvatarStyle,
    onNameChange: (String) -> Unit,
    onTypeChange: (PlayerType) -> Unit,
    onCycleToken: () -> Unit,
    onCycleAvatar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Car color selector
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(token.hexColor).copy(alpha = 0.18f))
                .border(1.4.dp, Color(token.hexColor), CircleShape)
                .clickable(onClick = onCycleToken),
            contentAlignment = Alignment.Center
        ) {
            CuteCarToken(
                carColor = Color(token.hexColor),
                isActivePlayer = false,
                rotationDegrees = 0f,
                size = 24.dp
            )
        }

        // Character / Avatar selector
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(BankColors.Background)
                .border(1.dp, BankColors.Gold.copy(alpha = 0.7f), CircleShape)
                .clickable(onClick = onCycleAvatar),
            contentAlignment = Alignment.Center
        ) {
            Text(text = avatar.badgeEmoji, fontSize = 14.sp)
        }

        // Custom name input
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(7.dp))
                .background(BankColors.Background)
                .border(
                    1.dp,
                    if (name.trim().isEmpty()) BankColors.Danger else BankColors.Border,
                    RoundedCornerShape(7.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            if (name.isEmpty()) {
                Text(text = "اسم اللاعب ${index + 1}", color = BankColors.TextMuted, fontSize = 11.5.sp)
            }
            BasicTextField(
                value = name,
                onValueChange = { if (it.length <= 16) onNameChange(it) },
                singleLine = true,
                textStyle = TextStyle(
                    color = BankColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(BankColors.Gold),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Human / AI toggle
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SegmentedChoiceChip(
                label = "بشري",
                selected = type == PlayerType.HUMAN,
                onClick = { onTypeChange(PlayerType.HUMAN) }
            )
            SegmentedChoiceChip(
                label = "AI",
                selected = type == PlayerType.AI,
                onClick = { onTypeChange(PlayerType.AI) }
            )
        }
    }
}

@Composable
private fun SettingGroupBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = title,
            color = BankColors.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
fun SegmentedChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) BankColors.Gold else BankColors.Background)
            .border(
                1.dp,
                if (selected) BankColors.Gold else BankColors.Border,
                RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) BankColors.Background else BankColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
