#!/usr/bin/env python3
"""Neueste Kuby-Dateien auf einen exaroton-Server laden (Skill .claude/skills/exaroton-deploy).

Holt KubyPlugins.zip aus dem Release "latest", legt die sechs Kuby-Jars nach plugins/ (alte Kuby-Jars mit anderem
Namen, z. B. KubyCore-v2.0.14.jar, werden gelöscht) und, wenn Geyser installiert ist, das Bedrock-Pack und die
Item-Zuordnung in die Geyser-Ordner. Das KubyUI-Pack braucht keinen Upload: das Plugin lädt sein passendes Pack selbst.

Befehle:
  servers                       Server des Kontos mit ID, Name und Status
  plan   --server <ID|Name>     zeigt, was hochgeladen, ersetzt und gelöscht würde (ändert nichts)
  deploy --server <ID|Name>     Server stoppen, Dateien hochladen, wieder starten (wenn er lief)
Optionen für plan/deploy:
  --zip <Pfad>                  diese KubyPlugins.zip statt des Releases "latest"
  --keep-running                Server nicht stoppen (Jars greifen erst beim nächsten Neustart)
  --start                       Server nach dem Hochladen auch starten, wenn er vorher aus war
  --no-bedrock                  Geyser-Dateien weglassen

API-Schlüssel: nie im Code und nie im Chat. Lokal aus der Umgebungsvariable EXAROTON_API_TOKEN (exaroton.com, Konto,
API-Schlüssel). In der Claude-Cloud setzt der Netzwerk-Proxy den gespeicherten Schlüssel für api.exaroton.com selbst
ein; ohne Variable schickt das Skript dann nur einen Platzhalter, den der Proxy ersetzt.
API: https://api.exaroton.com/v1 (Endpunkte wie im offiziellen Client "exaroton" auf npm).
"""
import argparse
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.parse
import urllib.request
import zipfile

API = "https://api.exaroton.com/v1/"
REPO = "luno2110-oss/mcserverpack-download-repo"
JARS = ["KubyCore.jar", "KubySMP.jar", "KubySkyblock.jar", "KubySurvival.jar", "KubyScoreboard.jar", "KubyJR.jar"]
GEYSER = "plugins/Geyser-Spigot"
BEDROCK = {"KubyBedrock.mcpack": GEYSER + "/packs/KubyBedrock.mcpack",
           "KubyBedrock-Items.json": GEYSER + "/custom_mappings/KubyBedrock-Items.json"}
STATUS = {0: "aus", 1: "an", 2: "startet", 3: "stoppt", 4: "startet neu", 5: "speichert", 6: "lädt", 7: "abgestürzt",
          8: "wartet", 9: "zieht um", 10: "bereitet vor"}


class ApiError(RuntimeError):
    pass


def request(path, method="GET", body=None, content_type=None, raw=False):
    token = os.environ.get("EXAROTON_API_TOKEN") or "proxy"   # Platzhalter: der Proxy setzt den echten Schlüssel ein
    req = urllib.request.Request(API + path, data=body, method=method)
    req.add_header("Authorization", "Bearer " + token)
    req.add_header("User-Agent", "kuby-deploy")
    if content_type:
        req.add_header("Content-Type", content_type)
    try:
        with urllib.request.urlopen(req, timeout=300) as r:
            data = r.read()
    except urllib.error.HTTPError as e:
        msg = e.read().decode("utf-8", "replace")[:300]
        if e.code in (401, 403):
            raise ApiError("exaroton lehnt den Schlüssel ab (HTTP %d). Ist der API-Schlüssel gesetzt und gültig? %s" % (e.code, msg))
        raise ApiError("HTTP %d bei %s %s: %s" % (e.code, method, path, msg))
    except urllib.error.URLError as e:
        raise ApiError("api.exaroton.com nicht erreichbar: %s" % e.reason)
    if raw:
        return data
    j = json.loads(data.decode("utf-8") or "{}")
    if j.get("success") is False:
        raise ApiError("%s %s: %s" % (method, path, j.get("error")))
    return j.get("data")


