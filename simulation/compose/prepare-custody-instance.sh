#!/usr/bin/env bash
# Local simulation only. Keep this directory private across compose restarts.
set -euo pipefail
umask 077
dir=${1:?new absolute instance directory}
manifest=${2:?prepared case data manifest}
mkdir -m 700 "$dir"
cd "$dir"
mkdir custody participant1 participant2
openssl req -new -x509 -newkey rsa:3072 -nodes -days 90 -subj /CN=SimulationCA -keyout ca.key -out ca.crt 2>/dev/null
for host in custody; do
  openssl req -new -newkey rsa:2048 -nodes -subj "/CN=$host" -keyout "$host/tls.key" -out "$host/tls.csr" 2>/dev/null
  printf 'subjectAltName=DNS:aggregation-engine\nextendedKeyUsage=serverAuth\n' > "$host/extensions"
  openssl x509 -req -in "$host/tls.csr" -CA ca.crt -CAkey ca.key -CAcreateserial -days 60 -extfile "$host/extensions" -out "$host/tls.crt"
  cp ca.crt "$host/"
done
keytool -importcert -noprompt -keystore trust.p12 -storetype PKCS12 -storepass changeit -alias simulation-ca -file ca.crt
node --input-type=module - "$manifest" <<'JS'
import fs from "node:fs";
import crypto from "node:crypto";
const [manifest]=process.argv.slice(2);
const participants=JSON.parse(fs.readFileSync(manifest)).records[0].participants;
if (participants.length!==2 || new Set(participants.map(p=>p.runtimeId)).size!==2) throw Error("Two unique runtime IDs required");
const token=()=>crypto.randomBytes(32).toString("hex");
const digest=s=>crypto.createHash("sha256").update(s).digest("hex");
const platform=token(), identities={platform:digest(platform)};
participants.forEach((p,i)=>{
  const dir="participant"+(i+1), t=token();
  identities[p.runtimeId]=digest(t);
  for(const [k,v] of Object.entries({"runtime-id":p.runtimeId,token:t,"aggregation-url":"https://aggregation-engine:18110"})) fs.writeFileSync(dir+"/"+k,v);
  fs.copyFileSync("ca.crt",dir+"/ca.crt");
});
fs.writeFileSync("custody/identities.json",JSON.stringify(identities));
fs.writeFileSync("custody/wrapping-key",crypto.randomBytes(32).toString("base64").replaceAll("+","-").replaceAll("/","_"));
fs.writeFileSync("compose.env",`SIM_CUSTODY_DIR=${process.cwd()}\nSIM_CUSTODY_DB_PASSWORD=${token()}\nSIM_CUSTODY_PLATFORM_TOKEN=${platform}\n`);
JS
