package com.hosungna.golfscorecard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Round selectable chip (emerald fill when selected, cream outline otherwise). */
@Composable
fun Chip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    enabled: Boolean = true
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    selected -> pal.primary
                    else -> pal.card
                }
            )
            .border(1.dp, if (selected) pal.primary else pal.border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (small) 9.dp else 10.dp, vertical = if (small) 5.dp else 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = when {
                selected -> pal.onPrimary
                !enabled -> pal.muted.copy(alpha = 0.6f)
                else -> pal.ink
            },
            fontSize = if (small) 12.sp else 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/** Equal-width chips in a row (count columns). */
@Composable
fun <T> ChipRow(
    options: List<T>,
    columns: Int,
    label: @Composable (T) -> String,
    selected: (T) -> Boolean,
    onPick: (T) -> Unit,
    small: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        var idx = 0
        while (idx < options.size) {
            val end = minOf(idx + columns, options.size)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (j in idx until end) {
                    val o = options[j]
                    Chip(
                        text = label(o),
                        selected = selected(o),
                        onClick = { onPick(o) },
                        small = small,
                        modifier = Modifier.weight(1f)
                    )
                }
                // keep the last row aligned to the same column widths
                for (j in end until idx + columns) {
                    Box(Modifier.weight(1f))
                }
            }
            idx = end
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Text(
        text = text,
        color = pal.muted,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
fun HairLine(modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Box(modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(pal.border.copy(alpha = 0.7f)))
}

@Composable
fun CardBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) { content() }
}

/** Small pill used in segmented toggles (EN|KO, Auto|Yes|No…). */
@Composable
fun SegPill(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) pal.primary else pal.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (active) pal.onPrimary else pal.ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun SegGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pal = LocalPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(pal.card)
            .border(BorderStroke(1.dp, pal.border), RoundedCornerShape(50))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

/** Full-width rounded action button: filled (emerald) or outlined (emerald border, clear background). */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    enabled: Boolean = true,
    danger: Boolean = false,
    height: Int = 50
) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    val accent = if (danger) pal.danger else pal.primary
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(shape)
            .background(
                when {
                    !enabled -> pal.cardDeep
                    outlined -> pal.card
                    else -> accent
                }
            )
            .border(1.5.dp, if (!enabled) pal.border else accent, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = when {
                !enabled -> pal.muted
                outlined -> accent
                else -> pal.onPrimary
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
    }
}

/** Small circular − / + stepper button. */
@Composable
fun StepButton(sign: String, onClick: () -> Unit, enabled: Boolean = true, filled: Boolean = true) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (filled) pal.primary else pal.card)
            .border(1.5.dp, if (enabled) pal.primary else pal.border, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            sign,
            color = if (filled) pal.onPrimary else if (enabled) pal.primary else pal.muted,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )
    }
}
