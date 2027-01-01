#!/usr/bin/env python3
"""StrokeTally logic & data test suite (Python mirror of Core.kt / Core.swift).

Covers:
  - net/gross math, GIR auto-calc + YES/NO overrides, Shots-to-Green distributions,
    3-putts, Fairway (Par 3 excluded), Up & Down, Par 3/4/5 breakdown, late-green cost
  - WHS-style estimated differential (18-hole completed only, 1-decimal rounding)
  - 9/18-hole totals, Front/Back subtotals, best round normalization, trend points
  - share text (EN/KO exact strings) and stats share text
  - course search / picker ordering / custom override merging / recents / favorites
  - seeded California course DB integrity (count, ids, regions, Rancho Park exact tees &
    holes, Torrey Pines N/S, Hansen Dam, Alister MacKenzie spelling, Buenaventura=Ventura,
    no "Twoo", ODbL 1.0 attribution, iOS copy identical)
  - EN/KO Android string resource 1:1 key + placeholder parity, Swift Strings.swift value parity
  - Kotlin/Swift Core API surface parity (same function names)

Run:  python3 golfscorecard-repo/tools/logic_test.py
"""
import json
import math
import os
import re
import sys
import xml.etree.ElementTree as ET

REPO = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WS = os.path.dirname(REPO)
COURSES_JSON = os.path.join(REPO, "app", "src", "main", "assets", "courses.json")
IOS_COURSES = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "courses.json")
STR_EN = os.path.join(REPO, "app", "src", "main", "res", "values", "strings.xml")
STR_KO = os.path.join(REPO, "app", "src", "main", "res", "values-ko", "strings.xml")
SWIFT_STRINGS = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "Strings.swift")
KOTLIN_CORE = os.path.join(REPO, "app", "src", "main", "java", "com", "hosungna", "golfscorecard", "Core.kt")
SWIFT_CORE = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "Core.swift")

tests = 0
failures = []


def check(name, ok, detail=""):
    global tests
    tests += 1
    if not ok:
        failures.append(f"{name}: {detail}")


def near(name, a, b, tol=1e-6):
    check(name, a is not None and abs(a - b) <= tol, f"{a} vs {b}")


def eq(name, a, b):
    check(name, a == b, f"[{a}] vs [{b}]")


# ── Python mirror of Core ────────────────────────────────────────────────────
MIN_NET, MAX_NET, MAX_PUTTS, MAX_PENALTIES = -3, 10, 10, 10
DEFAULT_ROUND_NAME = "Golf Round"
REGION_ALL = "All"
LATE_GREEN_SHOTS = 3


def disp_to_par(v):
    if v is None:
        return "—"
    if v == 0:
        return "E"
    return f"+{v}" if v > 0 else f"{v}"


def fmt1(v):
    clean = 0.0 if abs(v) < 0.05 else v
    return f"{clean:.1f}"


def disp1(v):
    return "—" if v is None else fmt1(v)


def round1(v):
    # half away from zero (Kotlin floor(abs*10+0.5)/10 with sign)
    a = math.floor(abs(v) * 10.0 + 0.5) / 10.0
    return -a if v < 0 else a


def disp_signed1(v):
    if v is None:
        return "—"
    r = round1(v)
    if r == 0.0:
        return "E"
    return ("+" + fmt1(r)) if r > 0 else fmt1(r)


def pct(n, d):
    if d <= 0:
        return None
    return math.floor(n * 100.0 / d + 0.5)


def fmt_int(v):
    return f"{v:,}"


def gross_for(net, par):
    if net is None or par is None:
        return None
    return par + net


def clamp_net(n):
    return max(MIN_NET, min(MAX_NET, n))


def hole_count(course, wanted):
    if course is not None and course["holes"] == 9:
        return 9
    return 9 if wanted == 9 else 18


def new_round(rid, course, course_name, date_iso, tee, holes):
    n = hole_count(course, holes)
    typed = (course_name or "").strip()
    if course is not None:
        name = course["name"]
    elif typed:
        name = typed
    else:
        name = DEFAULT_ROUND_NAME
    info = course["holeInfo"] if course is not None else []
    pars = [info[i]["par"] if i < len(info) else None for i in range(n)]
    yards = [info[i]["yards"] if i < len(info) else None for i in range(n)]
    sis = [info[i]["si"] if i < len(info) else None for i in range(n)]
    return {
        "id": rid, "courseId": course["id"] if course else None, "courseName": name,
        "dateIso": date_iso, "teeName": tee["name"] if tee else "",
        "holes": n, "pars": pars, "yards": yards, "sis": sis,
        "rating": tee["rating"] if tee else None, "slope": tee["slope"] if tee else None,
        "scores": [{"hole": i + 1, "net": None, "putts": None, "stg": None, "fairway": "NA",
                    "gir": "AUTO", "penalties": 0, "bunker": False, "ud": None} for i in range(n)],
        "finished": False,
    }


def set_score(r, idx, score):
    r["scores"][idx] = dict(score, hole=idx + 1)
    return r


def sc(hole, net=None, putts=None, stg=None, fairway="NA", gir="AUTO", pen=0, bunker=False, ud=None):
    return {"hole": hole, "net": net, "putts": putts, "stg": stg, "fairway": fairway,
            "gir": gir, "penalties": pen, "bunker": bunker, "ud": ud}


def entered(s):
    return s["net"] is not None


def par_at(r, idx):
    return r["pars"][idx] if 0 <= idx < len(r["pars"]) else None


def holes_entered(r):
    return sum(1 for s in r["scores"] if entered(s))


def net_total(r):
    v = [s["net"] for s in r["scores"] if entered(s) and s["net"] is not None]
    return sum(v) if v else None


def gross_total(r):
    vals = [gross_for(s["net"], par_at(r, i)) for i, s in enumerate(r["scores"])]
    vals = [x for x in vals if x is not None]
    return sum(vals) if vals else None


