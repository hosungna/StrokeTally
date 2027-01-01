package com.hosungna.golfscorecard

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/**
 * Pure golf logic for StrokeTally. Mirrored 1:1 in:
 *   - golfscorecard-ios-repo/GolfScorecard/Core.swift
 *   - golfscorecard-repo/tools/logic_test.py (Python reference)
 *   - golfscorecard-repo/tools/Harness.kt (compiled Kotlin JVM tests)
 * No Android imports: compiles on plain JVM for the test harness.
 */
object Core {
    const val MIN_NET = -3
    const val MAX_NET = 10
    const val MAX_PUTTS = 10
    const val MAX_PENALTIES = 10
    const val DEFAULT_ROUND_NAME = "Golf Round"
    const val REGION_ALL = "All"
    const val LATE_GREEN_SHOTS = 3

    // ── Formatting ──────────────────────────────────────────────────────────
    /** Net score vs par: "E", "+3", "-1", or "—" when not entered. */
    fun dispToPar(v: Int?): String = when {
        v == null -> "—"
        v == 0 -> "E"
        v > 0 -> "+$v"
        else -> "$v"
    }

    /** One-decimal number, US format: 77.1, 0.0. */
    fun fmt1(v: Double): String {
        val clean = if (abs(v) < 0.05) 0.0 else v
        return String.format(Locale.US, "%.1f", clean)
    }

    fun disp1(v: Double?): String = if (v == null) "—" else fmt1(v)

    /** Signed one-decimal vs par: "E", "+5.2", "-1.3". */
    fun dispSigned1(v: Double?): String {
        if (v == null) return "—"
        val r = round1(v)
        return when {
            r == 0.0 -> "E"
            r > 0 -> "+" + fmt1(r)
            else -> fmt1(r)
        }
    }

    fun fmtInt(v: Int): String = String.format(Locale.US, "%,d", v)

    fun round1(v: Double): Double {
        val a = floor(abs(v) * 10.0 + 0.5) / 10.0
        return if (v < 0) -a else a
    }

    fun pct(n: Int, d: Int): Int? = if (d <= 0) null else Math.round(n * 100.0 / d).toInt()

