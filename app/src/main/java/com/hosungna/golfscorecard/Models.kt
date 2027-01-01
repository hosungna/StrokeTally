package com.hosungna.golfscorecard

/**
 * Pure data models for StrokeTally (Golf Scorecard & Stats).
 * Mirrored 1:1 in golfscorecard-ios-repo/GolfScorecard/Models.swift.
 * No Android imports here: this file compiles in the JVM harness too.
 */

enum class Lang { EN, KO }

/** Fairway result on a tee shot. NA is the default (and always the default on Par 3). */
enum class Fairway { LEFT, CENTER, RIGHT, NA }

/** Green-in-regulation choice: AUTO computes from gross/putts/par; YES/NO override it. */
enum class GirChoice { AUTO, YES, NO }

data class Tee(
    val name: String,
    val yards: Int? = null,
    val rating: Double? = null,
    val slope: Int? = null
)

data class HoleInfo(
    val hole: Int,
    val par: Int? = null,
    val yards: Int? = null,
    val si: Int? = null
)

data class Course(
    val id: String,
    val name: String,
    val city: String = "",
    val region: String = "LA",
    val holes: Int = 18,
    val par: Int? = null,
    val tees: List<Tee> = emptyList(),
    val holeInfo: List<HoleInfo> = emptyList(),
    val custom: Boolean = false
) {
    /** True when the template lacks tee yardage/rating/slope or hole-by-hole data. */
    val isPartial: Boolean
        get() = holeInfo.isEmpty() || tees.none { it.yards != null && it.rating != null && it.slope != null }
}

data class HoleScore(
    val hole: Int,
    val net: Int? = null,
    val putts: Int? = null,
    val shotsToGreen: Int? = null,
    val fairway: Fairway = Fairway.NA,
    val gir: GirChoice = GirChoice.AUTO,
    val penalties: Int = 0,
    val bunker: Boolean = false,
    val upAndDown: Boolean? = null
) {
    val entered: Boolean get() = net != null

    val isBlank: Boolean
        get() = net == null && putts == null && shotsToGreen == null && fairway == Fairway.NA &&
            gir == GirChoice.AUTO && penalties == 0 && !bunker && upAndDown == null
}

data class Round(
    val id: String,
    val courseId: String? = null,
    val courseName: String,
    val dateIso: String,
    val teeName: String = "",
    val holes: Int = 18,
    val pars: List<Int?> = emptyList(),
    val yards: List<Int?> = emptyList(),
    val sis: List<Int?> = emptyList(),
    val rating: Double? = null,
    val slope: Int? = null,
    val scores: List<HoleScore> = emptyList(),
    val finished: Boolean = false
)

data class AppSettings(
    val lang: Lang = Lang.EN,
    val sunlight: Boolean = false,
    val autoAdvance: Boolean = false,
    val helpDismissed: Boolean = false,
    val favorites: List<String> = emptyList(),
    val recents: List<String> = emptyList(),
    val customCourses: List<Course> = emptyList()
)

data class GirStats(val attempts: Int, val made: Int, val pct: Int?)

data class FairwayStats(val attempts: Int, val hits: Int, val pct: Int?)

data class UpDownStats(val attempts: Int, val made: Int, val pct: Int?)

/** Shots-to-Green dashboard: average and 1 / 2 / 3 / 4+ percentage distribution. */
data class ShotsToGreenStats(
    val count: Int,
    val avg: Double?,
    val p1: Int?,
    val p2: Int?,
    val p3: Int?,
    val p4plus: Int?
)

data class ParStat(val par: Int, val holes: Int, val avgNet: Double?, val girPct: Int?)

/** Holes where the green was reached late (shots to green >= 3). */
data class LateGreenStats(val count: Int, val avgStrokesLost: Double?)

data class Subtotal(
    val par: Int?,
    val yards: Int?,
    val net: Int?,
    val gross: Int?,
    val putts: Int?
)

data class OverallStats(
    val rounds: Int,
    val avgNet: Double?,
    val avgGross: Double?,
    val avgPutts: Double?,
    val threePuttsPerRound: Double?,
    val threePuttPct: Int?,
    val gir: GirStats,
    val fairway: FairwayStats,
    val upDown: UpDownStats,
    val stg: ShotsToGreenStats,
    val parStats: List<ParStat>,
    val late: LateGreenStats,
    val bestNet: Int?,
    val latestDiff: Double?,
    val bestDiff: Double?
)

/** One point on the round-by-round trend chart (net to par for a round with entries). */
data class TrendPoint(val roundId: String, val dateIso: String, val net: Int?)
