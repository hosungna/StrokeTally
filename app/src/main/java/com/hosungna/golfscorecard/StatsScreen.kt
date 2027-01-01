package com.hosungna.golfscorecard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max

@Composable
fun StatsScreen(rounds: List<Round>, lang: Lang) {
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    val st = remember(rounds) { Core.overallStats(rounds) }
    val trend = remember(rounds) { Core.trendPoints(rounds, 10) }
    val shareChooser = str(R.string.share_chooser_title)
    val shareSubject = str(R.string.app_name) + " — " + str(R.string.stats_title)
    val shareBody = remember(rounds, lang) { Core.statsShareText(rounds, lang) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp, bottom = 28.dp)
    ) {
        Text(str(R.string.stats_title), color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(4.dp))
        if (st.rounds == 0) {
            Text(str(R.string.stats_empty), color = pal.muted, fontSize = 13.5.sp)
            return@Column
        }
        Text(str(R.string.stats_rounds_note, st.rounds), color = pal.muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))

        // ── Overall averages ────────────────────────────────────────────
        val cells = listOf(
            str(R.string.stat_avg_net) to Core.dispSigned1(st.avgNet),
            str(R.string.stat_avg_gross) to Core.disp1(st.avgGross),
            str(R.string.stat_best) to Core.dispToPar(st.bestNet),
            str(R.string.stat_avg_putts) to Core.disp1(st.avgPutts),
            str(R.string.stat_three_putts) to Core.disp1(st.threePuttsPerRound),
            str(R.string.stat_three_putt_rate) to (st.threePuttPct?.let { "$it%" } ?: "—"),
            str(R.string.stat_gir) to (st.gir.pct?.let { "$it%" } ?: "—"),
            str(R.string.stat_fairway) to (st.fairway.pct?.let { "$it%" } ?: "—"),
            str(R.string.stat_updown) to (st.upDown.pct?.let { "$it%" } ?: "—")
        )
        var i = 0
        while (i < cells.size) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCardBig(cells[i].first, cells[i].second, Modifier.weight(1f))
                if (i + 1 < cells.size) {
                    StatCardBig(cells[i + 1].first, cells[i + 1].second, Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
            i += 2
        }

        // ── Shots to Green dashboard ────────────────────────────────────
        Spacer(Modifier.height(8.dp))
        CardBox {
            Column(Modifier.padding(16.dp)) {
                Text(str(R.string.stg_title), color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Core.disp1(st.stg.avg), color = pal.primary, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text(str(R.string.stg_avg), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
                }
                Spacer(Modifier.height(10.dp))
                DistBar(str(R.string.stg_bucket_1), st.stg.p1)
                DistBar(str(R.string.stg_bucket_2), st.stg.p2)
                DistBar(str(R.string.stg_bucket_3), st.stg.p3)
                DistBar(str(R.string.stg_bucket_4), st.stg.p4plus)

                Spacer(Modifier.height(12.dp))
                HairLine()
                Text(str(R.string.stg_by_par), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (p in st.parStats) {
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(pal.bg)
                                .border(1.dp, pal.border, RoundedCornerShape(12.dp))
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("${str(R.string.par_word)} ${p.par}", color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(Core.dispSigned1(p.avgNet), color = pal.ink, fontSize = 17.sp, fontWeight = FontWeight.Black)
                            Text(str(R.string.par_avg_fmt, Core.dispSigned1(p.avgNet)), color = pal.muted, fontSize = 9.5.sp, maxLines = 1)
                            if (p.girPct != null) {
                                Text("GIR $p.girPct%", color = pal.gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HairLine()
                Text(str(R.string.stg_late_title), color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                if (st.late.count > 0 && st.late.avgStrokesLost != null) {
                    Text(
                        str(R.string.stg_late_value, Core.disp1(st.late.avgStrokesLost), st.late.count),
                        color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(str(R.string.stg_late_none), color = pal.muted, fontSize = 12.5.sp)
                }
            }
        }

        // ── Estimated Round Differential ────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(str(R.string.diff_title), color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pal.primarySoft)
                            .border(1.dp, pal.gold, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) { Text(str(R.string.diff_unofficial), color = pal.gold, fontSize = 10.sp, fontWeight = FontWeight.Black) }
                }
                Spacer(Modifier.height(8.dp))
                if (st.latestDiff != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DiffTile(str(R.string.diff_latest), Core.fmt1(st.latestDiff), Modifier.weight(1f))
                        DiffTile(str(R.string.diff_best), if (st.bestDiff != null) Core.fmt1(st.bestDiff) else "—", Modifier.weight(1f))
                    }
                } else {
                    Text(str(R.string.diff_none), color = pal.muted, fontSize = 12.5.sp, lineHeight = 17.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(str(R.string.diff_explainer), color = pal.muted, fontSize = 11.5.sp)
            }
        }

        // ── Round-by-round trend ────────────────────────────────────────
        Spacer(Modifier.height(10.dp))
        CardBox {
            Column(Modifier.padding(16.dp)) {
                Text(str(R.string.trend_title), color = pal.ink, fontSize = 16.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(10.dp))
                if (trend.isEmpty()) {
                    Text(str(R.string.trend_empty), color = pal.muted, fontSize = 12.5.sp)
                } else {
                    val maxAbs = max(1, trend.mapNotNull { it.net }.maxOfOrNull { abs(it) } ?: 1)
                    Row(
                        Modifier.fillMaxWidth().height(170.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        for (p in trend) {
                            val v = p.net ?: 0
                            val barH = (22f + 88f * abs(v) / maxAbs).dp
                            Column(
                                Modifier.weight(1f).fillMaxHeight(),
                                verticalArrangement = Arrangement.Bottom,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(Core.dispToPar(v), color = pal.ink, fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    Modifier
                                        .width(18.dp)
                                        .height(barH)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (v <= 0) pal.gold else pal.primary)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(p.dateIso.takeLast(5), color = pal.muted, fontSize = 9.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // ── Share stats summary ─────────────────────────────────────────
        Spacer(Modifier.height(16.dp))
        BigButton(
            text = str(R.string.share_stats),
            onClick = {
                Sharing.shareText(ctx, shareChooser, shareSubject, shareBody)
            }
        )
    }
}

@Composable
private fun StatCardBig(label: String, value: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    CardBox(modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(value, color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}

@Composable
private fun DiffTile(label: String, value: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(pal.bg)
            .border(1.dp, pal.border, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(value, color = pal.primary, fontSize = 26.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun DistBar(label: String, pct: Int?) {
    val pal = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = pal.ink, fontSize = 12.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(40.dp))
        Box(
            Modifier
                .weight(1f)
                .height(12.dp)
                .clip(RoundedCornerShape(50))
                .background(pal.cardDeep)
        ) {
            if (pct != null && pct > 0) {
                Box(
                    Modifier
                        .fillMaxWidth(pct / 100f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(pal.primary)
                )
            }
        }
        Text(pct?.let { "$it%" } ?: "—", color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
    }
}
