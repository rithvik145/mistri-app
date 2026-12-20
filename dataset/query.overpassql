[out:csv(::type,::id,::lat,::lon,name,craft,shop,phone,"contact:phone","contact:mobile","addr:city","addr:district","addr:suburb","addr:street";true;"\t")][timeout:600][maxsize:1073741824];
area["ISO3166-1"="IN"][admin_level=2]->.in;
(
  nwr["craft"~"^(electrician|mechanic|welder|metal_construction|electronics_repair|hvac|plumber)$"](area.in);
  nwr["shop"="electrical"](area.in);
  nwr["name"~"motor|rewind|pump|engineering works|lathe|fabricat",i]["shop"](area.in);
  nwr["name"~"motor|rewind|pump|engineering works|lathe|fabricat",i]["craft"](area.in);
);
out center;
