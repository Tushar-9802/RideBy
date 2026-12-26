package com.hnesslink.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hnesslink.R
import com.hnesslink.ui.theme.HnessColors

/** Flat row: a hairline below, or a solid accent fill out to the screen margin when selected. */
fun Modifier.flatRow(selected: Boolean): Modifier = drawBehind {
    if (selected) {
        val margin = 16.dp.toPx()
        drawRect(HnessColors.Action, Offset(-margin, 0f), Size(size.width + 2 * margin, size.height))
    } else {
        val line = 1.dp.toPx()
        drawRect(HnessColors.Outline, Offset(0f, size.height - line), Size(size.width, line))
    }
}

fun rowTextColor(selected: Boolean): Color = if (selected) HnessColors.OnAction else HnessColors.TextPrimary

fun rowDetailColor(selected: Boolean): Color =
    if (selected) HnessColors.OnAction.copy(alpha = 0.8f) else HnessColors.TextSecondary

fun rowWeight(selected: Boolean): FontWeight = if (selected) FontWeight.Bold else FontWeight.Medium

/** Back arrow in the top-left corner of every sub screen. */
@Composable
fun HnBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Int = 56,
) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = stringResource(R.string.common_back),
            tint = HnessColors.Accent,
            modifier = Modifier.size(28.dp),
        )
    }
}

/** One consistent title bar for every screen: back button, title and optional trailing control. */
@Composable
fun HnHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = 8.dp,
                end = 24.dp,
                top = if (compact) 4.dp else 12.dp,
                bottom = if (compact) 4.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HnBackButton(onClick = onBack, size = if (compact) 48 else 56)
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = if (compact) 22.sp else 26.sp,
                fontWeight = FontWeight.Normal,
                color = HnessColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = if (compact) 14.sp else 15.sp,
                    color = HnessColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/** Small heading above a group of rows. */
@Composable
fun HnSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = HnessColors.Accent,
        modifier = modifier.padding(top = 20.dp, bottom = 6.dp),
    )
}

/** Full-width list row with large text and optional icon. */
@Composable
fun HnListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: String? = null,
    selected: Boolean = false,
    destructive: Boolean = false,
    height: Int? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (height != null) Modifier.height(height.dp) else Modifier)
            .heightIn(min = 64.dp)
            .flatRow(selected)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = rowWeight(selected),
                color = when {
                    destructive && selected -> HnessColors.RedOnAction
                    destructive -> HnessColors.Red
                    else -> rowTextColor(selected)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    color = rowDetailColor(selected),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailing,
                fontSize = 15.sp,
                color = rowDetailColor(selected),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Settings row with a switch. The full row toggles, and the switch shows the real state. */
@Composable
fun HnToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .flatRow(selected)
            .clickable(onClick = onToggle)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = rowWeight(selected),
                color = rowTextColor(selected),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 15.sp,
                color = rowDetailColor(selected),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedTrackColor = if (selected) HnessColors.OnAction else HnessColors.Accent,
                checkedThumbColor = if (selected) HnessColors.Action else HnessColors.OnAccent,
                uncheckedThumbColor = rowDetailColor(selected),
                uncheckedBorderColor = rowDetailColor(selected),
                uncheckedTrackColor = Color.Transparent,
            ),
        )
    }
}

/** Home menu row: large name on the left, live detail on the right. */
@Composable
fun HnMenuRow(
    label: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .flatRow(selected)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 24.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = rowTextColor(selected),
            maxLines = 1,
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = detail.orEmpty(),
            fontSize = 14.sp,
            color = rowDetailColor(selected),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Big square action button (answer, decline, play, pause, next). */
@Composable
fun HnActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = HnessColors.SurfaceVariant,
    height: Int = 92,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .height(height.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Full-width text button with a large touch target. */
@Composable
fun HnButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = HnessColors.Action,
    contentColor: Color = HnessColors.OnAction,
    height: Int = 68,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            textAlign = TextAlign.Center,
        )
    }
}

/** Bottom back tile used on sub screens. */
@Composable
fun HnBackTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.common_back),
    height: Int = 64,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(HnessColors.Background.copy(alpha = 0.7f))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_back),
            contentDescription = null,
            tint = HnessColors.TextPrimary,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = HnessColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Small chip used for nearby searches on the Navigation screen. */
@Composable
fun HnChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) HnessColors.Action else Color.Transparent)
            .border(1.dp, if (selected) HnessColors.Accent else HnessColors.Outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = rowTextColor(selected),
        )
    }
}