def putts_total(r):
    v = [s["putts"] for s in r["scores"] if entered(s) and s["putts"] is not None]
    return sum(v) if v else None


def three_putt_count(r):
    return sum(1 for s in r["scores"] if entered(s) and s["putts"] is not None and s["putts"] >= 3)


def putts_holes(r):
    return sum(1 for s in r["scores"] if entered(s) and s["putts"] is not None)


def gir_auto(gross, putts, par):
    if gross is None or putts is None or par is None:
        return None
    return (gross - putts) <= (par - 2)


def gir_resolved(s, par):
    if s["gir"] == "YES":
        return True
    if s["gir"] == "NO":
        return False
    return gir_auto(gross_for(s["net"], par), s["putts"], par)


def gir_stats(r):
    att = made = 0
    for i, s in enumerate(r["scores"]):
        if not entered(s):
            continue
        g = gir_resolved(s, par_at(r, i))
        if g is not None:
            att += 1
            if g:
                made += 1
    return {"attempts": att, "made": made, "pct": pct(made, att)}


def fairway_stats(r):
    att = hits = 0
    for i, s in enumerate(r["scores"]):
        if entered(s) and par_at(r, i) != 3 and s["fairway"] != "NA":
            att += 1
            if s["fairway"] == "CENTER":
                hits += 1
    return {"attempts": att, "hits": hits, "pct": pct(hits, att)}


def updown_stats(r):
    att = made = 0
    for s in r["scores"]:
        if entered(s) and s["ud"] is not None:
            att += 1
            if s["ud"]:
                made += 1
    return {"attempts": att, "made": made, "pct": pct(made, att)}


def stg_stats(r):
    lst = [s["stg"] for s in r["scores"] if entered(s) and s["stg"] is not None]
    n = len(lst)
    if n == 0:
        return {"count": 0, "avg": None, "p1": None, "p2": None, "p3": None, "p4plus": None}
    return {
        "count": n, "avg": sum(lst) / n,
        "p1": pct(sum(1 for x in lst if x <= 1), n),
        "p2": pct(sum(1 for x in lst if x == 2), n),
        "p3": pct(sum(1 for x in lst if x == 3), n),
        "p4plus": pct(sum(1 for x in lst if x >= 4), n),
    }


def par_breakdown(r):
    out = []
    for p in (3, 4, 5):
        count = net_sum = gatt = gmade = 0
        for i, s in enumerate(r["scores"]):
            if entered(s) and par_at(r, i) == p:
                count += 1
                net_sum += s["net"]
                g = gir_resolved(s, p)
                if g is not None:
                    gatt += 1
                    if g:
                        gmade += 1
        out.append({"par": p, "holes": count, "avgNet": (net_sum / count if count else None), "girPct": pct(gmade, gatt)})
    return out


def late_stats(r):
    lst = [s["net"] for s in r["scores"] if entered(s) and s["stg"] is not None and s["stg"] >= LATE_GREEN_SHOTS]
    return {"count": len(lst), "avg": (sum(lst) / len(lst) if lst else None)}


def est_diff(gross, rating, slope):
    if gross is None or rating is None or slope is None or slope <= 0:
        return None
    return round1((gross - rating) * 113.0 / slope)


def round_diff(r):
    if r["holes"] != 18 or holes_entered(r) != 18:
        return None
    return est_diff(gross_total(r), r["rating"], r["slope"])


def subtotal(r, frm, to):
    par_sum = yd_sum = net_sum = gross_sum = putts_sum = 0
    par_any = yd_any = net_any = gross_any = putts_any = False
    for h in range(frm, to + 1):
        idx = h - 1
        if idx < 0 or idx >= r["holes"]:
            continue
        p = par_at(r, idx)
        if p is not None:
            par_sum += p
            par_any = True
        y = r["yards"][idx] if idx < len(r["yards"]) else None
        if y is not None:
            yd_sum += y
            yd_any = True
        if idx >= len(r["scores"]):
            continue
        s = r["scores"][idx]
        if entered(s):
            net_sum += s["net"]
            net_any = True
            g = gross_for(s["net"], p)
            if g is not None:
                gross_sum += g
                gross_any = True
            if s["putts"] is not None:
                putts_sum += s["putts"]
                putts_any = True
    return {
        "par": par_sum if par_any else None, "yards": yd_sum if yd_any else None,
        "net": net_sum if net_any else None, "gross": gross_sum if gross_any else None,
        "putts": putts_sum if putts_any else None,
    }


def stats_rounds(rounds):
    return [r for r in rounds if holes_entered(r) > 0]


def normalized_net(r):
    n = net_total(r)
    if n is None or holes_entered(r) <= 0:
        return None
    return n * 18.0 / holes_entered(r)


def best_round(rounds):
    c = [r for r in stats_rounds(rounds) if net_total(r) is not None]
    if not c:
        return None
    return min(c, key=lambda r: normalized_net(r))


def combined_round(rounds):
    pars, scores = [], []
    for r in stats_rounds(rounds):
        for i in range(r["holes"]):
            pars.append(par_at(r, i))
            s = dict(r["scores"][i]) if i < len(r["scores"]) else sc(i + 1)
            s["hole"] = len(scores) + 1
            scores.append(s)
    return {"id": "combined", "courseId": None, "courseName": "", "dateIso": "", "teeName": "",
            "holes": len(scores), "pars": pars, "yards": [], "sis": [], "rating": None, "slope": None,
            "scores": scores, "finished": False}