def fpath(p):
    """Pfad für die Datei-Endpunkte: jeder Teil URL-kodiert, Schrägstriche bleiben."""
    return "/".join(urllib.parse.quote(part, safe="") for part in p.split("/"))


def servers():
    return request("servers") or []


def find_server(key):
    lst = servers()
    hit = [s for s in lst if s["id"] == key] or [s for s in lst if s.get("name", "").lower() == key.lower()] \
        or [s for s in lst if key.lower() in (s.get("address", "") + " " + s.get("name", "")).lower()]
    if len(hit) != 1:
        names = ", ".join("%s (%s)" % (s.get("name"), s["id"]) for s in lst) or "keine"
        raise ApiError(("Kein Server passt zu '%s'" if not hit else "Mehrere Server passen zu '%s'") % key
                       + ". Vorhanden: " + names)
    return hit[0]


def status(sid):
    return request("servers/%s" % sid)["status"]


def info(sid, path):
    try:
        return request("servers/%s/files/info/%s" % (sid, fpath(path)))
    except ApiError as e:
        if "HTTP 404" in str(e):
            return None
        raise


def upload(sid, path, data):
    request("servers/%s/files/data/%s" % (sid, fpath(path)), "PUT", data, "application/octet-stream")


def mkdir(sid, path):
    request("servers/%s/files/data/%s" % (sid, fpath(path)), "PUT", b"", "inode/directory")


def delete(sid, path):
    request("servers/%s/files/data/%s" % (sid, fpath(path)), "DELETE")


def wait_for(sid, want, timeout=300):
    end = time.time() + timeout
    while time.time() < end:
        s = status(sid)
        if s in want:
            return s
        time.sleep(4)
    raise ApiError("Server erreicht Status %s nicht in %d s (zuletzt: %s)" % (
        "/".join(STATUS[w] for w in want), timeout, STATUS.get(s, s)))


def latest_zip():
    """KubyPlugins.zip aus dem Release "latest": erst über gh (auch für private Repos), sonst über den öffentlichen Link."""
    tmp = tempfile.mkdtemp(prefix="kuby_deploy_")
    try:
        subprocess.run(["gh", "release", "download", "latest", "-R", REPO, "-p", "KubyPlugins.zip", "-D", tmp, "--clobber"],
                       check=True, capture_output=True, timeout=600)
        with open(os.path.join(tmp, "KubyPlugins.zip"), "rb") as f:
            return f.read(), "gh release latest"
    except (OSError, subprocess.SubprocessError):
        url = "https://github.com/%s/releases/download/latest/KubyPlugins.zip" % REPO
        with urllib.request.urlopen(url, timeout=600) as r:
            return r.read(), url


def load_files(zip_path, bedrock):
    data, src = (open(zip_path, "rb").read(), zip_path) if zip_path else latest_zip()
    z = zipfile.ZipFile(io.BytesIO(data))
    names = set(z.namelist())
    missing = [j for j in JARS if j not in names]
    if missing:
        raise ApiError("In der ZIP fehlen: " + ", ".join(missing))
    files = {"plugins/" + j: z.read(j) for j in JARS}
    if bedrock:
        for n, target in BEDROCK.items():
            if n in names:
                files[target] = z.read(n)
    stand = ""
    if "INSTALLATION.txt" in names:
        m = re.search(r"Stand: Commit (\w+)", z.read("INSTALLATION.txt").decode("utf-8", "replace"))
        stand = m.group(1) if m else ""
    return files, src, stand


def make_plan(sid, files):
    plugins = info(sid, "plugins")
    if not plugins or not plugins.get("isDirectory"):
        raise ApiError("Auf dem Server gibt es keinen Ordner plugins/ (ist es ein Paper-Server?)")
    present = {c["name"]: c for c in (plugins.get("children") or [])}
    geyser = "Geyser-Spigot" in present and present["Geyser-Spigot"].get("isDirectory")
    plan = []
    for path, data in files.items():
        if path.startswith(GEYSER) and not geyser:
            continue
        name = path.split("/")[-1]
        old = present.get(name) if path.count("/") == 1 else info(sid, path)
        plan.append(("ersetzen" if old else "neu", path, len(data), old.get("size") if old else None))
    new_jars = {p.split("/")[-1] for p in files if p.count("/") == 1}
    stale = [n for n, c in present.items() if re.fullmatch(r"Kuby.*\.jar", n) and n not in new_jars and not c.get("isDirectory")]
    return plan, stale, geyser


