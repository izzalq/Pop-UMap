import json
import math
import os
import re
import time
import urllib.parse
import urllib.request

TARGET_KECAMATAN = [
    "Kertasari", "Pacet", "Ibun", "Ciparay", "Majalaya",
    "Paseh", "Cikancung", "Nagreg", "Cicalengka", "Rancaekek",
    "Solokanjeruk", "Bojongsoang", "Cileunyi", "Cilengkrang", "Cimenyan"
]

REPO = "Alf-Anas/batas-administrasi-indonesia"
BRANCH = "master"
CACHE_DIR = "data_kecamatan"          # file hasil unduhan disimpan di sini
OUTPUT = "bandung_15_kecamatan.geojson"
HEADERS = {"User-Agent": "POPuMap-DatasetBuilder/8.0"}

# Kotak Kabupaten Bandung (barat, selatan, timur, utara)
W, S, E, N = 107.35, -7.32, 107.90, -6.82


# ---------- Unduh ----------
def http_get(url, timeout=180, retries=4):
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=timeout) as r:
                return r.read()
        except Exception as e:
            last = e
            print(f"  [WARN] percobaan {i + 1}/{retries}: {e}")
            time.sleep(3 * (i + 1))
    raise RuntimeError(f"Gagal unduh {url}: {last}")


def list_candidate_files():
    """Baca seluruh daftar file repo (1 request), ambil file kecamatan Jawa Barat."""
    url = f"https://api.github.com/repos/{REPO}/git/trees/{BRANCH}?recursive=1"
    tree = json.loads(http_get(url).decode("utf-8")).get("tree", [])
    paths = [t["path"] for t in tree if t.get("type") == "blob"]

    kec = [p for p in paths if p.split("/")[0].lower().startswith("kecamatan")]
    geo = [p for p in kec if p.lower().endswith((".geojson", ".json"))]

    jabar = [p for p in geo if re.search(r"jawa[\s_\-]*barat|jabar|(^|[^0-9])32([^0-9]|$)", p, re.I)]
    return jabar, geo


def download_files():
    os.makedirs(CACHE_DIR, exist_ok=True)
    existing = [f for f in os.listdir(CACHE_DIR) if f.lower().endswith((".geojson", ".json"))]
    if existing:
        print(f"Memakai {len(existing)} file yang sudah ada di '{CACHE_DIR}/'")
        return [os.path.join(CACHE_DIR, f) for f in existing]

    print("Membaca daftar file repo...")
    jabar, geo = list_candidate_files()
    if not jabar:
        print("\n[!] Tidak ada file Jawa Barat yang cocok. Daftar file GeoJSON kecamatan di repo:")
        for p in geo[:80]:
            print("   ", p)
        print("\nKirim daftar ini ke saya, atau unduh manual dari https://batas-admin.geoit.dev/ "
              f"lalu taruh di folder '{CACHE_DIR}/'.")
        return []

    saved = []
    for p in jabar:
        print(f"Mengunduh {p} ...")
        raw = ("https://raw.githubusercontent.com/"
               f"{REPO}/{BRANCH}/{urllib.parse.quote(p)}")
        dest = os.path.join(CACHE_DIR, p.replace("/", "__"))
        with open(dest, "wb") as f:
            f.write(http_get(raw))
        saved.append(dest)
    return saved


# ---------- Penyaringan ----------
def key(s):
    s = re.sub(r"^(kecamatan|kec\.?)\s+", "", str(s).strip(), flags=re.I)
    return re.sub(r"[^a-z]", "", s.lower())  # 'Solokan Jeruk' == 'Solokanjeruk'


TARGET_KEYS = {key(t): t for t in TARGET_KECAMATAN}


def first_ring(geom):
    t, c = geom.get("type"), geom.get("coordinates", [])
    if t == "Polygon" and c:
        return c[0]
    if t == "MultiPolygon" and c and c[0]:
        return max((poly[0] for poly in c), key=len)
    return []


def centroid(geom):
    ring = first_ring(geom)
    if not ring:
        return None
    return sum(p[0] for p in ring) / len(ring), sum(p[1] for p in ring) / len(ring)


def ring_area_km2(ring):
    if len(ring) < 4:
        return 0.0
    lat0 = math.radians(sum(p[1] for p in ring) / len(ring))
    kx, ky = 111.320 * math.cos(lat0), 110.574
    s = 0.0
    for (x1, y1), (x2, y2) in zip(ring, ring[1:]):
        s += (x1 * kx) * (y2 * ky) - (x2 * kx) * (y1 * ky)
    return abs(s) / 2.0


def geom_area_km2(geom):
    polys = [geom["coordinates"]] if geom["type"] == "Polygon" else geom["coordinates"]
    total = 0.0
    for poly in polys:
        total += ring_area_km2(poly[0]) - sum(ring_area_km2(h) for h in poly[1:])
    return round(total, 2)


def match_target(props):
    """Cari nama kecamatan target di nilai properti mana pun (tanpa tebak nama kolom)."""
    for v in props.values():
        if isinstance(v, str) and key(v) in TARGET_KEYS:
            return TARGET_KEYS[key(v)]
    return None


def says_kab_bandung(props):
    vals = [str(v).lower() for v in props.values() if isinstance(v, str)]
    return any(re.fullmatch(r"(kab(upaten|\.)?\s*)?bandung", v.strip()) for v in vals)


def says_other_regency(props):
    vals = [str(v).lower() for v in props.values() if isinstance(v, str)]
    return any("kota bandung" in v or "bandung barat" in v or "cianjur" in v
               or "sumedang" in v or "karawang" in v or "mojokerto" in v for v in vals)


def main():
    files = download_files()
    if not files:
        return

    best = {}  # nama -> (skor, luas, feature)
    for path in files:
        print(f"Memproses {path} ...")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        for feat in data.get("features", []):
            props = feat.get("properties") or {}
            geom = feat.get("geometry") or {}
            if geom.get("type") not in ("Polygon", "MultiPolygon"):
                continue
            nama = match_target(props)
            if not nama:
                continue

            c = centroid(geom)
            in_box = c is not None and W <= c[0] <= E and S <= c[1] <= N
            kab = says_kab_bandung(props)
            if says_other_regency(props) and not kab:
                continue
            if not (kab or in_box):
                continue

            score = (2 if kab else 0) + (1 if in_box else 0)
            area = geom_area_km2(geom)
            if nama not in best or (score, area) > best[nama][:2]:
                best[nama] = (score, area, feat)

    features, failed = [], []
    for nama in TARGET_KECAMATAN:
        if nama not in best:
            failed.append(nama)
            print(f"[GAGAL] {nama}")
            continue
        _, area, feat = best[nama]
        features.append({
            "type": "Feature",
            "properties": {
                "id": nama.lower(),
                "name": f"Kecamatan {nama}",
                "description": f"Wilayah administratif Kecamatan {nama}, Kabupaten Bandung.",
                "area_km2": area,
                "population": 0,
            },
            "geometry": feat["geometry"],
        })
        print(f"[OK] {nama} ({area} km²)")

    with open(OUTPUT, "w", encoding="utf-8") as f:
        json.dump({"type": "FeatureCollection", "features": features},
                  f, ensure_ascii=False, indent=2)
    print(f"\nSelesai! {len(features)}/{len(TARGET_KECAMATAN)} tersimpan ke {OUTPUT}")
    if failed:
        print("Belum ada:", failed)
        print("Kirim 1 contoh 'properties' dari file di folder", CACHE_DIR, "ke saya.")


if __name__ == "__main__":
    main()