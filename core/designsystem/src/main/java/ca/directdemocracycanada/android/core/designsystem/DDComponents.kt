package ca.directdemocracycanada.android.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun DDPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonMinHeight),
        shape = RoundedCornerShape(spacing.buttonCorner),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.brandPurple,
            contentColor = colors.onInk,
            disabledContainerColor = colors.slate400,
            disabledContentColor = colors.onInk,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.onInk,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text = text, style = DDTheme.typography.buttonLabel)
        }
    }
}

@Composable
fun DDSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonMinHeight),
        shape = RoundedCornerShape(spacing.buttonCorner),
        border = BorderStroke(1.5.dp, colors.brandPurple.copy(alpha = 0.45f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.cardBackground,
            contentColor = colors.brandPurple,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(text = text, style = DDTheme.typography.buttonLabel)
    }
}

@Composable
fun DDDestructiveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DDTheme.colors
    val spacing = DDTheme.spacing
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = spacing.buttonMinHeight),
        shape = RoundedCornerShape(spacing.buttonCorner),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.red,
            contentColor = Color.White,
        ),
    ) {
        Text(text = text, style = DDTheme.typography.buttonLabel)
    }
}

/**
 * Elevated surface card matching iOS DesignSystemCard / DesignSystemElevatedSurface:
 * crisp hairline edge + soft elevation shadow in light mode so cards separate cleanly
 * from the monochrome watermark canvas.
 */
@Composable
fun DDCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = DDTheme.spacing.cardCorner,
    backgroundColor: Color = DDTheme.colors.cardBackground,
    borderColor: Color = DDTheme.colors.cardEdge,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    elevation: Dp = if (DDTheme.colors.isDark) 0.dp else 5.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DDTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val border = if (colors.isDark && borderColor == colors.cardEdge) {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.16f)),
            ),
        )
    } else {
        BorderStroke(1.dp, borderColor)
    }
    val shadowMod = if (elevation > 0.dp) {
        modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.14f),
        )
    } else {
        modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = shadowMod.fillMaxWidth(),
            shape = shape,
            color = backgroundColor,
            border = border,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = shadowMod.fillMaxWidth(),
            shape = shape,
            color = backgroundColor,
            border = border,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun DDPillBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor,
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            Text(
                text = text,
                style = DDTheme.typography.caption,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        }
    }
}

@Composable
fun DDVoteActionBar(
    selectedChoice: String?,
    isSubmitting: Boolean,
    onVote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    // Show the tapped choice (with a spinner) while it's sending, so a slow connection
    // doesn't look like a missed tap.
    var pending by remember { mutableStateOf<String?>(null) }
    val shown = if (isSubmitting) pending ?: selectedChoice else selectedChoice
    val pick: (String) -> Unit = { pending = it; onVote(it) }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VoteChoiceButton(
            label = "Yes",
            isSelected = shown.equals("YES", ignoreCase = true) || shown.equals("yea", ignoreCase = true),
            activeColor = colors.voteYes,
            busy = isSubmitting,
            onClick = { pick("YES") },
            modifier = Modifier.weight(1f),
        )
        VoteChoiceButton(
            label = "No",
            isSelected = shown.equals("NO", ignoreCase = true) || shown.equals("nay", ignoreCase = true),
            activeColor = colors.voteNo,
            busy = isSubmitting,
            onClick = { pick("NO") },
            modifier = Modifier.weight(1f),
        )
        VoteChoiceButton(
            label = "Abstain",
            isSelected = shown.equals("ABSTAIN", ignoreCase = true),
            activeColor = colors.voteAbstain,
            busy = isSubmitting,
            onClick = { pick("ABSTAIN") },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun VoteChoiceButton(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DDTheme.colors
    val haptics = LocalHapticFeedback.current
    val container = if (isSelected) activeColor else colors.secondaryBackground
    val content = if (isSelected) Color.White else colors.textPrimary
    val border = if (isSelected) BorderStroke(1.5.dp, activeColor) else BorderStroke(1.dp, colors.cardEdge)

    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = !busy,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(14.dp),
        color = container,
        border = border,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            if (busy && isSelected) {
                CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
            }
            DDMaxFontScale {
                Text(
                    text = label,
                    style = DDTheme.typography.buttonLabel,
                    color = content,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Short fixed labels (tab bar, vote buttons) stop growing past [max]× so the largest system font doesn't break them. */
@Composable
fun DDMaxFontScale(max: Float = 1.3f, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(max)), content = content)
}
