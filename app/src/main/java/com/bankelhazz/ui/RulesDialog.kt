package com.bankelhazz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bankelhazz.ui.theme.BankColors

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 380.dp, max = 560.dp)
                .heightIn(max = 360.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.2.dp, BankColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(18.dp)
        ) {
            Text(
                text = "قوانين بنك الحظ الأصيلة",
                color = BankColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RuleSection(
                    title = "1. البداية والاقتصاد",
                    body = "يشارك من 2 إلى 6 لاعبين، وتحدد «عجلة البداية» من يبدأ أولاً. يحصل كل لاعب على 1,200 جنيه من البنك، ويقبض +250 جنيهاً في كل مرة يمر أو يتوقف عند خانة البداية."
                )
                RuleSection(
                    title = "2. نظام المباني (جراج ← استراحة ← سوق)",
                    body = "يُفتح البناء بعد امتلاك جميع مدن نفس اللون بشرط ألا تكون أي مدينة فيها مرهونة (استثناء الأقصر البيضاء: يُسمح بالبناء فوراً منفردة!). يمكنك البناء المباشر لأي مستوى أو الترقية بدفع فرق السعر فقط. إعادة المبنى للبنك تسترد 75% من تكلفته. رهن أي مدينة في مجموعة يعيد تلقائياً جميع مباني تلك المجموعة للبنك بنسبة 75%."
                )
                RuleSection(
                    title = "3. الخانات الخاصة",
                    body = "• النادي: عضوية دائمة بـ 150 جنيهاً لأول لاعبين فقط (وبعدها الدخول مجاني)، وغير الأعضاء يدفعون 20 جنيهاً كل زيارة.\n• محطة البنزين: سعرها 300 جنيه (بدون مباني)، ورسومها 40 جنيهاً للمالك.\n• الأتوبيس السريع: يمنحك ضعف رقم النرد في دورك القادم.\n• السجن: تفويت دور واحد ثم الخروج تلقائياً مجاناً، وبطاقة الأمان تحميك تلقائياً."
                )
                RuleSection(
                    title = "4. البيع والمزاد السري والرهن",
                    body = "يمكنك بيع أي مدينة غير مرهونة بالبيع المباشر أو طرحها في مزاد سري. رهن المدينة يمنحك 50% من سعرها مع الاستمرار في تحصيل ربع الإيجار الأساسي (25%). فك الرهن بسداد المبلغ + 10% رسوم. لا يمكن بيع أو عرض المدينة المرهونة للمزاد."
                )
                RuleSection(
                    title = "5. بطاقات حظك ومحاكمة ونهاية اللعبة",
                    body = "البطاقات تُسحب بالترتيب وتُعاد لأسفل الرزمة. «بطاقة الأمان» تحميك من السجن تلقائياً، و«البنك يدفع عنك» تغطي أول دفعة إلزامية قادمة. عند العجز عن السداد يصفي البنك أصول اللاعب تلقائياً (75% للمباني ثم الرهن)، فإن عجز أُعلن إفلاسه."
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Gold,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("فهمت", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun RuleSection(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = title, color = BankColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Text(text = body, color = BankColors.TextPrimary, fontSize = 11.sp, lineHeight = 16.5.sp)
    }
}
