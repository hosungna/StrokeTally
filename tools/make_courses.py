#!/usr/bin/env python3
"""Generate the seeded California public-course database (assets/courses.json) for StrokeTally.

Source notes: course names / cities / regions follow California public golf listings; the
attribution string follows ODbL 1.0 (OpenStreetMap contributors via OpenGolfAPI). Hole-by-hole
yardage is included only where verified (Rancho Park). Every other row is intentionally marked
"Partial info" by the app because tee yardage / rating / slope are omitted until the user edits
the template.

Run:  python3 golfscorecard-repo/tools/make_courses.py
Writes: golfscorecard-repo/app/src/main/assets/courses.json
        golfscorecard-ios-repo/GolfScorecard/courses.json
"""
import json
import os
import re
import unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.dirname(HERE)
WS = os.path.dirname(REPO)

ATTRIBUTION = "© OpenStreetMap contributors (ODbL 1.0) via OpenGolfAPI"

REGIONS = [
    "LA", "Orange County", "Inland Empire", "San Diego", "Palm Springs",
    "Central Coast", "Monterey", "Bay Area", "Sacramento", "Ventura",
]

# (name, city, region, holes, par)
COURSES = [
    # ── LA ────────────────────────────────────────────────────────────────
    ("Rancho Park Golf Course", "Los Angeles", "LA", 18, 71),
    ("Hansen Dam Golf Course", "Pacoima", "LA", 18, 72),
    ("Griffith Park Wilson Golf Course", "Los Angeles", "LA", 18, 72),
    ("Griffith Park Harding Golf Course", "Los Angeles", "LA", 18, 72),
    ("Griffith Park Roosevelt Golf Course", "Los Angeles", "LA", 9, 33),
    ("Woodley Lakes Golf Course", "Van Nuys", "LA", 18, 72),
    ("Balboa Golf Course", "Encino", "LA", 18, 72),
    ("Encino Golf Course", "Encino", "LA", 18, 71),
    ("Brookside Golf Club — Course 1", "Pasadena", "LA", 18, 72),
    ("Brookside Golf Club — Course 2", "Pasadena", "LA", 18, 70),
    ("Eaton Canyon Golf Course", "Pasadena", "LA", 9, 34),
    ("DeBell Golf Club", "Burbank", "LA", 18, 71),
    ("Chevy Chase Country Club", "Glendale", "LA", 18, 72),
    ("Scholl Canyon Golf Course", "Glendale", "LA", 18, 61),
    ("Verdugo Hills Golf Course", "Tujunga", "LA", 18, 70),
    ("Penmar Golf Course", "Venice", "LA", 9, 33),
    ("Chester Washington Golf Course", "Los Angeles", "LA", 18, 70),
    ("Maggie Hathaway Golf Course", "Los Angeles", "LA", 9, 27),
    ("Alondra Park Golf Course", "Lawndale", "LA", 18, 70),
    ("The Links at Victoria Golf Course", "Carson", "LA", 18, 72),
    ("Dominguez Hills Golf Course", "Carson", "LA", 18, 70),
    ("Lakewood Golf Course", "Lakewood", "LA", 18, 72),
    ("Recreation Park Golf Course 18", "Long Beach", "LA", 18, 72),
    ("El Dorado Park Golf Course", "Long Beach", "LA", 18, 72),
    ("Heartwell Golf Course", "Long Beach", "LA", 18, 61),
    ("Skylinks at Long Beach", "Long Beach", "LA", 18, 72),
    ("Bixby Village Golf Course", "Long Beach", "LA", 9, 34),
    ("Los Verdes Golf Course", "Rancho Palos Verdes", "LA", 18, 71),
    ("Whittier Narrows Golf Course", "Rosemead", "LA", 18, 72),
    ("Monterey Park Golf Club", "Monterey Park", "LA", 18, 62),
    ("Alhambra Municipal Golf Course", "Alhambra", "LA", 18, 71),
    ("Pico Rivera Golf Course", "Pico Rivera", "LA", 9, 33),
    ("Santa Anita Golf Course", "Arcadia", "LA", 18, 71),
    ("Angeles National Golf Club", "Sunland", "LA", 18, 72),
    ("Robinson Ranch Golf Club", "Santa Clarita", "LA", 18, 72),

    # ── Orange County ─────────────────────────────────────────────────────
    ("Anaheim Hills Golf Course", "Anaheim", "Orange County", 18, 71),
    ("Coyote Hills Golf Course", "Fullerton", "Orange County", 18, 71),
    ("Fullerton Golf Course", "Fullerton", "Orange County", 18, 70),
    ("Brea Creek Golf Course", "Brea", "Orange County", 9, 33),
    ("River View Golf Course", "Santa Ana", "Orange County", 18, 70),
    ("Willowick Golf Course", "Santa Ana", "Orange County", 18, 70),
    ("David L. Baker Memorial Golf Course", "Fountain Valley", "Orange County", 18, 70),
    ("Mile Square Golf Course — Classic", "Fountain Valley", "Orange County", 18, 72),
    ("Mile Square Golf Course — Players", "Fountain Valley", "Orange County", 18, 72),
    ("Costa Mesa Golf & Country Club — Los Lagos", "Costa Mesa", "Orange County", 18, 71),
    ("Costa Mesa Golf & Country Club — Mesa Linda", "Costa Mesa", "Orange County", 18, 70),
    ("Monarch Beach Golf Links", "Dana Point", "Orange County", 18, 70),
    ("San Clemente Municipal Golf Course", "San Clemente", "Orange County", 18, 72),
    ("Shorecliffs Golf Club", "San Clemente", "Orange County", 18, 70),
    ("The Ranch at Laguna Beach", "Laguna Beach", "Orange County", 18, 71),
    ("Strawberry Farms Golf Club", "Irvine", "Orange County", 18, 71),
    ("Oak Creek Golf Club", "Irvine", "Orange County", 18, 71),
    ("Rancho San Joaquin Golf Course", "Irvine", "Orange County", 18, 72),
    ("Tustin Ranch Golf Club", "Tustin", "Orange County", 18, 72),
    ("Newport Beach Golf Course", "Newport Beach", "Orange County", 9, 34),
    ("Pelican Hill Golf Club — Ocean North", "Newport Coast", "Orange County", 18, 71),
    ("Pelican Hill Golf Club — Ocean South", "Newport Coast", "Orange County", 18, 71),

    # ── Inland Empire ─────────────────────────────────────────────────────
    ("Oak Quarry Golf Club", "Riverside", "Inland Empire", 18, 72),
    ("Goose Creek Golf Club", "Jurupa Valley", "Inland Empire", 18, 71),
    ("Dos Lagos Golf Course", "Corona", "Inland Empire", 18, 70),
    ("Eagle Glen Golf Club", "Corona", "Inland Empire", 18, 72),
    ("Hidden Valley Golf Club", "Norco", "Inland Empire", 18, 72),
    ("The General Old Golf Course", "Riverside", "Inland Empire", 18, 72),
    ("Jurupa Hills Country Club", "Riverside", "Inland Empire", 18, 71),
    ("Fairmount Park Golf Course", "Riverside", "Inland Empire", 9, 34),
    ("Sierra Lakes Golf Club", "Fontana", "Inland Empire", 18, 72),
    ("Mountain Meadows Golf Course", "Pomona", "Inland Empire", 18, 72),
    ("Marshall Canyon Golf Course", "La Verne", "Inland Empire", 18, 72),
    ("San Bernardino Golf Club", "San Bernardino", "Inland Empire", 18, 72),
    ("El Prado Golf Course — Butterfield", "Chino", "Inland Empire", 18, 72),
    ("El Prado Golf Course — Chino Creek", "Chino", "Inland Empire", 18, 72),
    ("Apple Valley Golf Course", "Apple Valley", "Inland Empire", 18, 72),
    ("Green Tree Golf Course", "Victorville", "Inland Empire", 18, 72),
    ("Spring Valley Lake Country Club", "Victorville", "Inland Empire", 18, 72),
    ("Yucaipa Valley Golf Club", "Yucaipa", "Inland Empire", 18, 72),

    # ── San Diego ─────────────────────────────────────────────────────────
    ("Torrey Pines Golf Course — North", "La Jolla", "San Diego", 18, 72),
    ("Torrey Pines Golf Course — South", "La Jolla", "San Diego", 18, 72),
    ("Balboa Park Golf Course", "San Diego", "San Diego", 18, 72),
    ("Coronado Golf Course", "Coronado", "San Diego", 18, 72),
    ("Riverwalk Golf Club", "San Diego", "San Diego", 18, 72),
    ("Mission Trails Golf Course", "San Diego", "San Diego", 18, 72),
    ("Chula Vista Golf Course", "Bonita", "San Diego", 18, 72),
    ("National City Golf Course", "National City", "San Diego", 18, 68),
    ("Carlton Oaks Golf Club", "Santee", "San Diego", 18, 72),
    ("Singing Hills Golf Resort — Oak Glen", "El Cajon", "San Diego", 18, 72),
    ("Singing Hills Golf Resort — Willow Glen", "El Cajon", "San Diego", 18, 72),
    ("Cottonwood Golf Club — Lakes", "El Cajon", "San Diego", 18, 72),
    ("Steele Canyon Golf Club", "Jamul", "San Diego", 18, 72),
    ("Maderas Golf Club", "Poway", "San Diego", 18, 72),
    ("StoneRidge Country Club", "Poway", "San Diego", 18, 72),
    ("Twin Oaks Golf Course", "San Marcos", "San Diego", 18, 72),
    ("St. Mark Golf Club", "San Marcos", "San Diego", 18, 72),
    ("Encinitas Ranch Golf Course", "Encinitas", "San Diego", 18, 72),
    ("The Crossings at Carlsbad", "Carlsbad", "San Diego", 18, 72),
    ("Aviara Golf Club", "Carlsbad", "San Diego", 18, 72),
    ("Oceanside Municipal Golf Course", "Oceanside", "San Diego", 18, 72),
    ("Arrowood Golf Course", "Oceanside", "San Diego", 18, 72),
    ("Goat Hill Park", "Oceanside", "San Diego", 18, 65),
    ("Pala Mesa Resort", "Fallbrook", "San Diego", 18, 72),
    ("San Vicente Golf Resort", "Ramona", "San Diego", 18, 72),
    ("Mt. Woodson Golf Club", "Ramona", "San Diego", 18, 70),
    ("Native Oaks Golf Club", "Valley Center", "San Diego", 18, 72),

    # ── Palm Springs ──────────────────────────────────────────────────────
    ("Indian Wells Golf Resort — Players Course", "Indian Wells", "Palm Springs", 18, 72),
    ("Indian Wells Golf Resort — Celebrity Course", "Indian Wells", "Palm Springs", 18, 72),
    ("PGA WEST — Stadium Course", "La Quinta", "Palm Springs", 18, 72),
    ("PGA WEST — Nicklaus Tournament Course", "La Quinta", "Palm Springs", 18, 72),
    ("PGA WEST — Greg Norman Course", "La Quinta", "Palm Springs", 18, 72),
    ("PGA WEST — Pete Dye Dunes Course", "La Quinta", "Palm Springs", 18, 72),
    ("PGA WEST — Mountain Course", "La Quinta", "Palm Springs", 18, 72),
    ("SilverRock Resort", "La Quinta", "Palm Springs", 18, 72),
    ("La Quinta Resort & Club — Mountain Course", "La Quinta", "Palm Springs", 18, 72),
    ("La Quinta Resort & Club — Dunes Course", "La Quinta", "Palm Springs", 18, 72),
    ("The Classic Club", "Palm Desert", "Palm Springs", 18, 72),
    ("Desert Willow Golf Resort — Firecliff", "Palm Desert", "Palm Springs", 18, 72),
    ("Desert Willow Golf Resort — Mountain View", "Palm Desert", "Palm Springs", 18, 72),
    ("Marriott's Shadow Ridge Golf Club", "Palm Desert", "Palm Springs", 18, 71),
    ("Rancho Las Palmas Country Club", "Rancho Mirage", "Palm Springs", 18, 72),
    ("Mission Hills Country Club — Dinah Shore Tournament Course", "Rancho Mirage", "Palm Springs", 18, 72),
    ("The Westin Rancho Mirage Golf Resort", "Rancho Mirage", "Palm Springs", 18, 71),
    ("Tahquitz Creek Golf Resort — Legend", "Palm Springs", "Palm Springs", 18, 72),
    ("Tahquitz Creek Golf Resort — Resort", "Palm Springs", "Palm Springs", 18, 72),
    ("Indian Canyons Golf Resort — South", "Palm Springs", "Palm Springs", 18, 72),
    ("Indian Canyons Golf Resort — North", "Palm Springs", "Palm Springs", 18, 72),
    ("Escena Golf Club", "Palm Springs", "Palm Springs", 18, 72),
    ("Cathedral Canyon Golf Club", "Cathedral City", "Palm Springs", 18, 72),
    ("Date Palm Country Club", "Cathedral City", "Palm Springs", 18, 70),
    ("Cimarron Golf Resort — Boulder", "Cathedral City", "Palm Springs", 18, 72),
    ("Desert Dunes Golf Club", "Desert Hot Springs", "Palm Springs", 18, 72),
    ("Mission Lakes Country Club", "Desert Hot Springs", "Palm Springs", 18, 71),
    ("Eagle Falls Golf Course", "Indio", "Palm Springs", 18, 72),
    ("Indian Palms Country Club", "Indio", "Palm Springs", 18, 72),
    ("Terra Lago Golf Club — North", "Indio", "Palm Springs", 18, 72),
    ("Terra Lago Golf Club — South", "Indio", "Palm Springs", 18, 72),
    ("Mountain Vista Golf Club — Santa Rosa", "Palm Desert", "Palm Springs", 18, 72),
    ("Palm Desert Resort Country Club", "Palm Desert", "Palm Springs", 18, 72),
    ("Shadow Hills Golf Club — North", "Indio", "Palm Springs", 18, 72),

    # ── Central Coast ─────────────────────────────────────────────────────
    ("Morro Bay Golf Course", "Morro Bay", "Central Coast", 18, 72),
    ("Dairy Creek Golf Course", "San Luis Obispo", "Central Coast", 18, 70),
    ("Laguna Lake Golf Course", "San Luis Obispo", "Central Coast", 9, 36),
    ("Sea Pines Golf Resort", "Los Osos", "Central Coast", 9, 35),
    ("Avila Beach Golf Resort", "Avila Beach", "Central Coast", 18, 71),
    ("Cypress Ridge Golf Course", "Arroyo Grande", "Central Coast", 18, 72),
    ("Blacklake Golf Resort", "Nipomo", "Central Coast", 18, 72),
    ("Monarch Dunes Golf Club", "Nipomo", "Central Coast", 18, 71),
    ("Rancho Maria Golf Club", "Santa Maria", "Central Coast", 18, 72),
    ("Santa Barbara Golf Club", "Santa Barbara", "Central Coast", 18, 70),
    ("Sandpiper Golf Club", "Goleta", "Central Coast", 18, 72),
    ("Glen Annie Golf Club", "Goleta", "Central Coast", 18, 71),
    ("Twin Lakes Golf Course", "Santa Barbara", "Central Coast", 9, 35),
    ("Hunter Ranch Golf Course", "Paso Robles", "Central Coast", 18, 72),
    ("Paso Robles Golf Club", "Paso Robles", "Central Coast", 18, 72),
    ("Chalk Mountain Golf Course", "Atascadero", "Central Coast", 18, 72),
    ("La Purisima Golf Course", "Lompoc", "Central Coast", 18, 72),

    # ── Monterey ──────────────────────────────────────────────────────────
    ("Pebble Beach Golf Links", "Pebble Beach", "Monterey", 18, 72),
    ("Spyglass Hill Golf Course", "Pebble Beach", "Monterey", 18, 72),
    ("The Links at Spanish Bay", "Pebble Beach", "Monterey", 18, 72),
    ("Del Monte Golf Course", "Monterey", "Monterey", 18, 72),
    ("Poppy Hills Golf Course", "Pebble Beach", "Monterey", 18, 71),
    ("Pacific Grove Golf Links", "Pacific Grove", "Monterey", 18, 70),
    ("Monterey Pines Golf Course", "Monterey", "Monterey", 9, 35),
    ("Bayonet Golf Course", "Seaside", "Monterey", 18, 72),
    ("Black Horse Golf Course", "Seaside", "Monterey", 18, 72),
    ("Laguna Seca Golf Ranch", "Monterey", "Monterey", 18, 71),
    ("Rancho Cañada Golf Club", "Carmel", "Monterey", 18, 72),
    ("Carmel Valley Ranch", "Carmel", "Monterey", 18, 71),
    ("Quail Lodge Golf Club", "Carmel Valley", "Monterey", 18, 72),
    ("Salinas Fairways Golf Course", "Salinas", "Monterey", 18, 72),

    # ── Bay Area ──────────────────────────────────────────────────────────
    ("TPC Harding Park", "San Francisco", "Bay Area", 18, 72),
    ("Presidio Golf Course", "San Francisco", "Bay Area", 18, 72),
    ("Lincoln Park Golf Course", "San Francisco", "Bay Area", 18, 68),
    ("Gleneagles International Golf Course", "San Francisco", "Bay Area", 9, 33),
    ("Sharp Park Golf Course", "Pacifica", "Bay Area", 18, 72),
    ("Lake Chabot Golf Course", "Oakland", "Bay Area", 18, 72),
    ("Metropolitan Golf Links", "Oakland", "Bay Area", 18, 70),
    ("Montclair Golf Course", "Oakland", "Bay Area", 9, 27),
    ("Corica Park — North Course", "Alameda", "Bay Area", 18, 72),
    ("Corica Park — South Course", "Alameda", "Bay Area", 18, 72),
    ("Monarch Bay Golf Club", "San Leandro", "Bay Area", 18, 72),
    ("Skywest Golf Course", "Hayward", "Bay Area", 18, 72),
    ("Callippe Preserve Golf Course", "Pleasanton", "Bay Area", 18, 72),
    ("Poppy Ridge Golf Course", "Livermore", "Bay Area", 18, 72),
    ("Las Positas Golf Course", "Livermore", "Bay Area", 18, 72),
    ("Wente Vineyards Golf Course", "Livermore", "Bay Area", 18, 72),
    ("The Bridges Golf Club", "San Ramon", "Bay Area", 18, 72),
    ("Boundary Oak Golf Course", "Walnut Creek", "Bay Area", 18, 72),
    ("Diablo Creek Golf Course", "Concord", "Bay Area", 18, 71),
    ("Lone Tree Golf Course", "Antioch", "Bay Area", 18, 72),
    ("Deer Ridge Golf Club", "Brentwood", "Bay Area", 18, 72),
    ("Hiddenbrooke Golf Club", "Vallejo", "Bay Area", 18, 72),
    ("Crystal Springs Golf Course", "Burlingame", "Bay Area", 18, 72),
    ("Poplar Creek Golf Course", "San Mateo", "Bay Area", 18, 70),
    ("Palo Alto Golf Course", "Palo Alto", "Bay Area", 18, 71),
    ("Shoreline Golf Links", "Mountain View", "Bay Area", 18, 71),
    ("Sunnyvale Municipal Golf Course", "Sunnyvale", "Bay Area", 18, 70),
    ("Santa Clara Golf & Tennis Club", "Santa Clara", "Bay Area", 18, 71),
    ("Pruneridge Golf Club", "Santa Clara", "Bay Area", 9, 31),
    ("Los Lagos Golf Course", "San Jose", "Bay Area", 18, 70),
    ("San Jose Municipal Golf Course", "San Jose", "Bay Area", 18, 72),
    ("Cinnabar Hills Golf Club", "San Jose", "Bay Area", 18, 72),
    ("The Ranch Golf Club", "San Jose", "Bay Area", 18, 72),
    ("Eagle Ridge Golf Club", "Gilroy", "Bay Area", 18, 72),
    ("Gilroy Golf Course", "Gilroy", "Bay Area", 18, 70),
    ("Deep Cliff Golf Course", "Cupertino", "Bay Area", 18, 60),
    ("Blackberry Farm Golf Course", "Cupertino", "Bay Area", 9, 29),
    ("Crow Canyon Country Club", "Danville", "Bay Area", 18, 72),
    ("Chardonnay Golf Club", "Napa", "Bay Area", 18, 72),
    ("Eagle Vines Golf Club", "Napa", "Bay Area", 18, 72),
    ("Silverado Resort — North Course", "Napa", "Bay Area", 18, 72),
    ("Silverado Resort — South Course", "Napa", "Bay Area", 18, 72),

    # ── Sacramento ────────────────────────────────────────────────────────
    ("Alister MacKenzie Golf Course", "Sacramento", "Sacramento", 18, 72),
    ("Arcade Creek Golf Course", "Sacramento", "Sacramento", 18, 72),
    ("Bing Maloney Golf Course", "Sacramento", "Sacramento", 18, 72),
    ("William Land Park Golf Course", "Sacramento", "Sacramento", 9, 35),
    ("Bartley Cavanaugh Golf Course", "Sacramento", "Sacramento", 18, 72),
    ("Ancil Hoffman Golf Course", "Carmichael", "Sacramento", 18, 72),
    ("Cherry Island Golf Course", "Elverta", "Sacramento", 18, 72),
    ("Teal Bend Golf Club", "Sacramento", "Sacramento", 18, 72),
    ("Mather Golf Course", "Mather", "Sacramento", 18, 72),
    ("WildHawk Golf Club", "Sacramento", "Sacramento", 18, 72),
    ("North Ridge Country Club", "Sacramento", "Sacramento", 18, 72),
    ("Whitney Oaks Golf Club", "Rocklin", "Sacramento", 18, 72),
    ("Lincoln Hills Golf Club", "Lincoln", "Sacramento", 18, 72),
    ("DarkHorse Golf Club", "Auburn", "Sacramento", 18, 72),
    ("The Ridge Golf Club", "Auburn", "Sacramento", 18, 71),
    ("Davis Golf Course", "Davis", "Sacramento", 9, 35),
    ("Castle Oaks Golf Club", "Ione", "Sacramento", 18, 72),
    ("Emerald Lakes Golf Course", "Elk Grove", "Sacramento", 9, 34),

    # ── Ventura ───────────────────────────────────────────────────────────
    ("Buenaventura Golf Course", "Ventura", "Ventura", 18, 70),
    ("Olivas Links Golf Course", "Ventura", "Ventura", 18, 72),
    ("River Ridge Golf Club — Victoria Lakes", "Oxnard", "Ventura", 18, 72),
    ("River Ridge Golf Club — Vineyard", "Oxnard", "Ventura", 18, 72),
    ("Mountain View Golf Course", "Santa Paula", "Ventura", 18, 70),
    ("Soule Park Golf Course", "Ojai", "Ventura", 18, 72),
    ("Rustic Canyon Golf Course", "Moorpark", "Ventura", 18, 72),
    ("Tierra Rejada Golf Club", "Moorpark", "Ventura", 18, 72),
    ("Simi Hills Golf Course", "Simi Valley", "Ventura", 18, 72),
    ("Sunset Hills Country Club", "Thousand Oaks", "Ventura", 18, 72),
    ("Los Robles Greens Golf Course", "Thousand Oaks", "Ventura", 18, 70),
    ("Westlake Golf Course", "Westlake Village", "Ventura", 9, 33),
    ("Moorpark Country Club — Canyon Crest", "Moorpark", "Ventura", 18, 72),
    ("Elkins Ranch Golf Course", "Fillmore", "Ventura", 18, 72),
]

