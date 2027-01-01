package com.hosungna.golfscorecard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Course database loaded from assets/courses.json. */
data class CourseDB(
    val attribution: String,
    val regions: List<String>,
    val courses: List<Course>
)

/**
 * Local persistence for StrokeTally: SharedPreferences + JSON (no Room/DataStore needed —
 * a round list and settings fit comfortably in one JSON blob, and it is trivially inspectable).
 */
object Store {
    const val KEY_SETTINGS = "settings_v1"
    const val KEY_ROUNDS = "rounds_v1"

    fun loadDb(context: Context): CourseDB {
        val raw = try {
            context.assets.open("courses.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Throwable) {
            ""
        }
        return parseDb(raw)
    }

    fun parseDb(raw: String): CourseDB {
        if (raw.isBlank()) return CourseDB("", listOf(Core.REGION_ALL), emptyList())
        return try {
            val root = JSONObject(raw)
            val regions = mutableListOf<String>()
            val rArr = root.optJSONArray("regions") ?: JSONArray()
            for (i in 0 until rArr.length()) regions.add(rArr.getString(i))
            val courses = mutableListOf<Course>()
            val cArr = root.optJSONArray("courses") ?: JSONArray()
            for (i in 0 until cArr.length()) courses.add(courseFromJson(cArr.getJSONObject(i)))
            CourseDB(root.optString("attribution"), regions, courses)
        } catch (_: Throwable) {
            CourseDB("", listOf(Core.REGION_ALL), emptyList())
        }
    }

    // ── Course JSON ─────────────────────────────────────────────────────────
    fun courseToJson(c: Course): JSONObject {
        val o = JSONObject()
        o.put("id", c.id)
        o.put("name", c.name)
        o.put("city", c.city)
        o.put("region", c.region)
        o.put("holes", c.holes)
        o.put("par", c.par ?: JSONObject.NULL)
        val tees = JSONArray()
        for (t in c.tees) {
            val tj = JSONObject()
            tj.put("name", t.name)
            tj.put("yards", t.yards ?: JSONObject.NULL)
            tj.put("rating", t.rating ?: JSONObject.NULL)
            tj.put("slope", t.slope ?: JSONObject.NULL)
            tees.put(tj)
        }
        o.put("tees", tees)
        val info = JSONArray()
        for (h in c.holeInfo) {
            val hj = JSONObject()
            hj.put("hole", h.hole)
            hj.put("par", h.par ?: JSONObject.NULL)
            hj.put("yards", h.yards ?: JSONObject.NULL)
            hj.put("si", h.si ?: JSONObject.NULL)
            info.put(hj)
        }
        o.put("holeInfo", info)
        o.put("custom", c.custom)
        return o
    }

    fun courseFromJson(o: JSONObject): Course {
        val tees = mutableListOf<Tee>()
        val tArr = o.optJSONArray("tees") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val t = tArr.getJSONObject(i)
            tees.add(
                Tee(
                    name = t.optString("name"),
                    yards = optIntOrNull(t, "yards"),
                    rating = optDoubleOrNull(t, "rating"),
                    slope = optIntOrNull(t, "slope")
                )
            )
        }
        val info = mutableListOf<HoleInfo>()
        val hArr = o.optJSONArray("holeInfo") ?: JSONArray()
        for (i in 0 until hArr.length()) {
            val h = hArr.getJSONObject(i)
            info.add(
                HoleInfo(
                    hole = h.optInt("hole", i + 1),
                    par = optIntOrNull(h, "par"),
                    yards = optIntOrNull(h, "yards"),
                    si = optIntOrNull(h, "si")
                )
            )
        }
        return Course(
            id = o.optString("id"),
            name = o.optString("name"),
            city = o.optString("city"),
            region = o.optString("region", "LA"),
            holes = if (o.optInt("holes", 18) == 9) 9 else 18,
            par = optIntOrNull(o, "par"),
            tees = tees,
            holeInfo = info,
            custom = o.optBoolean("custom", false)
        )
    }

    private fun optIntOrNull(o: JSONObject, key: String): Int? =
        if (!o.has(key) || o.isNull(key)) null else o.optInt(key)

    private fun optDoubleOrNull(o: JSONObject, key: String): Double? =
        if (!o.has(key) || o.isNull(key)) null else o.optDouble(key)

    // ── Settings JSON ───────────────────────────────────────────────────────
    fun settingsToJson(s: AppSettings): String {
        val o = JSONObject()
        o.put("lang", s.lang.name)
        o.put("sunlight", s.sunlight)
        o.put("autoAdvance", s.autoAdvance)
        o.put("helpDismissed", s.helpDismissed)
        o.put("favorites", JSONArray(s.favorites))
        o.put("recents", JSONArray(s.recents))
        val custom = JSONArray()
        for (c in s.customCourses) custom.put(courseToJson(c))
        o.put("customCourses", custom)
        return o.toString()
    }