def overall_stats(rounds):
    sr = stats_rounds(rounds)
    c = combined_round(rounds)
    nets = [net_total(r) for r in sr if net_total(r) is not None]
    grosses = [gross_total(r) for r in sr if gross_total(r) is not None]
    putts_list = [putts_total(r) for r in sr if putts_total(r) is not None]
    best = best_round(rounds)
    diffs = [round_diff(r) for r in sr if round_diff(r) is not None]
    return {
        "rounds": len(sr),
        "avgNet": sum(nets) / len(nets) if nets else None,
        "avgGross": sum(grosses) / len(grosses) if grosses else None,
        "avgPutts": sum(putts_list) / len(putts_list) if putts_list else None,
        "threePuttsPerRound": (sum(three_putt_count(r) for r in sr) / len(sr)) if sr else None,
        "threePuttPct": pct(three_putt_count(c), putts_holes(c)),
        "gir": gir_stats(c), "fairway": fairway_stats(c), "upDown": updown_stats(c),
        "stg": stg_stats(c), "parStats": par_breakdown(c), "late": late_stats(c),
        "bestNet": net_total(best) if best else None,
        "latestDiff": diffs[0] if diffs else None,
        "bestDiff": min(diffs) if diffs else None,
    }


def trend_points(rounds, limit=10):
    pts = []
    for r in reversed(rounds):
        n = net_total(r)
        if n is not None:
            pts.append({"roundId": r["id"], "dateIso": r["dateIso"], "net": n})
    return pts[-limit:] if len(pts) > limit else pts


def search_courses(courses, query, region):
    q = query.strip().lower()
    out = []
    for c in courses:
        region_ok = (not region) or region == REGION_ALL or c["region"] == region
        q_ok = (not q) or q in c["name"].lower() or q in c["city"].lower() or q in c["region"].lower()
        if region_ok and q_ok:
            out.append(c)
    return out


def order_picker(courses, query, region, recents, favorites):
    found = search_courses(courses, query, region)
    by_id = {c["id"]: c for c in found}
    out, used = [], set()
    for rid in list(recents) + list(favorites):
        if rid in by_id and rid not in used:
            used.add(rid)
            out.append(by_id[rid])
    for c in found:
        if c["id"] not in used:
            used.add(c["id"])
            out.append(c)
    return out


def merge_courses(seeded, custom):
    m = {c["id"]: c for c in custom}
    out = []
    for s in seeded:
        if s["id"] in m:
            out.append(dict(m[s["id"]], custom=True))
        else:
            out.append(s)
    seeded_ids = {s["id"] for s in seeded}
    for c in custom:
        if c["id"] not in seeded_ids:
            out.append(dict(c, custom=True))
    return out


def push_recent(recents, cid, limit=8):
    return ([cid] + [x for x in recents if x != cid])[:limit]


def toggle_favorite(favs, cid):
    return [x for x in favs if x != cid] if cid in favs else [cid] + favs


def share_text(r, lang):
    ko = lang == "KO"
    holes_word = f"{r['holes']}홀" if ko else f"{r['holes']} holes"
    tee_part = f"{r['teeName']}, " if r["teeName"] else ""
    sb = f"⛳ {r['courseName']} · {r['dateIso']} ({tee_part}{holes_word})\n"
    parts = [("넷 " if ko else "Net ") + disp_to_par(net_total(r))]
    if gross_total(r) is not None:
        parts.append(("그로스 " if ko else "Gross ") + str(gross_total(r)))
    if putts_total(r) is not None:
        parts.append(("퍼트 " if ko else "Putts ") + str(putts_total(r)))
    sb += " · ".join(parts) + "\n"
    g, fw = gir_stats(r), fairway_stats(r)
    l3 = []
    if g["pct"] is not None:
        l3.append(f"GIR {g['pct']}%")
    if fw["pct"] is not None:
        l3.append(("페어웨이 " if ko else "Fairways ") + f"{fw['pct']}%")
    if putts_holes(r) > 0:
        l3.append(("3퍼트 " if ko else "3-putts ") + str(three_putt_count(r)))
    if l3:
        sb += " · ".join(l3) + "\n"

    def nine(label, frm, to):
        nonlocal sb
        if frm > r["holes"]:
            return
        sub = subtotal(r, frm, to)
        head = []
        if sub["par"] is not None:
            head.append(("파 " if ko else "Par ") + str(sub["par"]))
        tail = []
        if sub["net"] is not None:
            tail.append(("넷 " if ko else "Net ") + disp_to_par(sub["net"]))
        if sub["gross"] is not None:
            tail.append(("그로스 " if ko else "Gross ") + str(sub["gross"]))
        if sub["putts"] is not None:
            tail.append(f"{sub['putts']}퍼트" if ko else f"{sub['putts']} putts")
        head_str = f" ({', '.join(head)})" if head else ""
        sb += "\n" + label + head_str
        if tail:
            sb += ": " + " · ".join(tail)
        sb += "\n"
        cells = []
        for h in range(frm, to + 1):
            idx = h - 1
            if idx >= r["holes"]:
                break
            s = r["scores"][idx] if idx < len(r["scores"]) else None
            if s is None or not entered(s):
                cells.append(f"{h} -")
            else:
                gr = gross_for(s["net"], par_at(r, idx))
                cells.append(f"{h} {disp_to_par(s['net'])} ({gr})" if gr is not None else f"{h} {disp_to_par(s['net'])}")
        sb += " · ".join(cells) + "\n"

    nine("전반 9" if ko else "Front 9", 1, 9)
    if r["holes"] > 9:
        nine("후반 9" if ko else "Back 9", 10, 18)
    sb += "\n"
    sb += "StrokeTally — 골프 스코어카드·통계" if ko else "StrokeTally — Golf Scorecard & Stats"
    return sb


