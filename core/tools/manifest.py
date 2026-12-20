"""Record the bundled native Core matrix and SHA-256s."""
from pathlib import Path
import hashlib,json
folder=Path(__file__).resolve().parents[2]/"bundled"
matrix={"1.8.9":(8,["classic","optifine"]),"1.12.2":(8,["classic"]),
        "1.16.5":(8,["fabric"]),"1.20.1":(17,["fabric"]),
        "1.21":(21,["fabric"]),"1.21.1":(21,["fabric"])}
manifest={"schema":1,"release":"0.1","versions":{}}
for version,(java,modes) in matrix.items():
    jar=folder/("punch-core-"+version+".jar")
    manifest["versions"][version]={"modes":modes,"sha256":hashlib.sha256(jar.read_bytes()).hexdigest(),"java":java}
(folder/"core-manifest.json").write_text(json.dumps(manifest,indent=2)+"\n",encoding="utf-8")