def show_plan(server, plan, stale, geyser, src, stand):
    print("Server: %s (%s), Status: %s" % (server.get("name"), server["id"], STATUS.get(server["status"], server["status"])))
    print("Quelle: %s%s" % (src, ("  (Commit %s)" % stand) if stand else ""))
    for what, path, size, old in plan:
        note = ""
        if old == size:
            note = "  (vorher gleich groß, Inhalt kann trotzdem neu sein)"
        elif old is not None:
            note = "  (vorher %.1f KB)" % (old / 1024)
        print("  %-9s %-60s %8.1f KB%s" % (what, path, size / 1024, note))
    for n in stale:
        print("  löschen   plugins/%s  (alter Name)" % n)
    if not geyser:
        print("  (kein Geyser-Spigot auf dem Server: Bedrock-Dateien übersprungen)")


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("cmd", choices=["servers", "plan", "deploy"])
    ap.add_argument("--server")
    ap.add_argument("--zip")
    ap.add_argument("--keep-running", action="store_true")
    ap.add_argument("--start", action="store_true")
    ap.add_argument("--no-bedrock", action="store_true")
    a = ap.parse_args()
    try:
        if a.cmd == "servers":
            for s in servers():
                print("%-18s %-28s %-22s %s" % (s["id"], s.get("name"), s.get("address"), STATUS.get(s["status"], s["status"])))
            return 0
        if not a.server:
            ap.error("--server <ID oder Name> fehlt (Liste: servers)")
        server = find_server(a.server)
        sid = server["id"]
        files, src, stand = load_files(a.zip, not a.no_bedrock)
        plan, stale, geyser = make_plan(sid, files)
        show_plan(server, plan, stale, geyser, src, stand)
        if a.cmd == "plan":
            return 0

        was_on = server["status"] in (1, 2, 4, 6, 10)
        if was_on and not a.keep_running:
            print("Stoppe den Server ...")
            if status(sid) != 0:
                request("servers/%s/stop" % sid, "POST")
            wait_for(sid, {0})
        for path in {p.rsplit("/", 1)[0] for _, p, _, _ in plan if p.startswith(GEYSER)}:
            if not info(sid, path):
                mkdir(sid, path)
        for n in stale:
            print("lösche plugins/%s" % n)
            delete(sid, "plugins/" + n)
        for what, path, size, _ in plan:
            print("lade %s (%.1f KB) ..." % (path, size / 1024))
            upload(sid, path, files[path])
            got = info(sid, path)
            if not got or got.get("size") != size:
                raise ApiError("Prüfung fehlgeschlagen: %s ist auf dem Server %s statt %d Bytes groß" % (
                    path, got.get("size") if got else "nicht vorhanden", size))
        print("Alle %d Dateien hochgeladen und geprüft." % len(plan))
        if (was_on and not a.keep_running) or a.start:
            print("Starte den Server ...")
            request("servers/%s/start" % sid, "POST")
            s = wait_for(sid, {1, 7}, timeout=600)
            print("Server ist %s." % STATUS[s])
            if s == 7:
                print("Achtung: abgestürzt. Das Log steht im exaroton-Panel (Konsole).")
                return 2
            log = request("servers/%s/logs" % sid) or {}
            content = log.get("content") or ""
            m = re.search(r"Bukkit plugins \((\d+)\)", content)
            if m:
                print("Log: Bukkit plugins (%s)" % m.group(1))
            for line in content.splitlines():
                if re.search(r"(?i)error.*kuby|kuby.*(error|exception)", line):
                    print("Log-Fehler: " + line[:200])
        elif a.keep_running:
            print("Server läuft weiter, die neuen Jars greifen beim nächsten Neustart.")
        return 0
    except ApiError as e:
        print("Fehler: %s" % e, file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
