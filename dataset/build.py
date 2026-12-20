"""Turn raw OpenStreetMap tiles into app/src/main/assets/data/mechanics.tsv.
Columns: lat, lon, kind (M motor/pump, E electric, W weld/fabrication, G mechanic), name, phone, place.
Data (c) OpenStreetMap contributors, ODbL."""
import csv, glob, os, re, sys
here = os.path.dirname(os.path.abspath(__file__))
out = sys.argv[1]
motor = re.compile(r'rewind|re-wind|\bpumps?\b|armature|winding|motor\s*(repair|works|service|rewind|winding|engineering)|electric(al)?\s+motor', re.I)
vehicle = re.compile(r'showroom|dealer|honda|hyundai|maruti|suzuki|tata motors|bajaj|hero|toyota|mahindra|yamaha|\btvs\b|royal enfield|mercedes|bmw|\bkia\b|ford|nissan|renault|skoda|volkswagen|leyland|\baudi\b|jeep|mg motor|ather|ola electric|sundaram motors|\bcars?\b|automobile|two wheeler|bike', re.I)
weld = re.compile(r'weld|fabricat|lathe|engineering works|engg|workshop|machine works', re.I)
rows, seen, kinds = [], set(), {}
for f in sorted(glob.glob(os.path.join(here, 'tiles', '*.tsv'))):
    with open(f, encoding='utf-8') as fh:
        for r in csv.DictReader(fh, delimiter='\t'):
            name = (r.get('name') or '').strip().replace('\t', ' ')
            if not name or not r.get('@lat'): continue
            if vehicle.search(name): continue
            craft, shop = r.get('craft') or '', r.get('shop') or ''
            if motor.search(name): k = 'M'
            elif craft in ('welder', 'metal_construction') or weld.search(name): k = 'W'
            elif craft in ('electrician', 'electronics_repair', 'hvac') or shop == 'electrical': k = 'E'
            else: k = 'G'
            lat, lon = round(float(r['@lat']), 5), round(float(r['@lon']), 5)
            key = (name.lower(), round(lat, 3), round(lon, 3))
            if key in seen: continue
            seen.add(key)
            phone = next((p for p in (r.get('phone'), r.get('contact:phone'), r.get('contact:mobile')) if p), '')
            phone = re.split(r'[;,/]', phone)[0].strip()
            place = ', '.join(dict.fromkeys(x.strip() for x in (r.get('addr:suburb'), r.get('addr:street'), r.get('addr:city') or r.get('addr:district')) if x and x.strip()))
            rows.append((lat, lon, k, name, phone, place.replace('\t', ' ')))
            kinds[k] = kinds.get(k, 0) + 1
os.makedirs(os.path.dirname(out), exist_ok=True)
with open(out, 'w', encoding='utf-8') as fh:
    for r in rows: fh.write('\t'.join(str(x) for x in r) + '\n')
print(len(rows), 'workshops', kinds, os.path.getsize(out) // 1024, 'KB')
