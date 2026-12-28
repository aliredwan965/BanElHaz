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
                text = "قوانين لعبة بنك الحظ",
                color = BankColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                RuleSection(
                    title = "1. الحركة والنرد",
                    body = "تتحرك القطع باتجاه عقارب الساعة انطلاقاً من خانة البداية صعوداً نحو القدس وغزة (+200 جنيه عند المرور أو التوقف). في وضع النردين يمنحك الدبل دوراً إضافياً، بينما 3 دبل متتالية ترسلك مباشرة إلى السجن."
                )
                RuleSection(
                    title = "2. شراء المدن والإيجار",
                    body = "عند النزول على مدينة أو مرفق غير مملوك يمكنك شراؤه بالجنيه أو تخطيه. الإيجار الأساسي يساوي 20% من سعر المدينة، ويرتفع عند امتلاك كامل المجموعة اللونية أو تشييد المباني."
                )
                RuleSection(
                    title = "3. نظام المباني (كراج / استراحة / سوق)",
                    body = "يمكنك البناء على أي مدينة بعد امتلاك جميع مدن مجموعتها اللونية (باستثناء الأقصر الذهبية التي تسمح بالبناء فور امتلاكها منفردة!).\n• كراج: التكلفة 50% من السعر — الإيجار ضعف الأساسي.\n• استراحة: التكلفة 75% — الإيجار 3 أضعاف.\n• سوق: التكلفة 100% — الإيجار 4.5 أضعاف."
                )
                RuleSection(
                    title = "4. المرافق والزوايا",
                    body = "• قطار الشرق السريع: تذكرة ثابتة 50 جنيه للمالك (أو 25 للبنك إذا لم يُشترَ).\n• محطة البنزين: رسوم تساوي مجموع النرد × 10 جنيه.\n• نادي الحظ: استراحة آمنة (تجمع غرامات البنك إذا كان الخيار مفعلاً)."
                )
                RuleSection(
                    title = "5. السجن والرهن والبطاقات",
                    body = "للخروج من السجن: ادفع كفالة 50 جنيه، أو استخدم بطاقة عفو، أو انتظر دورين (أو ارمِ دبل في وضع النردين). المسجون يستمر بتحصيل إيجاراته. يمكنك رهن أي ملكية غير مبنية مقابل 50% من سعرها وفك الرهن لاحقاً بزيادة 10%."
                )
                RuleSection(
                    title = "6. الفوز",
                    body = "يفوز أول لاعب يصل رصيده إلى المستهدف المحدد (2000 جنيه افتراضياً)، أو آخر لاعب غير مفلس في نمط الإفلاس الكلاسيكي."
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
        Text(
            text = title,
            color = BankColors.GoldLight,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp
        )
        Text(
            text = body,
            color = BankColors.TextPrimary,
            fontSize = 11.5.sp,
            lineHeight = 17.sp
        )
    }
}