    fun settingsFromJson(raw: String?): AppSettings? {
        if (raw.isNullOrBlank()) return null
        return try {
            val o = JSONObject(raw)
            val favs = mutableListOf<String>()
            val fArr = o.optJSONArray("favorites") ?: JSONArray()
            for (i in 0 until fArr.length()) favs.add(fArr.getString(i))
            val rec = mutableListOf<String>()
            val rArr = o.optJSONArray("recents") ?: JSONArray()
            for (i in 0 until rArr.length()) rec.add(rArr.getString(i))
            val custom = mutableListOf<Course>()
            val cArr = o.optJSONArray("customCourses") ?: JSONArray()
            for (i in 0 until cArr.length()) custom.add(courseFromJson(cArr.getJSONObject(i)))
            AppSettings(
                lang = if (o.optString("lang", "EN") == "KO") Lang.KO else Lang.EN,
                sunlight = o.optBoolean("sunlight", false),
                autoAdvance = o.optBoolean("autoAdvance", false),
                helpDismissed = o.optBoolean("helpDismissed", false),
                favorites = favs,
                recents = rec,
                customCourses = custom
            )
        } catch (_: Throwable) {
            null
        }
    }

    // ── Rounds JSON ─────────────────────────────────────────────────────────
    fun roundToJson(r: Round): JSONObject {
        val o = JSONObject()
        o.put("id", r.id)
        o.put("courseId", r.courseId ?: JSONObject.NULL)
        o.put("courseName", r.courseName)
        o.put("dateIso", r.dateIso)
        o.put("teeName", r.teeName)
        o.put("holes", r.holes)
        o.put("pars", nullableIntArray(r.pars))
        o.put("yards", nullableIntArray(r.yards))
        o.put("sis", nullableIntArray(r.sis))
        o.put("rating", r.rating ?: JSONObject.NULL)
        o.put("slope", r.slope ?: JSONObject.NULL)
        val scores = JSONArray()
        for (s in r.scores) {
            val sj = JSONObject()
            sj.put("hole", s.hole)
            sj.put("net", s.net ?: JSONObject.NULL)
            sj.put("putts", s.putts ?: JSONObject.NULL)
            sj.put("stg", s.shotsToGreen ?: JSONObject.NULL)
            sj.put("fairway", s.fairway.name)
            sj.put("gir", s.gir.name)
            sj.put("penalties", s.penalties)
            sj.put("bunker", s.bunker)
            sj.put("upAndDown", s.upAndDown ?: JSONObject.NULL)
            scores.put(sj)
        }
        o.put("scores", scores)
        o.put("finished", r.finished)
        return o
    }

    private fun nullableIntArray(list: List<Int?>): JSONArray {
        val a = JSONArray()
        for (v in list) a.put(v ?: JSONObject.NULL)
        return a
    }

    private fun readNullableInts(o: JSONObject, key: String): List<Int?> {
        val out = mutableListOf<Int?>()
        val a = o.optJSONArray(key) ?: JSONArray()
        for (i in 0 until a.length()) out.add(if (a.isNull(i)) null else a.optInt(i))
        return out
    }

    fun roundFromJson(o: JSONObject): Round {
        val scores = mutableListOf<HoleScore>()
        val sArr = o.optJSONArray("scores") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val s = sArr.getJSONObject(i)
            scores.add(
                HoleScore(
                    hole = s.optInt("hole", i + 1),
                    net = optIntOrNull(s, "net"),
                    putts = optIntOrNull(s, "putts"),
                    shotsToGreen = optIntOrNull(s, "stg"),
                    fairway = enumOr(Fairway.values(), s.optString("fairway"), Fairway.NA),
                    gir = enumOr(GirChoice.values(), s.optString("gir"), GirChoice.AUTO),
                    penalties = s.optInt("penalties", 0),
                    bunker = s.optBoolean("bunker", false),
                    upAndDown = if (!s.has("upAndDown") || s.isNull("upAndDown")) null else s.optBoolean("upAndDown")
                )
            )
        }
        return Core.normalizeRound(
            Round(
                id = o.optString("id"),
                courseId = if (!o.has("courseId") || o.isNull("courseId")) null else o.optString("courseId"),
                courseName = o.optString("courseName"),
                dateIso = o.optString("dateIso"),
                teeName = o.optString("teeName"),
                holes = if (o.optInt("holes", 18) == 9) 9 else 18,
                pars = readNullableInts(o, "pars"),
                yards = readNullableInts(o, "yards"),
                sis = readNullableInts(o, "sis"),
                rating = optDoubleOrNull(o, "rating"),
                slope = optIntOrNull(o, "slope"),
                scores = scores,
                finished = o.optBoolean("finished", false)
            )
        )
    }

    private fun <T> enumOr(values: Array<T>, name: String, fallback: T): T where T : Enum<T> =
        values.firstOrNull { it.name == name } ?: fallback

    fun roundsToJson(rounds: List<Round>): String {
        val a = JSONArray()
        for (r in rounds) a.put(roundToJson(r))
        return a.toString()
    }

    fun roundsFromJson(raw: String?): List<Round> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val a = JSONArray(raw)
            val out = mutableListOf<Round>()
            for (i in 0 until a.length()) out.add(roundFromJson(a.getJSONObject(i)))
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
