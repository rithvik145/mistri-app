#!/bin/bash
# Retry missing areas as 2.5-degree sub-tiles.
D="$(dirname "$0")"
servers=(https://overpass.private.coffee/api/interpreter https://maps.mail.ru/osm/tools/overpass/api/interpreter https://overpass-api.de/api/interpreter)
for t in 11-73 11-78 21-78 21-83 21-88 31-78; do lat0=${t%-*}; lon0=${t#*-}
 for dl in 0 2.5; do for dn in 0 2.5; do
  lat=$(awk "BEGIN{print $lat0+$dl}"); lon=$(awk "BEGIN{print $lon0+$dn}"); out="$D/tiles/s$lat-$lon.tsv"; [ -s "$out" ] && continue
  bbox="$lat,$lon,$(awk "BEGIN{print $lat+2.5}"),$(awk "BEGIN{print $lon+2.5}")"
  q="[out:csv(::lat,::lon,name,craft,shop,phone,\"contact:phone\",\"contact:mobile\",\"addr:city\",\"addr:district\",\"addr:suburb\",\"addr:street\";true;\"\t\")][timeout:180][bbox:$bbox];
(nwr[\"craft\"~\"^(electrician|mechanic|welder|metal_construction|electronics_repair|hvac|plumber)$\"];nwr[\"shop\"=\"electrical\"];
 nwr[\"name\"~\"motor|rewind|pump|engineering works|lathe|fabricat\",i][\"shop\"];nwr[\"name\"~\"motor|rewind|pump|engineering works|lathe|fabricat\",i][\"craft\"];);
out center;"
  for s in "${servers[@]}"; do
   if curl -sS --connect-timeout 20 -m 240 -A "mistri-dataset-builder/1.0" --data-urlencode "data=$q" "$s" -o "$out.p3" && head -1 "$out.p3" | grep -q '^@lat'; then mv "$out.p3" "$out"; echo "$bbox $(($(wc -l <"$out")-1)) rows"; break; fi
   echo "$bbox failed on $s"; sleep 8
  done; sleep 3
 done; done
done; echo ALLDONE
