import com.hosungna.golfscorecard.*
import kotlin.math.abs

/**
 * Compiled-Kotlin JVM unit tests for StrokeTally's Core (Core.kt, Models.kt).
 * Mirror of tools/logic_test.py and golfscorecard-ios-repo/GolfScorecard/Core.swift.
 * Run:  sh golfscorecard-repo/tools/run_kotlin_harness.sh
 */

var pass = 0
var fail = 0

fun chk(name: String, ok: Boolean, detail: String = "") {
    if (ok) pass++ else { fail++; println("FAIL $name $detail") }
}

fun near(name: String, a: Double?, b: Double, tol: Double = 1e-6) {
    chk(name, a != null && abs(a - b) <= tol, "$a vs $b")
}

fun eq(name: String, a: String?, b: String) = chk(name, a == b, "[$a] vs [$b]")

fun h(
    hole: Int, net: Int? = null, putts: Int? = null, stg: Int? = null,
    fw: Fairway = Fairway.NA, gir: GirChoice = GirChoice.AUTO, pen: Int = 0,
    bunker: Boolean = false, ud: Boolean? = null
) = HoleScore(hole, net, putts, stg, fw, gir, pen, bunker, ud)

fun ranchoCourse(): Course {
    val pars = listOf(4, 4, 3, 5, 4, 4, 4, 3, 4, 4, 4, 3, 4, 4, 4, 3, 5, 5)
    val yards = listOf(344, 403, 141, 469, 356, 360, 337, 168, 366, 354, 411, 170, 357, 335, 381, 157, 475, 452)
    val info = (0 until 18).map { HoleInfo(it + 1, pars[it], yards[it], if (it == 0) 7 else null) }
    val tees = listOf(
        Tee("Black", 6839, 72.8, 130), Tee("Blue", 6419, 70.9, 125),
        Tee("White", 6036, 69.1, 121), Tee("Yellow", 5644, 67.1, 116)
    )
    return Course("rancho-park-golf-course", "Rancho Park Golf Course", "Los Angeles", "LA", 18, 71, tees, info)
}

fun sampleRound(): Round {
    val c = ranchoCourse()
    val white = c.tees[2]
    var r = Core.newRound("r1", c, "", "2026-12-31", white, 18)
    val s = listOf(
        h(1, 1, 2, 3, Fairway.LEFT, bunker = true, ud = false),
        h(2, 0, 2, 2, Fairway.CENTER, ud = true),
        h(3, 0, 2, 1),
        h(4, -1, 2, 2, Fairway.CENTER),
        h(5, 2, 3, 4, Fairway.RIGHT),
        h(6, 1, 2, 3, Fairway.NA, GirChoice.NO, ud = false),
        h(7, 0, 1, 2, Fairway.CENTER),
        h(8, 1, 2, 1, Fairway.NA, GirChoice.YES, ud = true),
        h(9, 0, 2, 2, Fairway.LEFT),
        h(10, 0, 2, 2, Fairway.CENTER, ud = true),
        h(11, 1, 2, 3, Fairway.LEFT),
        h(12, 0, 2, 1),
        h(13, 2, 3, 4, Fairway.RIGHT, pen = 1, bunker = true),
        h(14, 0, 2, 2, Fairway.CENTER),
        h(15, 1, 2, 3, Fairway.CENTER),
        h(16, 1, 2, 2),
        h(17, 1, 3, 3, Fairway.LEFT),
        h(18, 2, 2, 4, Fairway.RIGHT)
    )
    for ((i, sc) in s.withIndex()) r = Core.setScore(r, i, sc)
    return r
}

