package com.hosungna.golfscorecard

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * Hole Entry: big thumb-friendly controls, auto-save on every change, front/back pager of hole
 * pills, net-score-vs-par primary stepper + 6 chips, putts, shots to green, fairway, GIR,
 * expandable Extra log, non-destructive Clear Hole with Undo, Finish Round confirmation, and
 * the full Front 9 / Back 9 scorecard table.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoleEntryScreen(
    round: Round,
    settings: AppSettings,
    onRound: (Round) -> Unit,
    onBack: () -> Unit,
    onSettings: (AppSettings) -> Unit,
    onFinished: () -> Unit
) {
    val pal = LocalPalette.current
    val holes = round.holes
    var holeIdx by rememberSaveable(round.id) { mutableStateOf(0) }
    var showExtra by rememberSaveable(round.id) { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val s = round.scores.getOrElse(holeIdx) { HoleScore(hole = holeIdx + 1) }
    val par = Core.parAt(round, holeIdx)
    val yd = Core.yardAt(round, holeIdx)
    val si = Core.siAt(round, holeIdx)
    val gross = Core.grossFor(s.net, par)
    val clearedMsg = str(R.string.hole_cleared)
    val undoLabel = str(R.string.undo)

    fun tap() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun update(ns: HoleScore) {
        onRound(Core.setScore(round, holeIdx, ns))
    }

    Box(Modifier.fillMaxSize().background(pal.bg)) {
        Column(Modifier.fillMaxSize()) {
            // ── Emerald summary bar ──────────────────────────────────────
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(pal.primary)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "←", color = pal.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
                BarStat(str(R.string.hole_word), str(R.string.hole_counter, holeIdx + 1, holes), Modifier.weight(1f))
                BarStat(str(R.string.net_total), Core.dispToPar(Core.netTotal(round)), Modifier.weight(1f))
                BarStat(str(R.string.gross_total), Core.grossTotal(round)?.toString() ?: "—", Modifier.weight(1f))
                BarStat(str(R.string.putts_total), Core.puttsTotal(round)?.toString() ?: "—", Modifier.weight(1f))
                Text(str(R.string.saved), color = pal.onPrimary.copy(alpha = 0.9f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                // Course meta line
                val metaBits = mutableListOf(round.courseName, round.dateIso)
                if (round.teeName.isNotEmpty()) metaBits.add(round.teeName)
                val parTotal = round.pars.filterNotNull().takeIf { it.isNotEmpty() }?.sum()
                if (parTotal != null) metaBits.add(str(R.string.par_word) + " " + parTotal)
                Text(
                    metaBits.joinToString(" · "),
                    color = pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp)
                )

                // ── Swipeable Front 9 / Back 9 hole pills ───────────────
                val pages = (holes + 8) / 9
                val pagerState = rememberPagerState(initialPage = holeIdx / 9) { pages }
                LaunchedEffect(holeIdx) {
                    val p = holeIdx / 9
                    if (pagerState.currentPage != p) pagerState.scrollToPage(p)
                }
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 10.dp,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { page ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (k in 0 until 9) {
                            val i = page * 9 + k
                            if (i < holes) {
                                val sc = round.scores.getOrElse(i) { HoleScore(hole = i + 1) }
                                val sel = i == holeIdx
                                val isLastNine = page == pages - 1
                                val perRow = if (isLastNine && holes - page * 9 < 9) 9 else 9
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (sel) pal.primary else pal.card)
                                        .border(1.dp, if (sel) pal.primary else pal.border, RoundedCornerShape(50))
                                        .clickable { holeIdx = i }
                                        .padding(vertical = 5.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "${i + 1}",
                                        color = if (sel) pal.onPrimary else pal.ink,
                                        fontSize = if (perRow >= 9) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    if (sc.entered) {
                                        Text(
                                            Core.dispToPar(sc.net),
                                            color = if (sel) pal.onPrimary.copy(alpha = 0.9f) else pal.muted,
                                            fontSize = 8.5.sp, fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // ── Hole card ────────────────────────────────────────────
                CardBox(Modifier.padding(top = 10.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(str(R.string.hole_n, holeIdx + 1), color = pal.ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
                            Spacer(Modifier.weight(1f))
                            Column(horizontalAlignment = Alignment.End) {
                                if (par != null) Text("${str(R.string.par_word)} $par", color = pal.ink, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                val bits = mutableListOf<String>()
                                if (yd != null) bits.add(str(R.string.yd_fmt, yd))
                                if (si != null) bits.add(str(R.string.si_fmt, si))
                                if (bits.isNotEmpty()) {
                                    Text(bits.joinToString(" · "), color = pal.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        // Net score (primary): − / + stepper + (Gross G) + 6 chips
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                str(R.string.net_score_vs_par), color = pal.ink, fontSize = 14.sp,
                                fontWeight = FontWeight.Black, modifier = Modifier.weight(1f)
                            )
                            StepButton("−", onClick = {
                                tap()
                                update(s.copy(net = if (s.net == null) -1 else Core.clampNet(s.net!! - 1)))
                            })
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 64.dp)) {
                                Text(Core.dispToPar(s.net), color = pal.ink, fontSize = 26.sp, fontWeight = FontWeight.Black)
                                if (gross != null) {
                                    Text(str(R.string.gross_readout, gross), color = pal.muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            StepButton("+", onClick = {
                                tap()
                                update(s.copy(net = if (s.net == null) 1 else Core.clampNet(s.net!! + 1)))
                            })
                        }
                        Spacer(Modifier.height(10.dp))
                        val netChips = listOf(
                            -2 to R.string.chip_eagle, -1 to R.string.chip_birdie, 0 to R.string.chip_par,
                            1 to R.string.chip_bogey, 2 to R.string.chip_double, 3 to R.string.chip_triple
                        )
                        ChipRow(
                            options = netChips,
                            columns = 3,
                            label = { (v, res) ->
                                val base = str(res)
                                if (par != null) str(R.string.chip_with_gross, base, par + v) else base
                            },
                            selected = { s.net == it.first },
                            onPick = { (v, _) ->
                                tap()
                                update(s.copy(net = v))
                                if (settings.autoAdvance && holeIdx < holes - 1) holeIdx += 1
                            }
                        )

                        // ── Putts ────────────────────────────────────────
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(str(R.string.putts_label), color = pal.ink, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                            StepButton("−", onClick = {
                                tap()
                                update(s.copy(putts = if (s.putts == null) 2 else Core.clampPutts(s.putts!! - 1)))
                            })
                            Text(
                                s.putts?.toString() ?: "—",
                                color = pal.ink, fontSize = 22.sp, fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 64.dp)
                            )
                            StepButton("+", onClick = {
                                tap()
                                update(s.copy(putts = if (s.putts == null) 2 else Core.clampPutts(s.putts!! + 1)))
                            })
                        }
                        Spacer(Modifier.height(8.dp))
                        ChipRow(
                            options = listOf(0, 1, 2, 3, 4),
                            columns = 5,
                            label = { it.toString() },
                            selected = { s.putts == it },
                            onPick = { v -> tap(); update(s.copy(putts = v)) }
                        )

                        // ── Shots to Green (optional) ────────────────────
                        Spacer(Modifier.height(14.dp))
                        Text(str(R.string.shots_to_green_label), color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        Text(str(R.string.shots_to_green_hint), color = pal.muted, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        ChipRow(
                            options = listOf(1, 2, 3, 4, 5, 6),
                            columns = 6,
                            label = { if (it == 6) str(R.string.shots_6plus) else it.toString() },
                            selected = { s.shotsToGreen == it },
                            onPick = { v ->
                                tap()
                                update(s.copy(shotsToGreen = if (s.shotsToGreen == v) null else v))
                            }
                        )

                        // ── Fairway ──────────────────────────────────────
                        Spacer(Modifier.height(14.dp))
                        Text(str(R.string.fairway_label), color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.height(6.dp))
                        val isPar3 = par == 3
                        ChipRow(
                            options = Fairway.values().toList(),
                            columns = 4,
                            label = { fw ->
                                when (fw) {
                                    Fairway.LEFT -> str(R.string.fw_left)
                                    Fairway.CENTER -> str(R.string.fw_center)
                                    Fairway.RIGHT -> str(R.string.fw_right)
                                    Fairway.NA -> str(R.string.fw_na)
                                }
                            },
                            selected = { fw -> if (isPar3) fw == Fairway.NA else s.fairway == fw },
                            onPick = { fw ->
                                if (!isPar3 || fw == Fairway.NA) {
                                    tap()
                                    update(s.copy(fairway = fw))
                                }
                            },
                            small = true
                        )

                        // ── GIR ──────────────────────────────────────────
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(str(R.string.gir_label), color = pal.ink, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                                if (s.gir == GirChoice.AUTO) {
                                    val resolved = Core.girResolved(s, par)
                                    val mark = when (resolved) {
                                        true -> "  → ✓"
                                        false -> "  → ✗"
                                        null -> ""
                                    }
                                    Text(str(R.string.extra_auto_gir_hint) + mark, color = pal.muted, fontSize = 10.5.sp)
                                }
                            }
                            SegGroup {
                                SegPill(str(R.string.gir_auto), s.gir == GirChoice.AUTO) { tap(); update(s.copy(gir = GirChoice.AUTO)) }
                                SegPill(str(R.string.gir_yes), s.gir == GirChoice.YES) { tap(); update(s.copy(gir = GirChoice.YES)) }
                                SegPill(str(R.string.gir_no), s.gir == GirChoice.NO) { tap(); update(s.copy(gir = GirChoice.NO)) }
                            }
                        }

                        // ── Expandable Extra log (separated from Clear Hole) ──
                        Spacer(Modifier.height(8.dp))
                        HairLine()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showExtra = !showExtra }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                (if (showExtra) "▾ " else "▸ ") + str(R.string.extra_toggle),
                                color = pal.primary, fontSize = 13.sp, fontWeight = FontWeight.Black
                            )
                        }
                        if (showExtra) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(str(R.string.penalties_label), color = pal.ink, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                                MiniStep("−", enabled = s.penalties > 0) { tap(); update(s.copy(penalties = Core.clampPenalties(s.penalties - 1))) }
                                Text(
                                    s.penalties.toString(), color = pal.ink, fontSize = 18.sp, fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 48.dp)
                                )
                                MiniStep("+", enabled = s.penalties < Core.MAX_PENALTIES) { tap(); update(s.copy(penalties = Core.clampPenalties(s.penalties + 1))) }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Chip(str(R.string.bunker_label), selected = s.bunker, onClick = { tap(); update(s.copy(bunker = !s.bunker)) }, modifier = Modifier.weight(1f), small = true)
                                Chip(
                                    str(R.string.updown_yes), selected = s.upAndDown == true,
                                    onClick = { tap(); update(s.copy(upAndDown = if (s.upAndDown == true) null else true)) },
                                    modifier = Modifier.weight(1f), small = true
                                )
                                Chip(
                                    str(R.string.updown_no), selected = s.upAndDown == false,
                                    onClick = { tap(); update(s.copy(upAndDown = if (s.upAndDown == false) null else false)) },
                                    modifier = Modifier.weight(1f), small = true
                                )
                            }
                        }

                        // ── Clear Hole: clearly separated, plain (no strikethrough) ──
                        Spacer(Modifier.height(16.dp))
                        BigButton(
                            text = str(R.string.clear_hole),
                            onClick = {
                                if (!s.isBlank) {
                                    val prev = s
                                    update(HoleScore(hole = holeIdx + 1))
                                    scope.launch {
                                        val result = snackbar.showSnackbar(
                                            message = clearedMsg,
                                            actionLabel = undoLabel,
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onRound(Core.setScore(round, holeIdx, prev))
                                        }
                                    }
                                }
                            },
                            outlined = true,
                            danger = true,
                            height = 42,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                // ── Auto-advance toggle ──────────────────────────────────
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        str(R.string.auto_advance), color = pal.muted, fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = settings.autoAdvance,
                        onCheckedChange = { onSettings(settings.copy(autoAdvance = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = pal.onPrimary, checkedTrackColor = pal.primary,
                            uncheckedThumbColor = pal.muted, uncheckedTrackColor = pal.cardDeep
                        )
                    )
                }

                // ── Prev / Next ──────────────────────────────────────────
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton(
                        text = str(R.string.prev_hole), onClick = { if (holeIdx > 0) holeIdx -= 1 },
                        outlined = true, enabled = holeIdx > 0, modifier = Modifier.weight(1f), height = 46
                    )
                    BigButton(
                        text = str(R.string.next_hole), onClick = { if (holeIdx < holes - 1) holeIdx += 1 },
                        enabled = holeIdx < holes - 1, modifier = Modifier.weight(1f), height = 46
                    )
                }

                // ── Finish Round: visually distinct, separated, confirms first ──
                Spacer(Modifier.height(14.dp))
                BigButton(
                    text = str(R.string.finish_round),
                    onClick = { confirmFinish = true },
                    outlined = true,
                    height = 50
                )

                // ── Full scorecard table ─────────────────────────────────
                SectionLabel(str(R.string.scorecard), Modifier.padding(top = 20.dp))
                NineTable(round, str(R.string.front_9) + " 9", 1, 9, holeIdx)
                if (holes > 9) {
                    Spacer(Modifier.height(10.dp))
                    NineTable(round, str(R.string.back_9) + " 9", 10, 18, holeIdx)
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
        )
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            containerColor = pal.card,
            titleContentColor = pal.ink,
            textContentColor = pal.ink,
            title = { Text(str(R.string.finish_confirm_title), fontWeight = FontWeight.Black) },
            text = {
                Text(
                    str(
                        R.string.finish_confirm_summary,
                        Core.holesEntered(round), round.holes,
                        Core.dispToPar(Core.netTotal(round)),
                        Core.grossTotal(round)?.toString() ?: "—"
                    ),
                    color = pal.ink, fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmFinish = false
                    onRound(round.copy(finished = true))
                    onFinished()
                }) { Text(str(R.string.finish_confirm_yes), color = pal.primary, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) { Text(str(R.string.finish_confirm_cancel), color = pal.muted) }
            }
        )
    }
}

@Composable
private fun BarStat(label: String, value: String, modifier: Modifier = Modifier) {
    val pal = LocalPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = pal.onPrimary.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, color = pal.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

@Composable
private fun MiniStep(sign: String, enabled: Boolean, onClick: () -> Unit) {
    val pal = LocalPalette.current
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (enabled) pal.primary else pal.cardDeep)
            .border(1.dp, if (enabled) pal.primary else pal.border, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) { Text(sign, color = if (enabled) pal.onPrimary else pal.muted, fontSize = 16.sp, fontWeight = FontWeight.Black) }
}

@Composable
fun NineTable(round: Round, title: String, from: Int, to: Int, selectedIdx: Int) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.card)
            .border(1.dp, pal.border, shape)
    ) {
        // Header row
        Row(
            Modifier
                .fillMaxWidth()
                .background(pal.primary)
                .padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = pal.onPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
            for (h in from..to) {
                Text("$h", color = pal.onPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        val pars = (from..to).map { i -> Core.parAt(round, i - 1) }
        val yds = (from..to).map { i -> Core.yardAt(round, i - 1) }
        val scores = (from..to).map { i -> round.scores.getOrNull(i - 1) }
        val grosses = (from..to).mapIndexed { k, _ -> Core.grossFor(scores[k]?.net, pars[k]) }

        if (pars.any { it != null }) {
            TableRow(str(R.string.row_par), pars.map { it?.toString() ?: "·" }, from, selectedIdx)
        }
        if (yds.any { it != null }) {
            TableRow(str(R.string.row_yd), yds.map { it?.toString() ?: "·" }, from, selectedIdx)
        }
        TableRow(
            str(R.string.row_net),
            scores.map { sc -> if (sc != null && sc.entered) Core.dispToPar(sc.net) else "·" },
            from, selectedIdx, bold = true, highlightNet = true
        )
        if (grosses.any { it != null }) {
            TableRow(str(R.string.row_gross), grosses.map { it?.toString() ?: "·" }, from, selectedIdx)
        }
        if (scores.any { it?.putts != null }) {
            TableRow(str(R.string.row_putts), scores.map { it?.putts?.toString() ?: "·" }, from, selectedIdx)
        }

        // Subtotal line
        val sub = Core.subtotal(round, from, to)
        val parts = mutableListOf<String>()
        sub.net?.let { parts.add(str(R.string.subtotal_net, Core.dispToPar(it))) }
        sub.gross?.let { parts.add(str(R.string.subtotal_gross, it.toString())) }
        if (sub.par != null) {
            parts.add(str(R.string.subtotal_par_yards, sub.par, sub.yards?.let { Core.fmtInt(it) } ?: "—"))
        }
        if (parts.isNotEmpty()) {
            Text(
                parts.joinToString(" · "),
                color = pal.ink, fontSize = 11.5.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun TableRow(label: String, cells: List<String>, from: Int, selectedIdx: Int, bold: Boolean = false, highlightNet: Boolean = false) {
    val pal = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = pal.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
        for ((k, cell) in cells.withIndex()) {
            val idx = from + k - 1
            val isSelected = idx == selectedIdx
            Box(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 1.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) pal.primarySoft else pal.card)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    cell,
                    color = if (cell == "·") pal.muted.copy(alpha = 0.6f) else if (highlightNet && isSelected) pal.primary else pal.ink,
                    fontSize = 11.5.sp,
                    fontWeight = if (bold || isSelected) FontWeight.Black else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