def stats_share_text(rounds, lang):
    ko = lang == "KO"
    st = overall_stats(rounds)
    sb = "📊 StrokeTally — " + ("통계" if ko else "Stats") + f" ({st['rounds']}" + ("라운드)" if ko else " rounds)") + "\n"
    l1 = [("평균 넷 " if ko else "Avg Net ") + disp_signed1(st["avgNet"])]
    if st["avgGross"] is not None:
        l1.append(("평균 그로스 " if ko else "Avg Gross ") + fmt1(st["avgGross"]))
    if st["bestNet"] is not None:
        l1.append(("베스트 " if ko else "Best ") + disp_to_par(st["bestNet"]))
    sb += " · ".join(l1) + "\n"
    l2 = []
    if st["avgPutts"] is not None:
        l2.append(("퍼트/라운드 " if ko else "Putts/round ") + fmt1(st["avgPutts"]))
    if st["threePuttsPerRound"] is not None:
        pct_part = ""
        if st["threePuttPct"] is not None:
            pct_part = f" (퍼트 홀의 {st['threePuttPct']}%)" if ko else f" ({st['threePuttPct']}% of putt holes)"
        l2.append(("3퍼트 " if ko else "3-putts ") + fmt1(st["threePuttsPerRound"]) + ("/라운드" if ko else "/round") + pct_part)
    if l2:
        sb += " · ".join(l2) + "\n"
    l3 = []
    if st["gir"]["pct"] is not None:
        l3.append(f"GIR {st['gir']['pct']}%")
    if st["fairway"]["pct"] is not None:
        l3.append(("페어웨이 " if ko else "Fairways ") + f"{st['fairway']['pct']}%")
    if st["upDown"]["pct"] is not None:
        l3.append(("업앤다운 " if ko else "Up & Down ") + f"{st['upDown']['pct']}%")
    if l3:
        sb += " · ".join(l3) + "\n"
    s = st["stg"]
    if s["count"] > 0:
        avg = fmt1(s["avg"] or 0.0)
        if ko:
            sb += f"그린 도달 평균 {avg}타 · 1타: {s['p1']}% · 2타: {s['p2']}% · 3타: {s['p3']}% · 4타+: {s['p4plus']}%\n"
        else:
            sb += f"Shots to Green avg {avg} · 1: {s['p1']}% · 2: {s['p2']}% · 3: {s['p3']}% · 4+: {s['p4plus']}%\n"
    par_parts = [(("파" if ko else "Par ") + str(p["par"]) + (" " if ko else " ")) + disp_signed1(p["avgNet"])
                 for p in st["parStats"] if p["holes"] > 0]
    if par_parts:
        sb += " · ".join(par_parts) + (" (평균 파 대비)\n" if ko else " (avg to par)\n")
    if st["latestDiff"] is not None:
        sb += ("예상 디퍼런셜 (비공식): " if ko else "Estimated differential (unofficial): ") + fmt1(st["latestDiff"]) + "\n"
    sb += "\n"
    sb += "StrokeTally — 골프 스코어카드·통계" if ko else "StrokeTally — Golf Scorecard & Stats"
    return sb


