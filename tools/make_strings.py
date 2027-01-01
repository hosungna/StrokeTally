#!/usr/bin/env python3
"""Single source of truth for StrokeTally's EN / 한국어 strings.

Generates:
  golfscorecard-repo/app/src/main/res/values/strings.xml      (English)
  golfscorecard-repo/app/src/main/res/values-ko/strings.xml   (Korean)
  golfscorecard-ios-repo/GolfScorecard/Strings.swift          (both dictionaries)

Both languages carry the exact same key set (1:1 parity, checked by logic_test.py / swift_syntax_check.py).

Run:  python3 golfscorecard-repo/tools/make_strings.py
"""
import os
from xml.sax.saxutils import escape

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(HERE)
WS = os.path.dirname(REPO)

# key: (English, 한국어)
STRINGS = {
    # ── Brand / chrome ────────────────────────────────────────────────────
    "app_name": ("StrokeTally", "StrokeTally"),
    "app_tagline": ("Golf Scorecard & Stats", "골프 스코어카드·통계"),
    "lang_ko": ("한국어", "한국어"),
    "lang_en": ("EN", "EN"),
    "sunlight": ("Sunlight", "햇빛 모드"),
    "tab_round": ("Round", "라운드"),
    "tab_history": ("History", "기록"),
    "tab_stats": ("Stats", "통계"),
    "cancel": ("Cancel", "취소"),
    "save": ("Save", "저장"),
    "delete": ("Delete", "삭제"),
    "share": ("Share", "공유"),
    "close": ("Close", "닫기"),
    "done": ("Done", "완료"),
    "back": ("Back", "뒤로"),

    # ── Round tab ─────────────────────────────────────────────────────────
    "round_in_progress": ("ROUND IN PROGRESS", "진행 중인 라운드"),
    "resume_round": ("Resume round →", "이어서 기록하기 →"),
    "round_card_meta": ("%1$s · %2$s · %3$d/%4$d done · Net total %5$s · Gross %6$s", "%1$s · %2$s · %3$d/%4$d홀 완료 · 넷 합계 %5$s · 그로스 %6$s"),
    "start_new_round": ("Start a new round", "새 라운드 시작"),
    "how_it_works": ("How it works", "사용법"),
    "how_1": ("① First tap the course template and search by course name — par and yardage for each hole fill in automatically.", "① 먼저 코스 템플릿을 눌러 코스 이름으로 검색해서 선택하세요 — 홀별 파·야디지가 자동으로 들어갑니다."),
    "how_2": ("② If your course is not there, tap 'Start without a course' and enter your net score each hole yourself (birdie -1, par 0, bogey +1).", "② 코스가 없으면 '코스 없이 시작'을 눌러 홀마다 넷 스코어(net score: 버디 -1, 파 0, 보기 +1)를 직접 입력하세요."),
    "how_3": ("③ For courses you play often, add and save them as a template below.", "③ 자주 가는 코스는 아래에서 템플릿으로 직접 추가해 저장할 수 있습니다."),
    "help_reopen": ("❔", "❔"),
    "course_template_optional": ("Course template (optional)", "코스 템플릿 (선택)"),
    "course_none_title": ("Start without a course — enter net score manually", "코스 없이 시작 — 넷 스코어 직접 입력"),
    "course_none_hint": ("No per-hole par to enter. Just record your net score vs par each hole.", "홀별 파는 입력하지 않아요. 홀마다 파 대비 넷 스코어만 기록하세요."),
    "course_name_label": ("Course name", "골프장 이름"),
    "course_name_placeholder": ("e.g. Rancho Park", "예: Rancho Park"),
    "date_label": ("Date", "날짜"),
    "tee_label": ("Tee", "티"),
    "tee_none": ("No tee", "티 없음"),
    "holes_label": ("Holes", "홀 수"),
    "holes_9": ("9 holes", "9홀"),
    "holes_18": ("18 holes", "18홀"),
    "holes_short": ("%1$d holes", "%1$d홀"),
    "start_round": ("Start Round ⛳", "라운드 시작 ⛳"),
    "course_templates": ("Course Templates", "코스 템플릿"),
    "add_template": ("+ Add template", "+ 템플릿 추가"),
    "templates_hint": ("Verify template info against the course's current scorecard. Tee ratings may differ.", "템플릿 정보는 골프장의 현재 스코어카드와 대조해 확인하세요. 임시 티는 다를 수 있어요."),
    "course_count": ("%1$d · course templates", "%1$d · 코스 템플릿"),
    "search_courses_placeholder": ("Search course name or city", "코스 이름·도시 검색"),
    "region_all": ("All", "전체"),
    "no_results": ("No courses match.", "일치하는 코스가 없습니다."),
    "ok": ("OK", "확인"),
    "picker_title": ("Choose a course", "코스 선택"),
    "start_without_course": ("Start without a course — enter net score manually", "코스 없이 시작 — 넷 스코어 직접 입력"),
    "recent_tag": ("Recently used", "최근 사용"),
    "fav_tag": ("Favorite", "즐겨찾기"),
    "custom_tag": ("Custom", "내 템플릿"),
    "partial_info": ("Partial info · editable", "일부 정보만 있음 · 수정 가능"),
    "edit_template": ("Edit template", "템플릿 수정"),
    "delete_template": ("Delete template", "템플릿 삭제"),
    "delete_template_confirm": ("Delete this template?", "이 템플릿을 삭제할까요?"),
    "delete_template_seeded_confirm": ("Remove your edits and restore the built-in course data?", "수정한 내용을 지우고 기본 코스 정보로 되돌릴까요?"),
    "new_template": ("New template", "새 템플릿"),
    "tpl_name": ("Course name", "코스 이름"),
    "tpl_city": ("City", "도시"),
    "tpl_region": ("Region", "지역"),
    "tpl_par": ("Par (total)", "파 (합계)"),
    "tpl_holes": ("Holes", "홀 수"),
    "tpl_tee_name": ("Tee name", "티 이름"),
    "tpl_yards": ("Yards", "거리 (yd)"),
    "tpl_rating": ("Rating", "레이팅"),
    "tpl_slope": ("Slope", "슬로프"),
    "tpl_tee_section": ("Primary tee (optional)", "대표 티 (선택)"),
    "tpl_name_required": ("Enter a course name.", "코스 이름을 입력하세요."),
    "tpl_invalid_number": ("Check the numbers (par, yards, rating, slope).", "숫자를 확인하세요 (파, 거리, 레이팅, 슬로프)."),
    "attribution": ("Course data © OpenStreetMap contributors (ODbL 1.0) via OpenGolfAPI", "코스 데이터 © OpenStreetMap contributors (ODbL 1.0) via OpenGolfAPI"),

    # ── Hole entry ────────────────────────────────────────────────────────
    "saved": ("✓ Saved", "✓ 저장됨"),
    "hole_word": ("Hole", "홀"),
    "hole_counter": ("%1$d/%2$d", "%1$d/%2$d"),
    "net_total": ("Net total", "넷 합계"),
    "gross_total": ("Gross", "그로스"),
    "putts_total": ("Putts", "퍼트"),
    "hole_n": ("Hole %1$d", "%1$d번 홀"),
    "par_word": ("Par", "파"),
    "yd_fmt": ("%1$d yd", "%1$d yd"),
    "si_fmt": ("SI %1$d", "핸디캡 인덱스 %1$d"),
    "net_score_vs_par": ("Net score (vs par)", "넷 스코어 (파 대비)"),
    "gross_readout": ("Gross %1$d", "그로스 %1$d"),
    "chip_eagle": ("Eagle -2", "이글 -2"),
    "chip_birdie": ("Birdie -1", "버디 -1"),
    "chip_par": ("Par E", "파 E"),
    "chip_bogey": ("Bogey +1", "보기 +1"),
    "chip_double": ("Double +2", "더블 +2"),
    "chip_triple": ("Triple+ +3", "트리플+ +3"),
    "chip_with_gross": ("%1$s (%2$d)", "%1$s (%2$d)"),
    "putts_label": ("Putts", "퍼트"),
    "shots_to_green_label": ("Shots to Green (optional)", "그린 도달 타수 (선택)"),
    "shots_to_green_hint": ("Which shot reached the green", "몇 번째 샷에 그린에 올랐는지"),
    "shots_6plus": ("6+", "6+"),
    "fairway_label": ("Fairway", "페어웨이"),
    "fw_left": ("← Left", "← 왼쪽"),
    "fw_center": ("◎ Center", "◎ 중앙"),
    "fw_right": ("Right →", "오른쪽 →"),
    "fw_na": ("N/A", "해당 없음"),
    "gir_label": ("GIR", "그린 적중 (GIR)"),
    "gir_auto": ("Auto", "자동"),
    "gir_yes": ("Yes", "예"),
    "gir_no": ("No", "아니오"),
    "extra_toggle": ("Extra", "추가 기록"),
    "penalties_label": ("Penalties", "벌타"),
    "bunker_label": ("Bunker", "벙커"),
    "updown_yes": ("Up & Down ✓", "업앤다운 ✓"),
    "updown_no": ("Up & Down ✗", "업앤다운 ✗"),
    "clear_hole": ("Clear hole", "지우기"),
    "hole_cleared": ("Hole cleared", "홀 기록을 지웠습니다"),
    "undo": ("Undo", "되돌리기"),
    "prev_hole": ("← Prev", "← 이전 홀"),
    "next_hole": ("Next →", "다음 홀 →"),
    "finish_round": ("Finish Round", "라운드 종료"),
    "finish_confirm_title": ("Finish this round?", "라운드를 종료할까요?"),
    "finish_confirm_summary": ("%1$d/%2$d holes entered · Net %3$s · Gross %4$s", "%1$d/%2$d홀 입력 · 넷 %3$s · 그로스 %4$s"),
    "finish_confirm_yes": ("Finish", "종료"),
    "finish_confirm_cancel": ("Keep playing", "계속하기"),
    "round_finished": ("Round saved to History", "라운드가 기록에 저장되었습니다"),
    "scorecard": ("Scorecard", "스코어카드"),
    "front_9": ("Front", "전반"),
    "back_9": ("Back", "후반"),
    "row_par": ("Par", "파"),
    "row_yd": ("Yd", "yd"),
    "row_net": ("Net", "Net"),
    "row_gross": ("Gross", "그로스"),
    "row_putts": ("Putts", "퍼트"),
    "subtotal_net": ("Net %1$s", "Net %1$s"),
    "subtotal_gross": ("Gross %1$s", "그로스 %1$s"),
    "subtotal_par_yards": ("Par %1$d · %2$s yd", "파 %1$d · %2$s yd"),
    "auto_advance": ("Auto-advance to next hole", "다음 홀 자동 이동"),
    "extra_auto_gir_hint": ("Auto: (gross − putts) ≤ (par − 2)", "자동: (그로스 − 퍼트) ≤ (파 − 2)"),

    # ── History ───────────────────────────────────────────────────────────
    "history_title": ("History", "기록"),
    "history_empty": ("No rounds yet. Start a round from the Round tab.", "아직 라운드가 없습니다. 라운드 탭에서 시작해 보세요."),
    "status_completed": ("Completed", "완료"),
    "status_in_progress": ("In progress", "진행 중"),
    "meta_course_line": ("%1$s · %2$s · %3$d holes", "%1$s · %2$s · %3$d홀"),
    "meta_course_no_tee": ("%1$s · %2$d holes", "%1$s · %2$d홀"),
    "putts_short": ("Putts %1$s", "퍼트 %1$s"),
    "gir_short": ("GIR %1$s", "GIR %1$s"),
    "share_summary": ("Share summary", "요약 공유"),
    "share_image": ("Share scorecard image", "스코어카드 이미지 공유"),
    "delete_round": ("Delete round", "라운드 삭제"),
    "delete_round_confirm": ("Delete this round? This cannot be undone.", "이 라운드를 삭제할까요? 되돌릴 수 없습니다."),
    "round_detail": ("Round detail", "라운드 상세"),
    "share_via": ("Share via…", "공유하기…"),
    "share_chooser_title": ("Share round", "라운드 공유"),
    "share_image_chooser_title": ("Share scorecard image", "스코어카드 이미지 공유"),
    "image_share_failed": ("Could not create the image.", "이미지를 만들 수 없습니다."),

    # ── Stats ─────────────────────────────────────────────────────────────
    "stats_title": ("Stats", "통계"),
    "stats_empty": ("Enter at least one hole to see your stats.", "한 홀 이상 기록하면 통계가 나타납니다."),
    "stat_rounds": ("Rounds", "라운드"),
    "stat_avg_net": ("Avg Net", "평균 넷"),
    "stat_avg_gross": ("Avg Gross", "평균 그로스"),
    "stat_best": ("Best round", "베스트 라운드"),
    "stat_avg_putts": ("Putts / round", "퍼트 / 라운드"),
    "stat_three_putts": ("3-putts / round", "3퍼트 / 라운드"),
    "stat_three_putt_rate": ("3-putt rate", "3퍼트 비율"),
    "stat_gir": ("GIR", "그린 적중률 (GIR)"),
    "stat_fairway": ("Fairways", "페어웨이"),
    "stat_updown": ("Up & Down", "업앤다운"),
    "stg_title": ("Shots to Green", "그린 도달 타수"),
    "stg_avg": ("Avg shots to green", "평균 그린 도달 타수"),
    "stg_bucket_1": ("1", "1타"),
    "stg_bucket_2": ("2", "2타"),
    "stg_bucket_3": ("3", "3타"),
    "stg_bucket_4": ("4+", "4타+"),
    "stg_by_par": ("Par 3 / 4 / 5", "파3 / 파4 / 파5"),
    "par_avg_fmt": ("avg %1$s", "평균 %1$s"),
    "stg_late_title": ("Late green cost", "그린 늦게 도달 손실"),
    "stg_late_value": ("%1$s strokes lost on %2$d holes reached in 3+ shots", "그린을 3타 이상에 올린 %2$d홀에서 평균 %1$s타 손실"),
    "stg_late_none": ("No holes reached in 3+ shots yet.", "그린을 3타 이상에 올린 홀이 아직 없습니다."),
    "diff_title": ("Estimated Round Differential", "예상 라운드 디퍼런셜"),
    "diff_unofficial": ("Unofficial estimate", "비공식 추정치"),
    "diff_explainer": ("(Gross − Rating) × 113 / Slope", "(그로스 − 레이팅) × 113 ÷ 슬로프"),
    "diff_none": ("Finish an 18-hole round from a course with tee rating & slope (e.g. Rancho Park — White) to see an estimate.", "티 레이팅·슬로프가 있는 코스(예: Rancho Park — White)에서 18홀을 모두 마치면 추정치가 표시됩니다."),
    "diff_latest": ("Latest", "최근"),
    "diff_best": ("Best", "최고"),
    "trend_title": ("Round-by-round net (to par)", "라운드별 넷 (파 대비)"),
    "trend_empty": ("Play a round to see the trend.", "라운드를 기록하면 추세가 표시됩니다."),
    "share_stats": ("Share stats summary", "통계 요약 공유"),
    "stat_none": ("—", "—"),
    "stats_rounds_note": ("%1$d rounds with entered holes", "입력된 홀이 있는 %1$d개 라운드"),
}


