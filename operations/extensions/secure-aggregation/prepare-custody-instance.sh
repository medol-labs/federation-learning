#!/usr/bin/env bash
# Local development only. Keep this directory private across compose restarts.
set -euo pipefail
umask 077
dir=${1:?new absolute instance directory}
manifest=${2:?private participant config}
[[ "$dir" = /* && "$dir" != *[[:space:]]* ]] || exit 2
manifest="$(cd "$(dirname "$manifest")" && pwd)/$(basename "$manifest")"
mkdir -m 700 "$dir"
cd "$dir"
mkdir custody platform
openssl req -new -x509 -newkey rsa:3072 -nodes -days 90 -subj /CN=LocalAggregationCA -keyout ca.key -out ca.crt 2>/dev/null
for host in custody; do
  openssl req -new -newkey rsa:2048 -nodes -subj "/CN=$host" -keyout "$host/tls.key" -out "$host/tls.csr" 2>/dev/null
  printf 'subjectAltName=DNS:%s\nextendedKeyUsage=serverAuth\n' "${FL_AGGREGATION_HOST:-aggregation-engine}" > "$host/extensions"
  openssl x509 -req -in "$host/tls.csr" -CA ca.crt -CAkey ca.key -CAcreateserial -days 60 -extfile "$host/extensions" -out "$host/tls.crt"
  cp ca.crt "$host/"
done
keytool -importcert -noprompt -keystore trust.p12 -storetype PKCS12 -storepass changeit -alias aggregation-ca -file ca.crt
node --input-type=module - "$manifest" <<'JS'
import fs from "node:fs";
import crypto from "node:crypto";
const [manifest]=process.argv.slice(2);
const enrollment=JSON.parse(fs.readFileSync(manifest));
const participants=enrollment.participants;
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
if (!Array.isArray(participants) || participants.length < 2 || participants.some(p=>!uuid.test(p.runtimeId))
    || new Set(participants.map(p=>p.runtimeId)).size !== participants.length) throw Error("At least two unique runtime UUIDs required");
const token=()=>crypto.randomBytes(32).toString("hex");
const digest=s=>crypto.createHash("sha256").update(s).digest("hex");
const platform=token(), identities={platform:digest(platform)};
participants.forEach((p,i)=>{
  const dir="participant"+(i+1), t=token();
  fs.mkdirSync(dir);
  identities[p.runtimeId]=digest(t);
  for(const [k,v] of Object.entries({"runtime-id":p.runtimeId,token:t,"aggregation-url":"https://"+(process.env.FL_AGGREGATION_HOST || "aggregation-engine")+":18110"})) fs.writeFileSync(dir+"/"+k,v);
  fs.copyFileSync("ca.crt",dir+"/ca.crt");
});
fs.writeFileSync("custody/identities.json",JSON.stringify(identities));
fs.writeFileSync("custody/wrapping-key",crypto.randomBytes(32).toString("base64").replaceAll("+","-").replaceAll("/","_"));
fs.writeFileSync("platform/token",platform);
fs.writeFileSync("platform/endpoint","https://"+(process.env.FL_AGGREGATION_HOST || "aggregation-engine")+":18110");
fs.copyFileSync("trust.p12","platform/truststore.p12");
fs.writeFileSync("compose.env",`FL_CUSTODY_DIR=${process.cwd()}\nFL_CUSTODY_DB_PASSWORD=${token()}\nFL_CUSTODY_PLATFORM_TOKEN=${platform}\n`);
JS