def main():
    db = json.load(open(COURSES_JSON, encoding="utf-8"))
    courses = db["courses"]
    by_id = {c["id"]: c for c in courses}

    # ── Course DB integrity ─────────────────────────────────────────────────
    check("db count >= 106", len(courses) >= 106, str(len(courses)))
    check("db unique ids", len(by_id) == len(courses))
    regions = ["LA", "Orange County", "Inland Empire", "San Diego", "Palm Springs",
               "Central Coast", "Monterey", "Bay Area", "Sacramento", "Ventura"]
    eq("db regions list", db["regions"], regions)
    check("db every region populated", all(any(c["region"] == r for c in courses) for r in regions))
    check("db valid holes", all(c["holes"] in (9, 18) for c in courses))
    check("db valid par", all(c["par"] is None or 27 <= c["par"] <= 80 for c in courses))
    check("db has no Twoo typo", all("twoo" not in c["name"].lower() for c in courses))
    check("db MacKenzie spelling", any(c["name"] == "Alister MacKenzie Golf Course" for c in courses)
          and not any("Mackenzie" in c["name"] for c in courses))
    buen = next((c for c in courses if c["name"].startswith("Buenaventura")), None)
    check("db Buenaventura exists in Ventura region", buen is not None and buen["region"] == "Ventura", str(buen and buen["region"]))
    tp_n = next((c for c in courses if c["name"] == "Torrey Pines Golf Course — North"), None)
    tp_s = next((c for c in courses if c["name"] == "Torrey Pines Golf Course — South"), None)
    check("db Torrey Pines North & South (San Diego, par 72)", tp_n is not None and tp_s is not None
          and tp_n["region"] == "San Diego" and tp_s["region"] == "San Diego" and tp_n["par"] == 72 and tp_s["par"] == 72)
    hansen = next((c for c in courses if c["name"] == "Hansen Dam Golf Course"), None)
    check("db Hansen Dam", hansen is not None and hansen["region"] == "LA" and hansen["city"] == "Pacoima")
    check("db Twin Oaks exists", any(c["name"] == "Twin Oaks Golf Course" for c in courses))

    rancho = by_id.get("rancho-park-golf-course")
    check("db Rancho Park exists", rancho is not None)
    eq("rancho par 71", rancho["par"], 71)
    eq("rancho region LA", rancho["region"], "LA")
    tees = [(t["name"], t["yards"], t["rating"], t["slope"]) for t in rancho["tees"]]
    eq("rancho tees", tees, [("Black", 6839, 72.8, 130), ("Blue", 6419, 70.9, 125),
                              ("White", 6036, 69.1, 121), ("Yellow", 5644, 67.1, 116)])
    eq("rancho holeInfo 18", len(rancho["holeInfo"]), 18)
    eq("rancho pars sum 71", sum(h["par"] for h in rancho["holeInfo"]), 71)
    eq("rancho yards sum 6036", sum(h["yards"] for h in rancho["holeInfo"]), 6036)
    eq("rancho hole1", (rancho["holeInfo"][0]["par"], rancho["holeInfo"][0]["yards"], rancho["holeInfo"][0]["si"]), (4, 344, 7))
    eq("rancho hole18", (rancho["holeInfo"][17]["par"], rancho["holeInfo"][17]["yards"]), (5, 452))
    front_yds = sum(h["yards"] for h in rancho["holeInfo"][:9])
    back_yds = sum(h["yards"] for h in rancho["holeInfo"][9:])
    eq("rancho front 9 yards 2944", front_yds, 2944)
    eq("rancho back 9 yards 3092", back_yds, 3092)

    att = db["attribution"]
    check("attribution OSM ODbL OpenGolfAPI", "OpenStreetMap contributors (ODbL 1.0)" in att and "OpenGolfAPI" in att, att)
    check("iOS courses.json identical", open(COURSES_JSON, "rb").read() == open(IOS_COURSES, "rb").read())

    # isPartial helper mirror
    def is_partial(c):
        return (len(c["holeInfo"]) == 0) or not any(
            t["yards"] is not None and t["rating"] is not None and t["slope"] is not None for t in c["tees"])

    check("only Rancho Park is complete; others partial", (not is_partial(rancho))
          and all(is_partial(c) for c in courses if c["id"] != "rancho-park-golf-course"))

    # ── Round math fixture (same as Kotlin Harness.kt) ──────────────────────
    white = rancho["tees"][2]
    r = new_round("r1", rancho, "Ignored", "2026-12-31", white, 18)
    eq("newRound name uses course", r["courseName"], "Rancho Park Golf Course")
    eq("newRound tee name", r["teeName"], "White")
    check("newRound rating/slope", r["rating"] == 69.1 and r["slope"] == 121)
    check("newRound pars/yards/sis sizes", len(r["pars"]) == 18 and len(r["yards"]) == 18 and len(r["sis"]) == 18)
    check("newRound si1=7, si2=None", r["sis"][0] == 7 and r["sis"][1] is None)
    check("newRound blank scores", all(s["net"] is None and s["putts"] is None and s["fairway"] == "NA" for s in r["scores"]))
    check("newRound finished false", r["finished"] is False)

    r9 = new_round("r9", rancho, "", "2026-12-31", white, 9)
    check("9-hole round", r9["holes"] == 9 and len(r9["pars"]) == 9 and r9["yards"][8] == 366)
    nine_course = {"id": "nine", "name": "Nine GC", "city": "", "region": "LA", "holes": 9, "par": 33,
                   "tees": [], "holeInfo": [], "custom": False}
    eq("holeCount nine template", hole_count(nine_course, 18), 9)
    rno = new_round("rn", None, "  My Park ", "2026-12-31", None, 9)
    eq("no-course name trimmed", rno["courseName"], "My Park")
    check("no-course pars null", all(p is None for p in rno["pars"]) and len(rno["pars"]) == 9)
    check("no-course courseId null", rno["courseId"] is None)
    eq("no-course blank name fallback", new_round("rb", None, "   ", "2026-12-31", None, 9)["courseName"], "Golf Round")
    check("no-course tee empty", rno["teeName"] == "" and rno["rating"] is None and rno["slope"] is None)

    fixture = [
        sc(1, 1, 2, 3, "LEFT", bunker=True, ud=False), sc(2, 0, 2, 2, "CENTER", ud=True), sc(3, 0, 2, 1),
        sc(4, -1, 2, 2, "CENTER"), sc(5, 2, 3, 4, "RIGHT"), sc(6, 1, 2, 3, "NA", "NO", ud=False),
        sc(7, 0, 1, 2, "CENTER"), sc(8, 1, 2, 1, "NA", "YES", ud=True), sc(9, 0, 2, 2, "LEFT"),
        sc(10, 0, 2, 2, "CENTER", ud=True), sc(11, 1, 2, 3, "LEFT"), sc(12, 0, 2, 1),
        sc(13, 2, 3, 4, "RIGHT", pen=1, bunker=True), sc(14, 0, 2, 2, "CENTER"), sc(15, 1, 2, 3, "CENTER"),
        sc(16, 1, 2, 2), sc(17, 1, 3, 3, "LEFT"), sc(18, 2, 2, 4, "RIGHT"),
    ]
    for i, s in enumerate(fixture):
        set_score(r, i, s)

    eq("holesEntered 18", holes_entered(r), 18)
    eq("netTotal +12", net_total(r), 12)
    eq("grossTotal 83", gross_total(r), 83)
    eq("puttsTotal 38", putts_total(r), 38)
    eq("threePuttCount 3", three_putt_count(r), 3)
    eq("puttsHoles 18", putts_holes(r), 18)
    eq("threePuttRate 17", pct(three_putt_count(r), putts_holes(r)), 17)

    # Formatting
    eq("dispToPar null", disp_to_par(None), "—")
    eq("dispToPar 0", disp_to_par(0), "E")
    eq("dispToPar +3", disp_to_par(3), "+3")
    eq("dispToPar -1", disp_to_par(-1), "-1")
    eq("fmt1 77.06", fmt1(77.06), "77.1")
    eq("fmt1 -0.0", fmt1(-0.0), "0.0")
    eq("disp1 2.4444", disp1(2.4444), "2.4")
    eq("dispSigned1 0", disp_signed1(0.0), "E")
    eq("dispSigned1 5.24", disp_signed1(5.24), "+5.2")
    eq("dispSigned1 -1.25", disp_signed1(-1.25), "-1.3")
    near("round1 12.95", round1(12.95), 13.0)
    near("round1 -1.25", round1(-1.25), -1.3)
    eq("fmtInt 2944", fmt_int(2944), "2,944")
    eq("pct 1/3", pct(1, 3), 33)
    eq("pct 2/3", pct(2, 3), 67)
    check("pct 0/0 null", pct(0, 0) is None)
    eq("grossFor 4+0", gross_for(0, 4), 4)
    eq("grossFor -1,5", gross_for(-1, 5), 4)
    check("grossFor null par", gross_for(1, None) is None)
    eq("clampNet low", clamp_net(-99), MIN_NET)
    eq("clampNet high", clamp_net(99), MAX_NET)

    # GIR
    check("girAuto true", gir_auto(4, 2, 4) is True)
    check("girAuto false", gir_auto(5, 2, 4) is False)
    check("girAuto par3 true", gir_auto(2, 1, 3) is True)
    check("girAuto par3 3g1p false", gir_auto(3, 1, 3) is False)
    check("girAuto par3 false", gir_auto(4, 2, 3) is False)
    check("girAuto par5 true", gir_auto(5, 2, 5) is True)
    check("girAuto missing putts", gir_auto(4, None, 4) is None)
    check("girAuto missing par", gir_auto(4, 2, None) is None)
    check("girResolved NO override", gir_resolved(sc(8, 0, 1, 1, gir="NO"), 3) is False)
    check("girResolved YES override", gir_resolved(sc(8, 2, 3, 1, gir="YES"), 3) is True)

    g = gir_stats(r)
    check("gir 18/9/50", g["attempts"] == 18 and g["made"] == 9 and g["pct"] == 50, str(g))
    fw = fairway_stats(r)
    check("fairway 13/6/46", fw["attempts"] == 13 and fw["hits"] == 6 and fw["pct"] == 46, str(fw))
    ud = updown_stats(r)
    check("updown 5/3/60", ud["attempts"] == 5 and ud["made"] == 3 and ud["pct"] == 60, str(ud))

    stg = stg_stats(r)
    check("stg count 18", stg["count"] == 18)
    near("stg avg 44/18", stg["avg"], 44.0 / 18.0)
    check("stg buckets", (stg["p1"], stg["p2"], stg["p3"], stg["p4plus"]) == (17, 39, 28, 17), str(stg))

    pb = par_breakdown(r)
    check("par3 4 holes avg 0.5 gir 75", pb[0]["holes"] == 4 and abs(pb[0]["avgNet"] - 0.5) < 1e-9 and pb[0]["girPct"] == 75, str(pb[0]))
    check("par4 11 holes", pb[1]["holes"] == 11 and abs(pb[1]["avgNet"] - 8.0 / 11.0) < 1e-9 and pb[1]["girPct"] == 36, str(pb[1]))
    check("par5 3 holes", pb[2]["holes"] == 3 and abs(pb[2]["avgNet"] - 2.0 / 3.0) < 1e-9 and pb[2]["girPct"] == 67, str(pb[2]))

    late = late_stats(r)
    check("late 8 holes avg 11/8", late["count"] == 8 and abs(late["avg"] - 11.0 / 8.0) < 1e-9, str(late))

    near("est diff 83/69.1/121", est_diff(83, 69.1, 121), 13.0)
    near("est diff 72/72/113", est_diff(72, 72.0, 113), 0.0)
    check("est diff null slope", est_diff(83, 69.1, 0) is None)
    check("est diff null rating", est_diff(83, None, 121) is None)
    near("roundDiff complete", round_diff(r), 13.0)
    partial = json.loads(json.dumps(r))
    partial["scores"][17] = sc(18)
    check("roundDiff partial null", round_diff(partial) is None)
    r9_full = new_round("r9f", rancho, "", "2026-12-31", white, 9)
    for i in range(9):
        set_score(r9_full, i, sc(i + 1, 0, 2))
    check("roundDiff 9-hole null", round_diff(r9_full) is None)
    check("roundDiff no rating null", round_diff(new_round("r2", None, "X", "2026-12-31", None, 9)) is None)
    check("roundDiff incomplete null", round_diff(new_round("r3", rancho, "", "2026-12-31", white, 18)) is None)

    sf = subtotal(r, 1, 9)
    check("front subtotal", sf == {"par": 35, "yards": 2944, "net": 4, "gross": 39, "putts": 18}, str(sf))
    sb = subtotal(r, 10, 18)
    check("back subtotal", sb == {"par": 36, "yards": 3092, "net": 8, "gross": 44, "putts": 20}, str(sb))
    blank_r = new_round("b", rancho, "", "2026-12-31", white, 18)
    bsf = subtotal(blank_r, 1, 9)
    check("blank subtotal net/gross/putts null, par stays", bsf["net"] is None and bsf["gross"] is None and bsf["putts"] is None and bsf["par"] == 35 and bsf["yards"] == 2944)

    nopar = new_round("rn2", None, "My Park", "2026-12-31", None, 9)
    set_score(nopar, 0, sc(1, 1, 2))
    check("no-course gross null", gross_total(nopar) is None)
    eq("no-course net 1", net_total(nopar), 1)
    check("no-course front par null", subtotal(nopar, 1, 9)["par"] is None and subtotal(nopar, 1, 9)["gross"] is None)

    # ── Aggregates ──────────────────────────────────────────────────────────
    rb = new_round("rB", rancho, "", "2027-01-02", white, 9)
    b_scores = [sc(1, 0, 2, 2, "CENTER"), sc(2, 1, 2, 3, "LEFT"), sc(3, 0, 2, 1), sc(4, -1, 1, 1, gir="YES"),
                sc(5, 1, 2, 2, "CENTER"), sc(6, 1, 3, 3), sc(7, 0, 2, 2, "CENTER"), sc(8, 0, 2, 1), sc(9, 0, 2, 2, "RIGHT")]
    for i, s in enumerate(b_scores):
        set_score(rb, i, s)
    eq("rB net +2", net_total(rb), 2)
    eq("rB gross 37", gross_total(rb), 37)
    eq("rB putts 18", putts_total(rb), 18)
    check("rB diff null 9-hole", round_diff(rb) is None)
    rounds = [rb, r]  # newest first
    eq("bestRound rB (normalized)", best_round(rounds)["id"], "rB")
    st = overall_stats(rounds)
    eq("overall rounds 2", st["rounds"], 2)
    near("avgNet 7", st["avgNet"], 7.0)
    near("avgGross 60", st["avgGross"], 60.0)
    near("avgPutts 28", st["avgPutts"], 28.0)
    near("avg3putts 2", st["threePuttsPerRound"], 2.0)
    eq("threePuttPct 15", st["threePuttPct"], 15)
    eq("bestNet 2", st["bestNet"], 2)
    eq("stg count 27", st["stg"]["count"], 27)
    eq("late count 10", st["late"]["count"], 10)
    near("latestDiff 13", st["latestDiff"], 13.0)
    near("bestDiff 13", st["bestDiff"], 13.0)
    eq("gir pct overall", st["gir"]["pct"], pct(st["gir"]["made"], st["gir"]["attempts"]))

    blank = new_round("rZ", rancho, "", "2026-12-30", white, 18)
    check("statsRounds excludes blank", stats_rounds([blank]) == [])
    es = overall_stats([])
    check("overallStats empty safe", es["rounds"] == 0 and es["avgNet"] is None and best_round([]) is None)

    tp = trend_points(rounds, 10)
    check("trend oldest first", len(tp) == 2 and tp[0]["roundId"] == "r1" and tp[1]["roundId"] == "rB" and tp[0]["net"] == 12 and tp[1]["net"] == 2)
    check("trend limit 1", len(trend_points(rounds, 1)) == 1 and trend_points(rounds, 1)[0]["roundId"] == "rB")

    # ── Course helpers ──────────────────────────────────────────────────────
    src = [dict(c, custom=False) for c in [rancho, tp_n, hansen, next(c for c in courses if c["name"] == "Alister MacKenzie Golf Course")]]
    eq("search all", len(search_courses(src, "", "All")), 4)
    eq("search region LA", {c["id"] for c in search_courses(src, "", "LA")}, {"rancho-park-golf-course", "hansen-dam-golf-course"})
    eq("search query torrey", search_courses(src, "torrey", "All")[0]["id"], tp_n["id"])
    eq("search city pacoima", search_courses(src, "pacoima", "All")[0]["id"], "hansen-dam-golf-course")
    eq("search query sacramento", search_courses(src, "sacramento", "All")[0]["name"], "Alister MacKenzie Golf Course")
    check("search query+region miss", search_courses(src, "torrey", "LA") == [])
    ordered = order_picker(src, "", "All", recents=["hansen-dam-golf-course"], favorites=["torrey-pines-golf-course-north", "hansen-dam-golf-course"])
    eq("orderPicker order", [c["id"] for c in ordered][:3], ["hansen-dam-golf-course", "torrey-pines-golf-course-north", "rancho-park-golf-course"])
    custom = [
        {"id": "rancho-park-golf-course", "name": "Rancho Park GC (edited)", "city": "Los Angeles", "region": "LA",
         "holes": 18, "par": 70, "tees": [], "holeInfo": [], "custom": True},
        {"id": "my-course", "name": "My Course", "city": "Somewhere", "region": "Ventura", "holes": 9, "par": 36,
         "tees": [], "holeInfo": [], "custom": True},
    ]
    merged = merge_courses(src, custom)
    check("mergeCourses override+append", len(merged) == 5 and merged[0]["name"] == "Rancho Park GC (edited)" and merged[0]["custom"] is True
          and merged[-1]["id"] == "my-course" and merged[-1]["custom"] is True and merged[1]["custom"] is False)
    eq("pushRecent add", push_recent(["a", "b"], "c"), ["c", "a", "b"])
    eq("pushRecent dedupe", push_recent(["a", "b"], "b"), ["b", "a"])
    eq("pushRecent limit", push_recent([f"c{i}" for i in range(1, 13)], "new", 8), ["new"] + [f"c{i}" for i in range(1, 8)])
    eq("toggleFavorite add", toggle_favorite(["a"], "b"), ["b", "a"])
    eq("toggleFavorite remove", toggle_favorite(["a", "b"], "a"), ["b"])

    # ── Share text exact ────────────────────────────────────────────────────
    expected_en = (
        "⛳ Rancho Park Golf Course · 2026-12-31 (White, 18 holes)\n"
        "Net +12 · Gross 83 · Putts 38\n"
        "GIR 50% · Fairways 46% · 3-putts 3\n"
        "\nFront 9 (Par 35): Net +4 · Gross 39 · 18 putts\n"
        "1 +1 (5) · 2 E (4) · 3 E (3) · 4 -1 (4) · 5 +2 (6) · 6 +1 (5) · 7 E (4) · 8 +1 (4) · 9 E (4)\n"
        "\nBack 9 (Par 36): Net +8 · Gross 44 · 20 putts\n"
        "10 E (4) · 11 +1 (5) · 12 E (3) · 13 +2 (6) · 14 E (4) · 15 +1 (5) · 16 +1 (4) · 17 +1 (6) · 18 +2 (7)\n"
        "\nStrokeTally — Golf Scorecard & Stats"
    )
    eq("shareText EN exact", share_text(r, "EN"), expected_en)
    ko = share_text(r, "KO")
    check("shareText KO header", ko.startswith("⛳ Rancho Park Golf Course · 2026-12-31 (White, 18홀)\n넷 +12 · 그로스 83 · 퍼트 38\n"), ko[:80])
    check("shareText KO line3", "GIR 50% · 페어웨이 46% · 3퍼트 3\n" in ko)
    check("shareText KO front", "\n전반 9 (파 35): 넷 +4 · 그로스 39 · 18퍼트\n" in ko)
    check("shareText KO footer", ko.endswith("StrokeTally — 골프 스코어카드·통계"))

    sp = share_text(nopar, "EN")
    check("shareText partial header", sp.startswith("⛳ My Park · 2026-12-31 (9 holes)\nNet +1 · Putts 2\n3-putts 0\n"), sp[:80])
    check("shareText partial front", "\nFront 9: Net +1 · 2 putts\n1 +1 · 2 -" in sp)
    check("shareText partial no back", "Back 9" not in sp)
    check("shareText partial KO", "\n전반 9: 넷 +1 · 2퍼트\n1 +1 · 2 -" in share_text(nopar, "KO"))

    se = stats_share_text(rounds, "EN")
    check("statsShare EN title", se.startswith("📊 StrokeTally — Stats (2 rounds)\n"), se[:60])
    check("statsShare EN avg", "Avg Net +7.0 · Avg Gross 60.0 · Best +2\n" in se, se)
    check("statsShare EN putts", "Putts/round 28.0 · 3-putts 2.0/round (15% of putt holes)\n" in se, se)
    check("statsShare EN stg", "Shots to Green avg 2.3 · 1: 22% · 2: 41% · 3: 26% · 4+: 11%\n" in se, se)
    check("statsShare EN diff", "Estimated differential (unofficial): 13.0\n" in se, se)
    check("statsShare EN footer", se.endswith("StrokeTally — Golf Scorecard & Stats"))
    sk = stats_share_text(rounds, "KO")
    check("statsShare KO title", sk.startswith("📊 StrokeTally — 통계 (2라운드)\n"), sk[:60])
    check("statsShare KO footer", sk.endswith("StrokeTally — 골프 스코어카드·통계"))

    # ── Strings parity ──────────────────────────────────────────────────────
    en_root = ET.parse(STR_EN).getroot()
    ko_root = ET.parse(STR_KO).getroot()
    en = {e.attrib["name"]: e.text or "" for e in en_root.findall("string")}
    ko_d = {e.attrib["name"]: e.text or "" for e in ko_root.findall("string")}
    eq("EN/KO same key set", set(en.keys()), set(ko_d.keys()))
    eq("EN key count", len(en), len(ko_d))
    check("no empty EN strings", all(v.strip() != "" for v in en.values()))
    check("no empty KO strings", all(v.strip() != "" for v in ko_d.values()))
    ph = re.compile(r"%(\d+)\$[sd]")
    bad_ph = [k for k in en if sorted(ph.findall(en[k])) != sorted(ph.findall(ko_d[k]))]
    check("placeholder parity EN/KO", not bad_ph, str(bad_ph))
    eq("app_name EN", en["app_name"], "StrokeTally")
    eq("app_name KO", ko_d["app_name"], "StrokeTally")
    eq("app_tagline EN", en["app_tagline"], "Golf Scorecard & Stats")
    eq("app_tagline KO", ko_d["app_tagline"], "골프 스코어카드·통계")
    eq("KO shots-to-green spacing fixed", ko_d["shots_to_green_label"], "그린 도달 타수 (선택)")
    check("no bad Korean spacing", all("타수(선택)" not in v for v in ko_d.values()))
    check("KO has Korean text", sum(1 for k in ko_d if re.search(r"[가-힣]", ko_d[k])) > 100)
    check("no ParTally leftover in strings", all("ParTally" not in v for v in list(en.values()) + list(ko_d.values())))
    check("attribution string ODbL", "ODbL 1.0" in en["attribution"] and "OpenGolfAPI" in en["attribution"])

    # Swift Strings.swift value parity
    sw = open(SWIFT_STRINGS, encoding="utf-8").read()
    en_block, _, ko_block = sw.partition("static let ko")

    def parse_swift_dict(block):
        out = {}
        for m in re.finditer(r'^\s+"([a-z0-9_]+)": "((?:[^"\\]|\\.)*)",\s*$', block, flags=re.M):
            val = m.group(2).replace('\\"', '"').replace("\\\\", "\\")
            out[m.group(1)] = val
        return out

    s_en = parse_swift_dict(en_block)
    s_ko = parse_swift_dict(ko_block)
    eq("Swift EN keys == Android EN keys", set(s_en.keys()), set(en.keys()))
    eq("Swift KO keys == Android KO keys", set(s_ko.keys()), set(ko_d.keys()))

    def unescape_android(v):
        return v.replace("\\'", "'").replace('\\"', '"').replace("\\\\", "\\")

    mism_en = [k for k in en if s_en.get(k) != unescape_android(en[k])]
    mism_ko = [k for k in ko_d if s_ko.get(k) != unescape_android(ko_d[k])]
    check("Swift EN values == Android EN values", not mism_en, str(mism_en[:5]))
    check("Swift KO values == Android KO values", not mism_ko, str(mism_ko[:5]))

    # ── Kotlin / Swift Core API parity ──────────────────────────────────────
    kt = open(KOTLIN_CORE, encoding="utf-8").read()
    swc = open(SWIFT_CORE, encoding="utf-8").read()
    kt_funs = set(re.findall(r"\bfun\s+(\w+)\s*\(", kt))
    sw_funs = set(re.findall(r"\bfunc\s+(\w+)\s*\(", swc))
    check("Core function names match Kotlin<->Swift", kt_funs == sw_funs,
          f"kt-only={sorted(kt_funs - sw_funs)} swift-only={sorted(sw_funs - kt_funs)}")
    check("Core function count >= 60", len(kt_funs) >= 60, str(len(kt_funs)))
    for literal in ["StrokeTally — Golf Scorecard & Stats", "StrokeTally — 골프 스코어카드·통계", "⛳", "📊", "GIR ", "3-putts "]:
        check(f"Core.swift has literal {literal!r}", literal in swc)

    # Models parity: enum raw values + key field names
    for enum_line in ["case left = \"LEFT\"", "case center = \"CENTER\"", "case right = \"RIGHT\"", "case na = \"NA\"",
                      "case auto = \"AUTO\"", "case yes = \"YES\"", "case no = \"NO\"", "case en = \"EN\"", "case ko = \"KO\""]:
        check(f"Models.swift enum {enum_line}", enum_line in open(os.path.join(os.path.dirname(SWIFT_CORE), "Models.swift"), encoding="utf-8").read())

    print(f"Python logic tests: {tests} run, {len(failures)} failed")
    for f in failures:
        print("  FAIL", f)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