def android_escape(s: str, is_ko: bool) -> str:
    # Android string resources: escape apostrophes and quotes; keep %1$s placeholders intact.
    out = s.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
    out = out.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return out


def swift_escape(s: str) -> str:
    return s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n")


def write_xml(path: str, ko: bool):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for k, (en, kr) in STRINGS.items():
        val = kr if ko else en
        if ko and kr == en:
            # identical values still included so every key exists in both locales
            pass
        lines.append(f'    <string name="{k}">{android_escape(val, ko)}</string>')
    lines.append("</resources>")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")


def write_swift(path: str):
    lines = [
        "// AUTO-GENERATED by golfscorecard-repo/tools/make_strings.py — do not edit by hand.",
        "// Same key set as Android values/strings.xml and values-ko/strings.xml (1:1 parity).",
        "import Foundation",
        "",
        "enum S {",
        "    static let en: [String: String] = [",
    ]
    for k, (en, kr) in STRINGS.items():
        lines.append(f'        "{k}": "{swift_escape(en)}",')
    lines.append("    ]")
    lines.append("    static let ko: [String: String] = [")
    for k, (en, kr) in STRINGS.items():
        lines.append(f'        "{k}": "{swift_escape(kr)}",')
    lines.append("    ]")
    lines.append("}")
    lines.append("")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


def main():
    write_xml(os.path.join(REPO, "app", "src", "main", "res", "values", "strings.xml"), ko=False)
    write_xml(os.path.join(REPO, "app", "src", "main", "res", "values-ko", "strings.xml"), ko=True)
    ios = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "Strings.swift")
    if os.path.isdir(os.path.dirname(ios)):
        write_swift(ios)
    print(f"wrote {len(STRINGS)} strings (EN + KO)")


if __name__ == "__main__":
    main()
