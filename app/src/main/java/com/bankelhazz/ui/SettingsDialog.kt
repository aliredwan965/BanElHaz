package com.bankelhazz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.bankelhazz.model.GameSettings
import com.bankelhazz.ui.theme.BankColors

@Composable
fun SettingsDialog(
    settings: GameSettings,
    inActiveGame: Boolean = false,
    onUpdateSettings: (GameSettings) -> Unit,
    onExitToMenu: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 340.dp, max = 460.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(BankColors.Surface)
                .border(1.2.dp, BankColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "الإعدادات",
                color = BankColors.Gold,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )

            SettingsToggleRow(
                title = "المؤثرات الصوتية",
                subtitle = "أصوات النرد، الخطوات، الشراء، والمباني",
                checked = settings.soundEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
            )

            SettingsToggleRow(
                title = "الاهتزاز اللمسي",
                subtitle = "اهتزاز خفيف عند رمي النرد والحركات المهمة",
                checked = settings.hapticsEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) }
            )

            SettingsToggleRow(
                title = "صندوق غرامات نادي الحظ",
                subtitle = "تجميع غرامات البنك ليحصل عليها الزائر لنادي الحظ",
                checked = settings.clubFinesPotEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(clubFinesPotEnabled = it)) }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (inActiveGame && onExitToMenu != null) {
                    OutlinedButton(
                        onClick = onExitToMenu,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BankColors.Danger),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BankColors.Danger)
                    ) {
                        Text("القائمة الرئيسية (حفظ)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankColors.Gold,
                        contentColor = BankColors.Background
                    )
                ) {
                    Text("إغلاق", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BankColors.SurfaceElevated)
            .border(1.dp, BankColors.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = BankColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = subtitle,
                color = BankColors.TextSecondary,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BankColors.Background,
                checkedTrackColor = BankColors.Gold
            )
        )
    }
}