fun main() {
    // ── Formatting ──────────────────────────────────────────────────────────
    eq("dispToPar null", Core.dispToPar(null), "—")
    eq("dispToPar 0", Core.dispToPar(0), "E")
    eq("dispToPar +3", Core.dispToPar(3), "+3")
    eq("dispToPar -1", Core.dispToPar(-1), "-1")
    eq("fmt1 77.06", Core.fmt1(77.06), "77.1")
    eq("fmt1 -0.0", Core.fmt1(-0.0), "0.0")
    eq("disp1 null", Core.disp1(null), "—")
    eq("disp1 2.4444", Core.disp1(2.4444), "2.4")
    eq("dispSigned1 0", Core.dispSigned1(0.0), "E")
    eq("dispSigned1 5.24", Core.dispSigned1(5.24), "+5.2")
    eq("dispSigned1 -1.25", Core.dispSigned1(-1.25), "-1.3")
    eq("fmtInt 2944", Core.fmtInt(2944), "2,944")
    eq("isoDate", Core.isoDate(2026, 12, 31), "2026-12-31")
    eq("isoDate pad", Core.isoDate(2027, 1, 5), "2027-01-05")
    near("round1 12.95", Core.round1(12.95), 13.0)
    near("round1 -1.25", Core.round1(-1.25), -1.3)
    chk("pct 1/3", Core.pct(1, 3) == 33, "${Core.pct(1, 3)}")
    chk("pct 2/3", Core.pct(2, 3) == 67, "${Core.pct(2, 3)}")
    chk("pct 0/0 null", Core.pct(0, 0) == null)

    // ── Clamps / gross ──────────────────────────────────────────────────────
    chk("grossFor 4+0", Core.grossFor(0, 4) == 4)
    chk("grossFor -1,5", Core.grossFor(-1, 5) == 4)
    chk("grossFor null par", Core.grossFor(1, null) == null)
    chk("clampNet low", Core.clampNet(-99) == Core.MIN_NET)
    chk("clampNet high", Core.clampNet(99) == Core.MAX_NET)
    chk("clampPutts low", Core.clampPutts(-2) == 0)
    chk("clampPutts high", Core.clampPutts(50) == Core.MAX_PUTTS)

    // ── New round from course ───────────────────────────────────────────────
    val c = ranchoCourse()
    val white = c.tees[2]
    val r0 = Core.newRound("r1", c, "Ignored typed name", "2026-12-31", white, 18)
    eq("newRound name uses course", r0.courseName, "Rancho Park Golf Course")
    chk("newRound holes 18", r0.holes == 18)
    chk("newRound pars size", r0.pars.size == 18)
    chk("newRound par1", r0.pars[0] == 4)
    chk("newRound yard1", r0.yards[0] == 344)
    chk("newRound si1", r0.sis[0] == 7)
    chk("newRound si2 null", r0.sis[1] == null)
    chk("newRound rating", r0.rating == 69.1)
    chk("newRound slope", r0.slope == 121)
    chk("newRound teeName", r0.teeName == "White")
    chk("newRound scores blank", r0.scores.size == 18 && r0.scores.all { it.isBlank })
    chk("newRound not finished", !r0.finished)

    val r9 = Core.newRound("r9", c, "", "2026-12-31", white, 9)
    chk("9-hole holes", r9.holes == 9 && r9.pars.size == 9 && r9.scores.size == 9)
    chk("9-hole yards last 366", r9.yards[8] == 366)
    val nineCourse = Course("nine", "Nine GC", "Test", "LA", 9, 33, emptyList(), emptyList())
    chk("holeCount nine template", Core.holeCount(nineCourse, 18) == 9)
    val rNo = Core.newRound("rn", null, "  My Park ", "2026-12-31", null, 9)
    eq("no-course name", rNo.courseName, "My Park")
    chk("no-course pars null", rNo.pars.all { it == null } && rNo.pars.size == 9)
    chk("no-course courseId null", rNo.courseId == null)
    eq("no-course blank name fallback", Core.newRound("rb", null, "   ", "2026-12-31", null, 9).courseName, "Golf Round")
    chk("newRound no tee", rNo.teeName == "" && rNo.rating == null && rNo.slope == null)

    // ── Sample round math ───────────────────────────────────────────────────
    val r = sampleRound()
    chk("holesEntered 18", Core.holesEntered(r) == 18)
    chk("netTotal +12", Core.netTotal(r) == 12, "${Core.netTotal(r)}")
    chk("grossTotal 83", Core.grossTotal(r) == 83, "${Core.grossTotal(r)}")
    chk("puttsTotal 38", Core.puttsTotal(r) == 38, "${Core.puttsTotal(r)}")
    chk("threePuttCount 3", Core.threePuttCount(r) == 3, "${Core.threePuttCount(r)}")
    chk("puttsHoles 18", Core.puttsHoles(r) == 18)
    near("threePuttRate 17", Core.threePuttRate(r), 17.0)

    chk("girAuto true", Core.girAuto(4, 2, 4) == true)
    chk("girAuto false", Core.girAuto(5, 2, 4) == false)
    chk("girAuto par3 true", Core.girAuto(2, 1, 3) == true)
    chk("girAuto par3 3g1p false", Core.girAuto(3, 1, 3) == false)
    chk("girAuto par3 false", Core.girAuto(4, 2, 3) == false)
    chk("girAuto par5 true", Core.girAuto(5, 2, 5) == true)
    chk("girAuto missing putts", Core.girAuto(4, null, 4) == null)
    chk("girAuto missing par", Core.girAuto(4, 2, null) == null)
    chk("girResolved NO override", Core.girResolved(h(8, 0, 1, 1, gir = GirChoice.NO), 3) == false)
    chk("girResolved YES override", Core.girResolved(h(8, 2, 3, 1, gir = GirChoice.YES), 3) == true)

    val gir = Core.girStats(r)
    chk("gir attempts 18", gir.attempts == 18, "${gir.attempts}")
    chk("gir made 9", gir.made == 9, "${gir.made}")
    chk("gir pct 50", gir.pct == 50, "${gir.pct}")

    val fw = Core.fairwayStats(r)
    chk("fairway att 13", fw.attempts == 13, "${fw.attempts}")
    chk("fairway hits 6", fw.hits == 6, "${fw.hits}")
    chk("fairway pct 46", fw.pct == 46, "${fw.pct}")

    val ud = Core.upDownStats(r)
    chk("updown att 5", ud.attempts == 5, "${ud.attempts}")
    chk("updown made 3", ud.made == 3, "${ud.made}")
    chk("updown pct 60", ud.pct == 60, "${ud.pct}")

    val stg = Core.shotsToGreenStats(r)
    chk("stg count 18", stg.count == 18, "${stg.count}")
    near("stg avg 44/18", stg.avg, 44.0 / 18.0)
    chk("stg p1 17", stg.p1 == 17, "${stg.p1}")
    chk("stg p2 39", stg.p2 == 39, "${stg.p2}")
    chk("stg p3 28", stg.p3 == 28, "${stg.p3}")
    chk("stg p4plus 17", stg.p4plus == 17, "${stg.p4plus}")

    val pb = Core.parBreakdown(r)
    chk("parStats size 3", pb.size == 3)
    chk("par3 count 4", pb[0].holes == 4, "${pb[0].holes}")
    near("par3 avg 0.5", pb[0].avgNet, 0.5)
    chk("par3 gir 75", pb[0].girPct == 75, "${pb[0].girPct}")
    chk("par4 count 11", pb[1].holes == 11, "${pb[1].holes}")
    near("par4 avg 8/11", pb[1].avgNet, 8.0 / 11.0)
    chk("par4 gir 36", pb[1].girPct == 36, "${pb[1].girPct}")
    chk("par5 count 3", pb[2].holes == 3, "${pb[2].holes}")
    near("par5 avg 2/3", pb[2].avgNet, 2.0 / 3.0)
    chk("par5 gir 67", pb[2].girPct == 67, "${pb[2].girPct}")

    val late = Core.lateGreenStats(r)
    chk("late count 8", late.count == 8, "${late.count}")
    near("late avg 11/8", late.avgStrokesLost, 11.0 / 8.0)

    near("est diff 83/69.1/121", Core.estimatedDifferential(83, 69.1, 121), 13.0)
    near("est diff raw", Core.estimatedDifferential(72, 72.0, 113), 0.0)
    chk("est diff null slope", Core.estimatedDifferential(83, 69.1, 0) == null)
    chk("est diff null rating", Core.estimatedDifferential(83, null, 121) == null)
    near("roundDifferential complete", Core.roundDifferential(r), 13.0)
    val partial = Core.setScore(r, 17, HoleScore(hole = 18))
    chk("roundDifferential partial null", Core.roundDifferential(partial) == null)
    val r9Full = r9.copy(scores = r9.scores.map { it.copy(net = 0, putts = 2) }, finished = true)
    chk("roundDifferential 9-hole null", Core.roundDifferential(r9Full) == null)
    val noRating = Core.newRound("r2", null, "X", "2026-12-31", null, 9)
    chk("roundDifferential no rating null", Core.roundDifferential(noRating) == null)

    val sf = Core.subtotal(r, 1, 9)
    chk("front par 35", sf.par == 35, "${sf.par}")
    chk("front yards 2944", sf.yards == 2944, "${sf.yards}")
    chk("front net +4", sf.net == 4, "${sf.net}")
    chk("front gross 39", sf.gross == 39, "${sf.gross}")
    chk("front putts 18", sf.putts == 18, "${sf.putts}")
    val sb = Core.subtotal(r, 10, 18)
    chk("back par 36", sb.par == 36, "${sb.par}")
    chk("back yards 3092", sb.yards == 3092, "${sb.yards}")
    chk("back net +8", sb.net == 8, "${sb.net}")
    chk("back gross 44", sb.gross == 44, "${sb.gross}")
    chk("back putts 20", sb.putts == 20, "${sb.putts}")
    val blankSub = Core.subtotal(r0, 1, 9)
    chk("blank subtotal net null", blankSub.net == null && blankSub.gross == null && blankSub.putts == null)
    chk("blank subtotal par 35 still", blankSub.par == 35 && blankSub.yards == 2944)

    val noPar = Core.newRound("rn2", null, "My Park", "2026-12-31", null, 9)
    val noPar2 = Core.setScore(noPar, 0, HoleScore(hole = 1, net = 1, putts = 2))
    chk("no-course gross null", Core.grossTotal(noPar2) == null)
    chk("no-course net 1", Core.netTotal(noPar2) == 1)
    chk("no-course front par null", Core.subtotal(noPar2, 1, 9).par == null)
    chk("no-course gross subtotal null", Core.subtotal(noPar2, 1, 9).gross == null)

    // ── setScore / normalizeRound ───────────────────────────────────────────
    var rr = Core.newRound("x", c, "", "2026-12-31", white, 18)
    rr = Core.setScore(rr, 0, rr.scores[0].copy(net = 2))
    chk("setScore net", rr.scores[0].net == 2 && rr.scores[0].hole == 1)
    chk("setScore other untouched", rr.scores[1].net == null)
    val shortRound = rr.copy(scores = rr.scores.take(5), pars = rr.pars.take(5))
    val norm = Core.normalizeRound(shortRound)
    chk("normalize pads scores", norm.scores.size == 18 && norm.pars.size == 18)
    chk("normalize keeps data", norm.scores[0].net == 2)

    // ── Aggregates ──────────────────────────────────────────────────────────
    var rb = Core.newRound("rB", c, "", "2027-01-02", white, 9)
    val bScores = listOf(
        h(1, 0, 2, 2, Fairway.CENTER), h(2, 1, 2, 3, Fairway.LEFT), h(3, 0, 2, 1),
        h(4, -1, 1, 1, gir = GirChoice.YES), h(5, 1, 2, 2, Fairway.CENTER), h(6, 1, 3, 3),
        h(7, 0, 2, 2, Fairway.CENTER), h(8, 0, 2, 1), h(9, 0, 2, 2, Fairway.RIGHT)
    )
    for ((i, sc) in bScores.withIndex()) rb = Core.setScore(rb, i, sc)
    chk("rB net +2", Core.netTotal(rb) == 2, "${Core.netTotal(rb)}")
    chk("rB gross 37", Core.grossTotal(rb) == 37, "${Core.grossTotal(rb)}")
    chk("rB putts 18", Core.puttsTotal(rb) == 18, "${Core.puttsTotal(rb)}")
    chk("rB diff null (9-hole)", Core.roundDifferential(rb) == null)
    val rounds = listOf(rb, r) // newest first
    val best = Core.bestRound(rounds)
    chk("bestRound is rB (normalized)", best != null && best.id == "rB", best?.id ?: "null")
    near("avgNet (12+2)/2=7", Core.avgNet(rounds), 7.0)
    near("avgGross (83+37)/2=60", Core.avgGross(rounds), 60.0)
    near("avgPutts (38+18)/2=28", Core.avgPuttsPerRound(rounds), 28.0)
    near("avg3putts (3+1)/2=2", Core.avgThreePuttsPerRound(rounds), 2.0)
    near("latestDiff is r's", Core.latestDifferential(rounds), 13.0)
    near("bestDiff min", Core.bestDifferential(rounds), 13.0)
    val st = Core.overallStats(rounds)
    chk("overall rounds 2", st.rounds == 2)
    chk("overall bestNet 2", st.bestNet == 2, "${st.bestNet}")
    near("overall avgNet 7", st.avgNet, 7.0)
    chk("overall stg count 27", st.stg.count == 27, "${st.stg.count}")
    chk("overall gir pct", st.gir.pct == Core.pct(st.gir.made, st.gir.attempts))
    chk("overall late count 10", st.late.count == 10, "${st.late.count}")
    chk("overall threePuttPct", st.threePuttPct == 15, "${st.threePuttPct}")

    val blank = Core.newRound("rZ", c, "", "2026-12-30", white, 18)
    chk("statsRounds excludes blank", Core.statsRounds(listOf(blank)).isEmpty())
    chk("overallStats empty safe", Core.overallStats(emptyList()).rounds == 0 && Core.overallStats(emptyList()).avgNet == null)
    chk("bestRound empty null", Core.bestRound(emptyList()) == null)

    var list = Core.upsertRound(emptyList(), blank)
    chk("upsert new prepends", list.size == 1 && list[0].id == "rZ")
    list = Core.upsertRound(list, r)
    chk("upsert prepends new", list.size == 2 && list[0].id == "r1")
    list = Core.upsertRound(list, r.copy(finished = true))
    chk("upsert replaces in place", list.size == 2 && list[0].id == "r1" && list[0].finished)
    chk("activeRound is unfinished rZ", Core.activeRound(list)?.id == "rZ")
    chk("activeRound none when all finished", Core.activeRound(listOf(r.copy(finished = true))) == null)
    chk("deleteRound", Core.deleteRound(list, "rZ").size == 1)

    val tp = Core.trendPoints(rounds, 10)
    chk("trend 2 pts oldest first", tp.size == 2 && tp[0].roundId == "r1" && tp[1].roundId == "rB")
    chk("trend values", tp[0].net == 12 && tp[1].net == 2)
    chk("trend limit 1", Core.trendPoints(rounds, 1).size == 1 && Core.trendPoints(rounds, 1)[0].roundId == "rB")

    // ── Course DB helpers ───────────────────────────────────────────────────
    val courses = listOf(
        c,
        Course("torrey-north", "Torrey Pines Golf Course — North", "La Jolla", "San Diego", 18, 72, emptyList(), emptyList()),
        Course("hansen-dam", "Hansen Dam Golf Course", "Pacoima", "LA", 18, 72, emptyList(), emptyList()),
        Course("mackenzie", "Alister MacKenzie Golf Course", "Sacramento", "Sacramento", 18, 72, emptyList(), emptyList())
    )
    chk("search all", Core.searchCourses(courses, "", "All").size == 4)
    chk("search region LA", Core.searchCourses(courses, "", "LA").map { it.id }.toSet() == setOf("rancho-park-golf-course", "hansen-dam"))
    chk("search query torrey", Core.searchCourses(courses, "torrey", "All").single().id == "torrey-north")
    chk("search query city pacoima", Core.searchCourses(courses, "pacoima", "All").single().id == "hansen-dam")
    chk("search query region name", Core.searchCourses(courses, "sacramento", "All").single().id == "mackenzie")
    chk("search query+region miss", Core.searchCourses(courses, "torrey", "LA").isEmpty())
    val ordered = Core.orderPicker(courses, "", "All", recents = listOf("hansen-dam"), favorites = listOf("torrey-north", "hansen-dam"))
    chk("orderPicker recents first", ordered[0].id == "hansen-dam")
    chk("orderPicker favorites next", ordered[1].id == "torrey-north")
    chk("orderPicker rest", ordered.map { it.id }.drop(2) == listOf("rancho-park-golf-course", "mackenzie"))
    val custom = listOf(
        Course("rancho-park-golf-course", "Rancho Park GC (edited)", "Los Angeles", "LA", 18, 70, emptyList(), emptyList()),
        Course("my-course", "My Course", "Somewhere", "Ventura", 9, 36, emptyList(), emptyList())
    )
    val merged = Core.mergeCourses(courses, custom)
    chk("mergeCourses overrides in place", merged.size == 5 && merged[0].name == "Rancho Park GC (edited)" && merged[0].custom)
    chk("mergeCourses appends new custom", merged.last().id == "my-course" && merged.last().custom)
    chk("mergeCourses seeded flag", !merged[1].custom)
    chk("pushRecent adds front", Core.pushRecent(listOf("a", "b"), "c") == listOf("c", "a", "b"))
    chk("pushRecent dedupes", Core.pushRecent(listOf("a", "b"), "b") == listOf("b", "a"))
    chk("pushRecent limit", Core.pushRecent((1..12).map { "c$it" }, "new", 8) == listOf("new") + (1..7).map { "c$it" })
    chk("toggleFavorite add", Core.toggleFavorite(listOf("a"), "b") == listOf("b", "a"))
    chk("toggleFavorite remove", Core.toggleFavorite(listOf("a", "b"), "a") == listOf("b"))
    chk("isPartial seeded no hole info", courses[1].isPartial)
    chk("isPartial rancho false", !c.isPartial)
    chk("isPartial tees missing ratings", Course("x", "X", "", "LA", 18, 72, listOf(Tee("Blue", 6000, null, null)), listOf(HoleInfo(1, 4, 350))).isPartial)

    // ── Share text (exact) ──────────────────────────────────────────────────
    val shareEn = buildString {
        append("⛳ Rancho Park Golf Course · 2026-12-31 (White, 18 holes)\n")
        append("Net +12 · Gross 83 · Putts 38\n")
        append("GIR 50% · Fairways 46% · 3-putts 3\n")
        append("\nFront 9 (Par 35): Net +4 · Gross 39 · 18 putts\n")
        append("1 +1 (5) · 2 E (4) · 3 E (3) · 4 -1 (4) · 5 +2 (6) · 6 +1 (5) · 7 E (4) · 8 +1 (4) · 9 E (4)\n")
        append("\nBack 9 (Par 36): Net +8 · Gross 44 · 20 putts\n")
        append("10 E (4) · 11 +1 (5) · 12 E (3) · 13 +2 (6) · 14 E (4) · 15 +1 (5) · 16 +1 (4) · 17 +1 (6) · 18 +2 (7)\n")
        append("\nStrokeTally — Golf Scorecard & Stats")
    }
    eq("shareText EN", Core.shareText(r, Lang.EN), shareEn)
    val shareKo = Core.shareText(r, Lang.KO)
    chk("shareText KO header", shareKo.startsWith("⛳ Rancho Park Golf Course · 2026-12-31 (White, 18홀)\n넷 +12 · 그로스 83 · 퍼트 38\n"))
    chk("shareText KO line3", shareKo.contains("GIR 50% · 페어웨이 46% · 3퍼트 3\n"))
    chk("shareText KO front", shareKo.contains("\n전반 9 (파 35): 넷 +4 · 그로스 39 · 18퍼트\n"))
    chk("shareText KO footer", shareKo.endsWith("StrokeTally — 골프 스코어카드·통계"))

    val sharePartial = Core.shareText(noPar2, Lang.EN)
    chk("shareText partial header", sharePartial.startsWith("⛳ My Park · 2026-12-31 (9 holes)\nNet +1 · Putts 2\n3-putts 0\n"), sharePartial)
    chk("shareText partial front", sharePartial.contains("\nFront 9: Net +1 · 2 putts\n1 +1 · 2 -"), sharePartial)
    chk("shareText partial no back", !sharePartial.contains("Back 9"))
    val sharePartialKo = Core.shareText(noPar2, Lang.KO)
    chk("shareText partial KO", sharePartialKo.contains("\n전반 9: 넷 +1 · 2퍼트\n1 +1 · 2 -"), sharePartialKo)

    val statsEn = Core.statsShareText(rounds, Lang.EN)
    chk("statsShare EN title", statsEn.startsWith("📊 StrokeTally — Stats (2 rounds)\n"), statsEn)
    chk("statsShare EN avg", statsEn.contains("Avg Net +7.0 · Avg Gross 60.0 · Best +2\n"), statsEn)
    chk("statsShare EN putts", statsEn.contains("Putts/round 28.0 · 3-putts 2.0/round (15% of putt holes)\n"), statsEn)
    chk("statsShare EN stg", statsEn.contains("Shots to Green avg 2.3 · 1: 22% · 2: 41% · 3: 26% · 4+: 11%\n"), statsEn)
    chk("statsShare EN diff", statsEn.contains("Estimated differential (unofficial): 13.0\n"), statsEn)
    chk("statsShare EN footer", statsEn.endsWith("StrokeTally — Golf Scorecard & Stats"))
    val statsKo = Core.statsShareText(rounds, Lang.KO)
    chk("statsShare KO title", statsKo.startsWith("📊 StrokeTally — 통계 (2라운드)\n"), statsKo)
    chk("statsShare KO footer", statsKo.endsWith("StrokeTally — 골프 스코어카드·통계"))

    println("Kotlin harness: $pass passed, $fail failed")
    if (fail > 0) kotlin.system.exitProcess(1)
}
