package com.bankelhazz.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bankelhazz.model.CashPaymentBreakdown
import com.bankelhazz.model.Player
import com.bankelhazz.ui.theme.BankColors
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Sleek dark-and-gold Starting Turn Wheel ("عجلة البداية") that randomly picks
 * which player goes first at the start of every new match.
 */
@Composable
fun StartingWheelModal(
    players: List<Player>,
    onWinnerSelected: (Int) -> Unit
) {
    val count = players.size.coerceAtLeast(2)
    val chosenIndex = remember { Random.nextInt(count) }
    val sweepAngle = 360f / count
    // Pointer sits at top (270° in Canvas coordinates). Target rotation lands chosen segment center under 270°.
    val segmentCenter = chosenIndex * sweepAngle + sweepAngle / 2f
    val targetRotation = remember {
        val spins = 5 * 360f
        spins + ((270f - segmentCenter) % 360f + 360f) % 360f
    }

    val rotation = remember { Animatable(0f) }
    var spinFinished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(250L)
        rotation.animateTo(
            targetValue = targetRotation,
            animationSpec = tween(
                durationMillis = 2700,
                easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1.0f)
            )
        )
        spinFinished = true
    }

    val winner = players[chosenIndex]

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 430.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(BankColors.Surface)
                .border(1.8.dp, BankColors.Gold, RoundedCornerShape(18.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "عجلة البداية",
                color = BankColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Spinning Wheel Canvas with Top Golden Pointer
                Box(
                    modifier = Modifier.size(168.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(152.dp)
                            .rotate(rotation.value)
                    ) {
                        val diameter = size.minDimension
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val arcSize = Size(diameter, diameter)

                        players.forEachIndexed { idx, p ->
                            val startAngle = idx * sweepAngle
                            drawArc(
                                color = Color(p.tokenStyle.hexColor),
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize
                            )
                            drawArc(
                                color = Color(0xFF121417),
                                startAngle = startAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = 2.5f)
                            )
                        }

                        // Outer golden rim
                        drawCircle(
                            color = Color(0xFFF59E0B),
                            radius = diameter / 2f,
                            center = center,
                            style = Stroke(width = 5f)
                        )
                        // Center hub
                        drawCircle(color = Color(0xFF121417), radius = diameter * 0.16f, center = center)
                        drawCircle(color = Color(0xFFF59E0B), radius = diameter * 0.16f, center = center, style = Stroke(width = 3f))
                    }

                    // Crisp golden top pointer triangle
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 20.dp, height = 16.dp)
                    ) {
                        val p = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 0f)
                            lineTo(size.width, 0f)
                            close()
                        }
                        drawPath(p, color = Color(0xFFFBBF24))
                        drawPath(p, color = Color(0xFF121417), style = Stroke(width = 2f))
                    }
                }

                // Legend & Winner Reveal
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    players.forEachIndexed { idx, p ->
                        val isWinner = spinFinished && idx == chosenIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isWinner) Color(0x33F59E0B) else Color.Transparent)
                                .border(
                                    width = if (isWinner) 1.dp else 0.dp,
                                    color = if (isWinner) BankColors.Gold else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(p.tokenStyle.hexColor))
                            )
                            Text(
                                text = "${p.avatar.badgeEmoji} ${p.name}",
                                color = if (isWinner) BankColors.GoldLight else BankColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (spinFinished) {
                Text(
                    text = "🎉 يبدأ اللعب أولاً: ${winner.name}!",
                    color = BankColors.GoldLight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = { onWinnerSelected(chosenIndex) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Gold,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("ابدأ الجولة", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            } else {
                Text(
                    text = "جارٍ تدوير العجلة لاختيار البادئ...",
                    color = BankColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Compact floating Egyptian paper-money payment breakdown ("الدفع بالورق") toast
 * displaying bills handed over and change returned (or bank-pays-for-you coverage).
 */
@Composable
fun CashPaymentBanner(
    payment: CashPaymentBreakdown?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = payment != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (payment != null) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xF0181C24))
                    .border(
                        1.2.dp,
                        if (payment.coveredByBankCard) BankColors.Success else BankColors.Gold,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (payment.coveredByBankCard) {
                    Text(
                        text = "🏦 البنك دفع ${payment.amountDue} جنيه عن ${payment.payerName}!",
                        color = BankColors.Success,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Text(
                        text = "💵 الدفع بالورق: ${payment.payerName} ← ${payment.receiverName} (${payment.amountDue} ج)",
                        color = BankColors.GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        payment.billsHanded.take(5).forEach { bill ->
                            PaperBillChip(amount = bill, isChange = false)
                        }
                        if (payment.changeReturned.isNotEmpty()) {
                            Text("باقي:", color = BankColors.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            payment.changeReturned.take(3).forEach { ch ->
                                PaperBillChip(amount = ch, isChange = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaperBillChip(amount: Int, isChange: Boolean) {
    val bg = when {
        isChange -> Color(0xFF14532D)
        amount >= 200 -> Color(0xFF78350F)
        amount >= 100 -> Color(0xFF7F1D1D)
        amount >= 50 -> Color(0xFF1E3A8A)
        else -> Color(0xFF374151)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(0.8.dp, if (isChange) BankColors.Success else BankColors.Gold, RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = "$amount ج",
            color = Color(0xFFFFFBEB),
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
