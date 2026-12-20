#!/bin/bash
# Fetch repair workshops in India from OpenStreetMap, tile by tile.
D="$(dirname "$0")"
servers=(https://overpass-api.de/api/interpreter https://overpass.private.coffee/api/interpreter https://maps.mail.ru/osm/tools/overpass/api/interpreter)
for lat in 6 11 16 21 26 31; do for lon in 68 73 78 83 88 93; do
  out="$D/tiles/$lat-$lon.tsv"; [ -s "$out" ] && continue
  bbox="$lat,$lon,$((lat+5)),$((lon+5))"
  q="[out:csv(::lat,::lon,name,craft,shop,phone,\"contact:phone\",\"contact:mobile\",\"addr:city\",\"addr:district\",\"addr:suburb\",\"addr:street\";true;\"\t\")][timeout:240][bbox:$bbox];
(nwr[\"craft\"~\"^(electrician|mechanic|welder|metal_construction|electronics_repair|hvac|plumber)$\"];
 nwr[\"shop\"=\"electrical\"];
 nwr[\"name\"~\"motor|rewind|pump|engineering works|lathe|fabricat\",i][\"shop\"];
 nwr[\"name\"~\"motor|rewind|pump|engineering works|lathe|fabricat\",i][\"craft\"];);
out center;"
  for s in "${servers[@]}"; do
    if curl -sS -m 300 -A "mistri-dataset-builder/1.0" --data-urlencode "data=$q" "$s" -o "$out.part" && head -1 "$out.part" | grep -q '^@lat'; then
      mv "$out.part" "$out"; echo "$bbox $(($(wc -l < "$out")-1)) rows via $s"; break
    fi
    echo "$bbox failed on $s: $(head -c 120 "$out.part" 2>/dev/null | tr '\n' ' ')"; sleep 10
  done
  sleep 3
done; done
echo ALLDONE; cat "$D"/tiles/*.tsv | grep -vc '^@lat'
