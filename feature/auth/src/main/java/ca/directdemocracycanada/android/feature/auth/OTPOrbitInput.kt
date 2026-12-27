package ca.directdemocracycanada.android.feature.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.directdemocracycanada.android.core.designsystem.DDTheme

/**
 * 6-digit visual OTP input mirroring iOS OTPOrbitView.
 * Accepts numeric characters, highlights the active cell with brandPurple, and supports paste/autofill.
 */
@Composable
fun OTPOrbitInput(
    value: String,
    onValueChange: (String) -> Unit,
    length: Int = 6,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val cleanValue = value.filter { it.isDigit() }.take(length)

    BasicTextField(
        value = cleanValue,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() }.take(length))
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        singleLine = true,
        cursorBrush = SolidColor(colors.brandPurple),
        modifier = modifier.fillMaxWidth(),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (index in 0 until length) {
                    val char = cleanValue.getOrNull(index)?.toString() ?: ""
                    val isFocusedCell = index == cleanValue.length || (index == length - 1 && cleanValue.length == length)
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            isFocusedCell -> colors.brandPurple
                            char.isNotEmpty() -> colors.brandPurple.copy(alpha = 0.45f)
                            else -> colors.borderSubtle
                        },
                        label = "otpBorder$index",
                    )
                    val bgColor by animateColorAsState(
                        targetValue = if (isFocusedCell) {
                            colors.brandPurple.copy(alpha = 0.08f)
                        } else {
                            colors.secondaryBackground
                        },
                        label = "otpBg$index",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(bgColor)
                            .border(
                                width = if (isFocusedCell) 2.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(14.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = char,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        },
    )
}