    fun isoDate(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    // ── Score editing helpers ───────────────────────────────────────────────
    fun grossFor(net: Int?, par: Int?): Int? = if (net == null || par == null) null else par + net

    fun clampNet(n: Int): Int = n.coerceIn(MIN_NET, MAX_NET)

    fun clampPutts(n: Int): Int = n.coerceIn(0, MAX_PUTTS)

    fun clampPenalties(n: Int): Int = n.coerceIn(0, MAX_PENALTIES)

    fun clampShots(n: Int): Int = n.coerceIn(1, 6)

    fun parAt(r: Round, idx: Int): Int? = r.pars.getOrNull(idx)

    fun yardAt(r: Round, idx: Int): Int? = r.yards.getOrNull(idx)

    fun siAt(r: Round, idx: Int): Int? = r.sis.getOrNull(idx)

    fun normalizeRound(r: Round): Round {
        val n = if (r.holes == 9) 9 else 18
        val scores = List(n) { i -> r.scores.getOrNull(i)?.copy(hole = i + 1) ?: HoleScore(hole = i + 1) }
        val pars = List(n) { i -> r.pars.getOrNull(i) }
        val yards = List(n) { i -> r.yards.getOrNull(i) }
        val sis = List(n) { i -> r.sis.getOrNull(i) }
        return r.copy(holes = n, scores = scores, pars = pars, yards = yards, sis = sis)
    }

    fun setScore(r: Round, idx: Int, s: HoleScore): Round {
        val list = r.scores.toMutableList()
        while (list.size <= idx) list.add(HoleScore(hole = list.size + 1))
        list[idx] = s.copy(hole = idx + 1)
        return r.copy(scores = list)
    }

    fun parsFor(course: Course?, holes: Int): List<Int?> {
        if (course == null) return List(holes) { null }
        return List(holes) { i -> course.holeInfo.getOrNull(i)?.par }
    }

    fun yardsFor(course: Course?, holes: Int): List<Int?> {
        if (course == null) return List(holes) { null }
        return List(holes) { i -> course.holeInfo.getOrNull(i)?.yards }
    }

    fun sisFor(course: Course?, holes: Int): List<Int?> {
        if (course == null) return List(holes) { null }
        return List(holes) { i -> course.holeInfo.getOrNull(i)?.si }
    }

    /** Holes actually played for a template: 9-hole templates are always 9. */
    fun holeCount(course: Course?, wanted: Int): Int =
        if (course != null && course.holes == 9) 9 else if (wanted == 9) 9 else 18

    fun newRound(
        id: String,
        course: Course?,
        courseName: String,
        dateIso: String,
        tee: Tee?,
        holes: Int
    ): Round {
        val n = holeCount(course, holes)
        val typed = courseName.trim()
        val name = when {
            course != null -> course.name
            typed.isNotEmpty() -> typed
            else -> DEFAULT_ROUND_NAME
        }
        return Round(
            id = id,
            courseId = course?.id,
            courseName = name,
            dateIso = dateIso,
            teeName = tee?.name ?: "",
            holes = n,
            pars = parsFor(course, n),
            yards = yardsFor(course, n),
            sis = sisFor(course, n),
            rating = tee?.rating,
            slope = tee?.slope,
            scores = List(n) { HoleScore(hole = it + 1) },
            finished = false
        )
    }

    // ── Totals ──────────────────────────────────────────────────────────────
    fun holesEntered(r: Round): Int = r.scores.count { it.entered }

    fun netTotal(r: Round): Int? {
        val v = r.scores.filter { it.entered }.mapNotNull { it.net }
        return if (v.isEmpty()) null else v.sum()
    }

    fun grossTotal(r: Round): Int? {
        var sum = 0
        var any = false
        r.scores.forEachIndexed { i, s ->
            val g = grossFor(s.net, parAt(r, i))
            if (g != null) {
                sum += g
                any = true
            }
        }
        return if (any) sum else null
    }

    fun puttsTotal(r: Round): Int? {
        val v = r.scores.filter { it.entered }.mapNotNull { it.putts }
        return if (v.isEmpty()) null else v.sum()
    }

    fun threePuttCount(r: Round): Int = r.scores.count { it.entered && it.putts != null && it.putts >= 3 }

    fun puttsHoles(r: Round): Int = r.scores.count { it.entered && it.putts != null }

    fun threePuttRate(r: Round): Double? = pct(threePuttCount(r), puttsHoles(r))?.toDouble()

    // ── GIR ─────────────────────────────────────────────────────────────────
    /** Auto GIR: (gross - putts) <= (par - 2) when strokes & putts exist. */
    fun girAuto(gross: Int?, putts: Int?, par: Int?): Boolean? {
        if (gross == null || putts == null || par == null) return null
        return (gross - putts) <= (par - 2)
    }

    fun girResolved(s: HoleScore, par: Int?): Boolean? = when (s.gir) {
        GirChoice.YES -> true
        GirChoice.NO -> false
        GirChoice.AUTO -> girAuto(grossFor(s.net, par), s.putts, par)
    }

    fun girStats(r: Round): GirStats {
        var att = 0
        var made = 0
        r.scores.forEachIndexed { i, s ->
            if (s.entered) {
                val g = girResolved(s, parAt(r, i))
                if (g != null) {
                    att++
                    if (g) made++
                }
            }
        }
        return GirStats(att, made, pct(made, att))
    }

    // ── Fairways / Up & Down ────────────────────────────────────────────────
    fun fairwayStats(r: Round): FairwayStats {
        var att = 0
        var hits = 0
        r.scores.forEachIndexed { i, s ->
            if (s.entered && parAt(r, i) != 3 && s.fairway != Fairway.NA) {
                att++
                if (s.fairway == Fairway.CENTER) hits++
            }
        }
        return FairwayStats(att, hits, pct(hits, att))
    }

    fun upDownStats(r: Round): UpDownStats {
        var att = 0
        var made = 0
        r.scores.forEach { s ->
            if (s.entered) {
                val u = s.upAndDown
                if (u != null) {
                    att++
                    if (u) made++
                }
            }
        }
        return UpDownStats(att, made, pct(made, att))
    }

    // ── Shots to Green ──────────────────────────────────────────────────────
    fun shotsToGreenList(r: Round): List<Int> =
        r.scores.filter { it.entered && it.shotsToGreen != null }.map { it.shotsToGreen!! }

    fun shotsToGreenStats(r: Round): ShotsToGreenStats {
        val list = shotsToGreenList(r)
        val n = list.size
        if (n == 0) return ShotsToGreenStats(0, null, null, null, null, null)
        val avg = list.sum().toDouble() / n
        val c1 = list.count { it <= 1 }
        val c2 = list.count { it == 2 }
        val c3 = list.count { it == 3 }
        val c4 = list.count { it >= 4 }
        return ShotsToGreenStats(n, avg, pct(c1, n), pct(c2, n), pct(c3, n), pct(c4, n))
    }

    // ── Par 3/4/5 breakdown ─────────────────────────────────────────────────
    fun parBreakdown(r: Round): List<ParStat> = listOf(3, 4, 5).map { p ->
        var count = 0
        var netSum = 0
        var girAtt = 0
        var girMade = 0
        r.scores.forEachIndexed { i, s ->
            if (s.entered && parAt(r, i) == p) {
                count++
                netSum += (s.net ?: 0)
                val g = girResolved(s, p)
                if (g != null) {
                    girAtt++
                    if (g) girMade++
                }
            }
        }
        ParStat(p, count, if (count == 0) null else netSum.toDouble() / count, pct(girMade, girAtt))
    }

    /** Average strokes lost (net vs par) on holes where the green was reached in 3+ shots. */
    fun lateGreenStats(r: Round): LateGreenStats {
        var count = 0
        var lost = 0
        r.scores.forEach { s ->
            if (s.entered && s.shotsToGreen != null && s.shotsToGreen >= LATE_GREEN_SHOTS) {
                count++
                lost += (s.net ?: 0)
            }
        }
        return LateGreenStats(count, if (count == 0) null else lost.toDouble() / count)
    }

    // ── Estimated differential (WHS-style, unofficial) ──────────────────────
    fun estimatedDifferential(gross: Int?, rating: Double?, slope: Int?): Double? {
        if (gross == null || rating == null || slope == null || slope <= 0) return null
        return round1((gross - rating) * 113.0 / slope)
    }

    /** Only a fully entered 18-hole round produces an estimated differential. */
    fun roundDifferential(r: Round): Double? {
        if (r.holes != 18 || holesEntered(r) != 18) return null
        return estimatedDifferential(grossTotal(r), r.rating, r.slope)
    }

    // ── Subtotals (Front 9 / Back 9 scorecard rows) ─────────────────────────
    fun subtotal(r: Round, from: Int, to: Int): Subtotal {
        var parSum = 0
        var parAny = false
        var ydSum = 0
        var ydAny = false
        var netSum = 0
        var netAny = false
        var grossSum = 0
        var grossAny = false
        var puttsSum = 0
        var puttsAny = false
        for (h in from..to) {
            val idx = h - 1
            if (idx < 0 || idx >= r.holes) continue
            val p = parAt(r, idx)
            if (p != null) {
                parSum += p
                parAny = true
            }
            val y = r.yards.getOrNull(idx)
            if (y != null) {
                ydSum += y
                ydAny = true
            }
            val s = r.scores.getOrNull(idx) ?: continue
            if (s.entered) {
                netSum += s.net!!
                netAny = true
                val g = grossFor(s.net, p)
                if (g != null) {
                    grossSum += g
                    grossAny = true
                }
                if (s.putts != null) {
                    puttsSum += s.putts
                    puttsAny = true
                }
            }
        }
        return Subtotal(
            par = if (parAny) parSum else null,
            yards = if (ydAny) ydSum else null,
            net = if (netAny) netSum else null,
            gross = if (grossAny) grossSum else null,
            putts = if (puttsAny) puttsSum else null
        )
    }

    // ── Rounds list helpers ─────────────────────────────────────────────────
    /** Rounds that count for stats: at least one entered hole. */
    fun statsRounds(rounds: List<Round>): List<Round> = rounds.filter { holesEntered(it) > 0 }

    fun activeRound(rounds: List<Round>): Round? = rounds.firstOrNull { !it.finished }

    /** Replace a round in place, or prepend a new one (list is newest-first). */
    fun upsertRound(rounds: List<Round>, r: Round): List<Round> {
        val idx = rounds.indexOfFirst { it.id == r.id }
        if (idx >= 0) {
            val out = rounds.toMutableList()
            out[idx] = r
            return out
        }
        return listOf(r) + rounds
    }

    fun deleteRound(rounds: List<Round>, id: String): List<Round> = rounds.filter { it.id != id }

    fun normalizedNet(r: Round): Double? {
        val n = netTotal(r) ?: return null
        val e = holesEntered(r)
        if (e <= 0) return null
        return n * 18.0 / e
    }

    fun bestRound(rounds: List<Round>): Round? =
        statsRounds(rounds).filter { netTotal(it) != null }.minByOrNull { normalizedNet(it) ?: Double.MAX_VALUE }

    fun avgNet(rounds: List<Round>): Double? {
        val v = statsRounds(rounds).mapNotNull { netTotal(it) }
        return if (v.isEmpty()) null else v.sum().toDouble() / v.size
    }

    fun avgGross(rounds: List<Round>): Double? {
        val v = statsRounds(rounds).mapNotNull { grossTotal(it) }
        return if (v.isEmpty()) null else v.sum().toDouble() / v.size
    }

    fun avgPuttsPerRound(rounds: List<Round>): Double? {
        val v = statsRounds(rounds).mapNotNull { puttsTotal(it) }
        return if (v.isEmpty()) null else v.sum().toDouble() / v.size
    }

    fun avgThreePuttsPerRound(rounds: List<Round>): Double? {
        val sr = statsRounds(rounds)
        if (sr.isEmpty()) return null
        return sr.sumOf { threePuttCount(it) }.toDouble() / sr.size
    }

    fun latestDifferential(rounds: List<Round>): Double? =
        statsRounds(rounds).firstNotNullOfOrNull { roundDifferential(it) }

    fun bestDifferential(rounds: List<Round>): Double? =
        statsRounds(rounds).mapNotNull { roundDifferential(it) }.minOrNull()

    /** Flattens every entered-or-blank hole of the counted rounds into one synthetic Round. */
    fun combinedRound(rounds: List<Round>): Round {
        val pars = mutableListOf<Int?>()
        val scores = mutableListOf<HoleScore>()
        for (r in statsRounds(rounds)) {
            for (i in 0 until r.holes) {
                pars.add(parAt(r, i))
                val s = r.scores.getOrNull(i) ?: HoleScore(hole = i + 1)
                scores.add(s.copy(hole = scores.size + 1))
            }
        }
        return Round(
            id = "combined", courseName = "", dateIso = "", holes = scores.size,
            pars = pars, scores = scores
        )
    }

    fun overallStats(rounds: List<Round>): OverallStats {
        val sr = statsRounds(rounds)
        val c = combinedRound(rounds)
        val best = bestRound(rounds)
        return OverallStats(
            rounds = sr.size,
            avgNet = avgNet(rounds),
            avgGross = avgGross(rounds),
            avgPutts = avgPuttsPerRound(rounds),
            threePuttsPerRound = avgThreePuttsPerRound(rounds),
            threePuttPct = pct(threePuttCount(c), puttsHoles(c)),
            gir = girStats(c),
            fairway = fairwayStats(c),
            upDown = upDownStats(c),
            stg = shotsToGreenStats(c),
            parStats = parBreakdown(c),
            late = lateGreenStats(c),
            bestNet = best?.let { netTotal(it) },
            latestDiff = latestDifferential(rounds),
            bestDiff = bestDifferential(rounds)
        )
    }

    /** Round-by-round net-to-par trend, oldest → newest, last [limit] rounds. */
    fun trendPoints(rounds: List<Round>, limit: Int = 10): List<TrendPoint> {
        val pts = rounds.reversed().mapNotNull { r ->
            val n = netTotal(r)
            if (n == null) null else TrendPoint(r.id, r.dateIso, n)
        }
        return if (pts.size <= limit) pts else pts.subList(pts.size - limit, pts.size)
    }

    // ── Course DB helpers ───────────────────────────────────────────────────
    fun searchCourses(courses: List<Course>, query: String, region: String): List<Course> {
        val q = query.trim().lowercase(Locale.ROOT)
        return courses.filter { c ->
            val regionOk = region.isEmpty() || region == REGION_ALL || c.region == region
            val qOk = q.isEmpty() ||
                c.name.lowercase(Locale.ROOT).contains(q) ||
                c.city.lowercase(Locale.ROOT).contains(q) ||
                c.region.lowercase(Locale.ROOT).contains(q)
            regionOk && qOk
        }
    }

    /** Picker order: recently used → favorites → everything else (filtered). */
    fun orderPicker(
        courses: List<Course>,
        query: String,
        region: String,
        recents: List<String>,
        favorites: List<String>
    ): List<Course> {
        val found = searchCourses(courses, query, region)
        val byId = found.associateBy { it.id }
        val out = mutableListOf<Course>()
        val used = mutableSetOf<String>()
        for (id in recents) byId[id]?.let { if (used.add(id)) out.add(it) }
        for (id in favorites) byId[id]?.let { if (used.add(id)) out.add(it) }
        for (c in found) if (used.add(c.id)) out.add(c)
        return out
    }

    fun mergeCourses(seeded: List<Course>, custom: List<Course>): List<Course> {
        val map = custom.associateBy { it.id }
        val out = seeded.map { s -> map[s.id]?.let { it.copy(custom = true) } ?: s }.toMutableList()
        val seededIds = seeded.map { it.id }.toSet()
        for (c in custom) if (c.id !in seededIds) out.add(c.copy(custom = true))
        return out
    }

    fun pushRecent(recents: List<String>, id: String, limit: Int = 8): List<String> =
        (listOf(id) + recents.filter { it != id }).take(limit)

    fun toggleFavorite(favorites: List<String>, id: String): List<String> =
        if (favorites.contains(id)) favorites.filter { it != id } else listOf(id) + favorites

    // ── Share text summaries (EN / KO) ──────────────────────────────────────
    private fun courseLine(r: Round, lang: Lang): String {
        val holesWord = if (lang == Lang.KO) "${r.holes}홀" else "${r.holes} holes"
        val teePart = if (r.teeName.isNotEmpty()) "${r.teeName}, " else ""
        return "⛳ ${r.courseName} · ${r.dateIso} ($teePart$holesWord)"
    }

    fun shareText(r: Round, lang: Lang): String {
        val ko = lang == Lang.KO
        val sb = StringBuilder()
        sb.append(courseLine(r, lang)).append("\n")
        val parts = mutableListOf<String>()
        parts.add((if (ko) "넷 " else "Net ") + dispToPar(netTotal(r)))
        grossTotal(r)?.let { parts.add((if (ko) "그로스 " else "Gross ") + it) }
        puttsTotal(r)?.let { parts.add((if (ko) "퍼트 " else "Putts ") + it) }
        sb.append(parts.joinToString(" · ")).append("\n")

        val g = girStats(r)
        val fw = fairwayStats(r)
        val line3 = mutableListOf<String>()
        g.pct?.let { line3.add("GIR $it%") }
        fw.pct?.let { line3.add((if (ko) "페어웨이 " else "Fairways ") + "$it%") }
        if (puttsHoles(r) > 0) line3.add((if (ko) "3퍼트 " else "3-putts ") + threePuttCount(r))
        if (line3.isNotEmpty()) sb.append(line3.joinToString(" · ")).append("\n")

        fun nine(label: String, from: Int, to: Int) {
            if (from > r.holes) return
            val sub = subtotal(r, from, to)
            val head = mutableListOf<String>()
            sub.par?.let { head.add((if (ko) "파 " else "Par ") + it) }
            val tail = mutableListOf<String>()
            sub.net?.let { tail.add((if (ko) "넷 " else "Net ") + dispToPar(it)) }
            sub.gross?.let { tail.add((if (ko) "그로스 " else "Gross ") + it) }
            sub.putts?.let { tail.add((if (ko) it.toString() + "퍼트" else it.toString() + " putts")) }
            val headStr = if (head.isEmpty()) "" else " (${head.joinToString(", ")})"
            sb.append("\n").append(label).append(headStr)
            if (tail.isNotEmpty()) sb.append(": ").append(tail.joinToString(" · "))
            sb.append("\n")
            val cells = mutableListOf<String>()
            for (h in from..to) {
                val idx = h - 1
                if (idx >= r.holes) break
                val s = r.scores.getOrNull(idx)
                if (s == null || !s.entered) {
                    cells.add("$h -")
                } else {
                    val gr = grossFor(s.net, parAt(r, idx))
                    cells.add(if (gr != null) "$h ${dispToPar(s.net)} ($gr)" else "$h ${dispToPar(s.net)}")
                }
            }
            sb.append(cells.joinToString(" · ")).append("\n")
        }

        nine(if (ko) "전반 9" else "Front 9", 1, 9)
        if (r.holes > 9) nine(if (ko) "후반 9" else "Back 9", 10, 18)

        sb.append("\n")
        sb.append(if (ko) "StrokeTally — 골프 스코어카드·통계" else "StrokeTally — Golf Scorecard & Stats")
        return sb.toString()
    }

    fun statsShareText(rounds: List<Round>, lang: Lang): String {
        val ko = lang == Lang.KO
        val st = overallStats(rounds)
        val sb = StringBuilder()
        sb.append("📊 StrokeTally — ").append(if (ko) "통계" else "Stats")
            .append(" (").append(st.rounds).append(if (ko) "라운드)" else " rounds)").append("\n")

        val l1 = mutableListOf<String>()
        l1.add((if (ko) "평균 넷 " else "Avg Net ") + dispSigned1(st.avgNet))
        if (st.avgGross != null) l1.add((if (ko) "평균 그로스 " else "Avg Gross ") + fmt1(st.avgGross))
        if (st.bestNet != null) l1.add((if (ko) "베스트 " else "Best ") + dispToPar(st.bestNet))
        sb.append(l1.joinToString(" · ")).append("\n")

        val l2 = mutableListOf<String>()
        if (st.avgPutts != null) l2.add((if (ko) "퍼트/라운드 " else "Putts/round ") + fmt1(st.avgPutts))
        if (st.threePuttsPerRound != null) {
            val pctPart = if (st.threePuttPct != null) (if (ko) " (퍼트 홀의 ${st.threePuttPct}%)" else " (${st.threePuttPct}% of putt holes)") else ""
            l2.add((if (ko) "3퍼트 " else "3-putts ") + fmt1(st.threePuttsPerRound) + (if (ko) "/라운드" else "/round") + pctPart)
        }
        if (l2.isNotEmpty()) sb.append(l2.joinToString(" · ")).append("\n")

        val l3 = mutableListOf<String>()
        st.gir.pct?.let { l3.add("GIR $it%") }
        st.fairway.pct?.let { l3.add((if (ko) "페어웨이 " else "Fairways ") + "$it%") }
        st.upDown.pct?.let { l3.add((if (ko) "업앤다운 " else "Up & Down ") + "$it%") }
        if (l3.isNotEmpty()) sb.append(l3.joinToString(" · ")).append("\n")

        if (st.stg.count > 0) {
            val s = st.stg
            if (ko) {
                sb.append("그린 도달 평균 ${fmt1(s.avg ?: 0.0)}타 · 1타: ${s.p1}% · 2타: ${s.p2}% · 3타: ${s.p3}% · 4타+: ${s.p4plus}%\n")
            } else {
                sb.append("Shots to Green avg ${fmt1(s.avg ?: 0.0)} · 1: ${s.p1}% · 2: ${s.p2}% · 3: ${s.p3}% · 4+: ${s.p4plus}%\n")
            }
        }

        val parParts = st.parStats.filter { it.holes > 0 }.map { p ->
            val label = if (ko) "파${p.par} " else "Par ${p.par} "
            label + dispSigned1(p.avgNet)
        }
        if (parParts.isNotEmpty()) {
            sb.append(parParts.joinToString(" · "))
                .append(if (ko) " (평균 파 대비)\n" else " (avg to par)\n")
        }

        if (st.latestDiff != null) {
            val d = fmt1(st.latestDiff)
            sb.append(if (ko) "예상 디퍼런셜 (비공식): $d\n" else "Estimated differential (unofficial): $d\n")
        }
        sb.append("\n")
        sb.append(if (ko) "StrokeTally — 골프 스코어카드·통계" else "StrokeTally — Golf Scorecard & Stats")
        return sb.toString()
    }
}