# Rancho Park (verified from the Muse reference scorecard): par 71, White 6,036 yd, 69.1/121.
RANCHO_PARS = [4, 4, 3, 5, 4, 4, 4, 3, 4,   4, 4, 3, 4, 4, 4, 3, 5, 5]
RANCHO_YARDS = [344, 403, 141, 469, 356, 360, 337, 168, 366,
                354, 411, 170, 357, 335, 381, 157, 475, 452]
RANCHO_TEES = [
    {"name": "Black", "yards": 6839, "rating": 72.8, "slope": 130},
    {"name": "Blue", "yards": 6419, "rating": 70.9, "slope": 125},
    {"name": "White", "yards": 6036, "rating": 69.1, "slope": 121},
    {"name": "Yellow", "yards": 5644, "rating": 67.1, "slope": 116},
]


def slug(name: str) -> str:
    s = unicodedata.normalize("NFKD", name).encode("ascii", "ignore").decode("ascii")
    s = s.lower().replace("&", "and")
    s = re.sub(r"[^a-z0-9]+", "-", s).strip("-")
    return s


def main():
    courses = []
    seen_ids = set()
    for name, city, region, holes, par in COURSES:
        assert region in REGIONS, (name, region)
        cid = slug(name)
        assert cid not in seen_ids, f"duplicate id {cid}"
        seen_ids.add(cid)
        entry = {
            "id": cid,
            "name": name,
            "city": city,
            "region": region,
            "holes": holes,
            "par": par,
            "tees": [],
            "holeInfo": [],
        }
        if cid == "rancho-park-golf-course":
            entry["par"] = 71
            entry["tees"] = RANCHO_TEES
            entry["holeInfo"] = [
                {"hole": i + 1, "par": RANCHO_PARS[i], "yards": RANCHO_YARDS[i], "si": (7 if i == 0 else None)}
                for i in range(18)
            ]
        courses.append(entry)

    payload = {
        "attribution": ATTRIBUTION,
        "source": "OpenGolfAPI / OpenStreetMap (ODbL 1.0)",
        "version": 1,
        "regions": REGIONS,
        "courses": courses,
    }
    text = json.dumps(payload, ensure_ascii=False, indent=1)
    out1 = os.path.join(REPO, "app", "src", "main", "assets", "courses.json")
    os.makedirs(os.path.dirname(out1), exist_ok=True)
    with open(out1, "w", encoding="utf-8") as f:
        f.write(text)
    out2 = os.path.join(WS, "golfscorecard-ios-repo", "GolfScorecard", "courses.json")
    if os.path.isdir(os.path.dirname(out2)):
        with open(out2, "w", encoding="utf-8") as f:
            f.write(text)
    counts = {r: 0 for r in REGIONS}
    for c in courses:
        counts[c["region"]] += 1
    print(f"wrote {out1} ({len(courses)} courses, {len(text)} bytes)")
    print("per region:", counts)


if __name__ == "__main__":
    main()
