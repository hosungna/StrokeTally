package com.hosungna.golfscorecard

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HistoryScreen(
    rounds: List<Round>,
    lang: Lang,
    onResume: (Round) -> Unit,
    onDelete: (id: String) -> Unit
) {
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val chooserText = str(R.string.share_chooser_title)
    val chooserImage = str(R.string.share_image_chooser_title)
    val failedMsg = str(R.string.image_share_failed)
    var detailId by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<Round?>(null) }
    val detail = rounds.firstOrNull { it.id == detailId }

    if (detail != null) {
        RoundDetail(
            r = detail,
            onBack = { detailId = null },
            onResume = { onResume(detail) },
            onShareText = { shareTextClick(ctx, detail, lang, chooserText) },
            onShareImage = { shareImageClick(ctx, detail, lang, chooserImage, failedMsg) },
            onDelete = { deleting = detail }
        )
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 28.dp)
        ) {
            Text(str(R.string.history_title), color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
            if (rounds.isEmpty()) {
                Text(str(R.string.history_empty), color = pal.muted, fontSize = 13.5.sp)
            }
            for (r in rounds) {
                HistoryCard(
                    r = r,
                    onOpen = { detailId = r.id },
                    onShareText = { shareTextClick(ctx, r, lang, chooserText) },
                    onShareImage = { shareImageClick(ctx, r, lang, chooserImage, failedMsg) },
                    onDelete = { deleting = r }
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    val del = deleting
    if (del != null) {
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = pal.card,
            titleContentColor = pal.ink,
            textContentColor = pal.ink,
            title = { Text(str(R.string.delete_round), fontWeight = FontWeight.Black) },
            text = { Text(str(R.string.delete_round_confirm), color = pal.ink, fontSize = 13.5.sp) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(del.id)
                    if (detailId == del.id) detailId = null
                    deleting = null
                }) { Text(str(R.string.delete), color = pal.danger, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(str(R.string.cancel), color = pal.muted) }
            }
        )
    }
}

private fun shareTextClick(ctx: android.content.Context, r: Round, lang: Lang, chooser: String) {
    Sharing.shareText(ctx, chooser, r.courseName + " · " + r.dateIso, Core.shareText(r, lang))
}

private fun shareImageClick(ctx: android.content.Context, r: Round, lang: Lang, chooser: String, failed: String) {
    if (!Sharing.shareScorecardImage(ctx, r, chooser, lang)) {
        Toast.makeText(ctx, failed, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun HistoryCard(
    r: Round,
    onOpen: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit,
    onDelete: () -> Unit
) {
    val pal = LocalPalette.current
    val net = Core.netTotal(r)
    val putts = Core.puttsTotal(r)
    val gir = Core.girStats(r).pct
    val meta = if (r.teeName.isNotEmpty()) {
        str(R.string.meta_course_line, r.dateIso, r.teeName, r.holes)
    } else {
        str(R.string.meta_course_no_tee, r.dateIso, r.holes)
    }
    CardBox {
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(r.courseName, color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        meta + " · " + str(if (r.finished) R.string.status_completed else R.string.status_in_progress),
                        color = if (r.finished) pal.muted else pal.gold,
                        fontSize = 11.5.sp,
                        fontWeight = if (r.finished) FontWeight.Normal else FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        str(R.string.putts_short, putts?.toString() ?: "—") + " · " + str(R.string.gir_short, gir?.let { "$it%" } ?: "—"),
                        color = pal.muted, fontSize = 11.5.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    val shape = RoundedCornerShape(50)
                    Box(
                        Modifier
                            .clip(shape)
                            .background(pal.primarySoft)
                            .border(1.dp, pal.primary, shape)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(Core.dispToPar(net), color = pal.primary, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        Core.grossTotal(r)?.let { str(R.string.gross_total) + " " + it } ?: "",
                        color = pal.muted, fontSize = 10.5.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallAction(str(R.string.share_summary), pal.primary, Modifier.weight(1f), onShareText)
                SmallAction(str(R.string.share_image), pal.primary, Modifier.weight(1f), onShareImage)
                SmallAction(str(R.string.delete), pal.danger, Modifier.weight(0.6f), onDelete)
            }
        }
    }
}

@Composable
private fun SmallAction(text: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .border(1.2.dp, color, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (color == pal.primary) pal.ink else color,
            fontSize = 11.5.sp, fontWeight = FontWeight.Black, maxLines = 1
        )
    }
}

@Composable
private fun RoundDetail(
    r: Round,
    onBack: () -> Unit,
    onResume: () -> Unit,
    onShareText: () -> Unit,
    onShareImage: () -> Unit,
    onDelete: () -> Unit
) {
    val pal = LocalPalette.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "←", color = pal.ink, fontSize = 20.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onBack).padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(str(R.string.round_detail), color = pal.ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(16.dp)) {
                Text(r.courseName, color = pal.ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                val meta = if (r.teeName.isNotEmpty()) {
                    str(R.string.meta_course_line, r.dateIso, r.teeName, r.holes)
                } else {
                    str(R.string.meta_course_no_tee, r.dateIso, r.holes)
                }
                Text(meta + " · " + str(if (r.finished) R.string.status_completed else R.string.status_in_progress), color = if (r.finished) pal.muted else pal.gold, fontSize = 12.sp, fontWeight = if (r.finished) FontWeight.Normal else FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(str(R.string.net_total), Core.dispToPar(Core.netTotal(r)), Modifier.weight(1f))
                    StatTile(str(R.string.gross_total), Core.grossTotal(r)?.toString() ?: "—", Modifier.weight(1f))
                    StatTile(str(R.string.putts_total), Core.puttsTotal(r)?.toString() ?: "—", Modifier.weight(1f))
                    StatTile("GIR", Core.girStats(r).pct?.let { "$it%" } ?: "—", Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                val ud = Core.upDownStats(r)
                val fw = Core.fairwayStats(r)
                Text(
                    "GIR " + (Core.girStats(r).pct?.let { "$it%" } ?: "—") +
                        " · " + str(R.string.stat_fairway) + " " + (fw.pct?.let { "$it%" } ?: "—") +
                        " · " + str(R.string.stat_updown) + " " + (ud.pct?.let { "$it%" } ?: "—") +
                        " · " + str(R.string.stat_three_putts) + " " + Core.threePuttCount(r),
                    color = pal.muted, fontSize = 12.sp
                )
            }
        }
        if (!r.finished) {
            Spacer(Modifier.height(12.dp))
            BigButton(str(R.string.resume_round), onClick = onResume)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton(str(R.string.share_summary), onClick = onShareText, modifier = Modifier.weight(1f), height = 44)
            BigButton(str(R.string.share_image), onClick = onShareImage, modifier = Modifier.weight(1f), height = 44)
        }
        Spacer(Modifier.height(8.dp))
        BigButton(str(R.string.delete_round), onClick = onDelete, outlined = true, danger = true, height = 42)

        Spacer(Modifier.height(18.dp))
        SectionLabel(str(R.string.scorecard))
        NineTable(r, str(R.string.front_9) + " 9", 1, 9, -1)
        if (r.holes > 9) {
            Spacer(Modifier.height(10.dp))
            NineTable(r, str(R.string.back_9) + " 9", 10, 18, -1)
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pal.bg)
            .border(1.dp, pal.border, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = pal.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(value, color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}
