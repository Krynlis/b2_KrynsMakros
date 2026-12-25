"""Update the download on main before removing older published releases."""

import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import time
from urllib.parse import quote

REPO = "Krynlis/b2_KrynsMakros"
RELEASES = f"repos/{REPO}/releases"
DOWNLOADS = f"https://github.com/{REPO}/releases/download/"
ALIAS = "b2_KrynsMakros.jar"
VERSION = r"[0-9]+(?:\.[0-9]+)+"
JAR = rf"b2_KrynsMakros-({VERSION})\+mc{VERSION}\.jar"


def get(path, *flags):
    return json.loads(subprocess.check_output(["gh", "api", path, *flags]))


def current_build():
    # A release can be published shortly before the upload finishes.
    for attempt in range(13):
        release = get(f"{RELEASES}/latest")
        builds = [a for a in release["assets"] if a["state"] == "uploaded"
                  and re.fullmatch(JAR, a["name"])]
        if builds or attempt == 12:
            break
        time.sleep(10)
    if len(builds) != 1:
        raise SystemExit("Keine eindeutige JAR mit Versionsnummer.")
    asset = builds[0]
    version = re.fullmatch(JAR, asset["name"])[1]
    if release["tag_name"] not in (version, f"v{version}"):
        raise SystemExit("Release und Dateiname haben unterschiedliche Versionen.")
    if not asset.get("digest") or not asset["size"]:
        raise SystemExit("JAR oder Prüfsumme fehlt.")
    return release, asset, version


def keep_legacy_link(release, asset):
    # Preserve the /latest/download/ URL that was shared before versioned buttons.
    def alias(data):
        return next((a for a in data["assets"] if a["name"] == ALIAS), None)

    direct = alias(release)
    if not direct:
        data = subprocess.check_output([
            "gh", "api", f"{RELEASES}/assets/{int(asset['id'])}",
            "-H", "Accept: application/octet-stream",
        ])
        if "sha256:" + hashlib.sha256(data).hexdigest() != asset["digest"]:
            raise SystemExit("Die heruntergeladene JAR hat eine abweichende Prüfsumme.")
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / ALIAS
            path.write_bytes(data)
            subprocess.run(["gh", "release", "upload", release["tag_name"], str(path),
                            "--repo", REPO], check=True)
        direct = alias(get(f"{RELEASES}/{int(release['id'])}"))
    if not direct or direct["state"] != "uploaded" or direct.get("digest") != asset["digest"]:
        raise SystemExit("Der bisherige Direktlink konnte nicht verifiziert werden.")


def update_docs(tag, filename, version):
    readme = Path("README.md")
    guide = Path("docs/Installation.md")
    old_button, = Path("docs").glob("download-*.svg")
    old_version = old_button.stem.removeprefix("download-")
    new_button = Path(f"docs/download-{version}.svg")
    url = f"{DOWNLOADS}{tag}/{quote(filename)}"
    url_pattern = re.escape(DOWNLOADS) + rf"v?{VERSION}/" + JAR.replace(r"\+", r"(?:%2[Bb]|\+)")

    svg = old_button.read_text(encoding="utf-8").replace(f"v{old_version}", f"v{version}")
    if f">v{version}</text>" not in svg:
        raise SystemExit("Versionsnummer im Downloadbutton fehlt.")
    texts = {}
    for page in (readme, guide):
        text = page.read_text(encoding="utf-8")
        text = re.sub(url_pattern, url, text)
        text = re.sub(JAR, filename, text)
        if page == readme:
            text = text.replace(old_button.as_posix(), new_button.as_posix())
            text = text.replace(f"JAR herunterladen · v{old_version}", f"JAR herunterladen · v{version}")
            if f'href="{url}"><img src="{new_button.as_posix()}"' not in text:
                raise SystemExit("Downloadbutton fehlt in der README.")
        if text.count(url) < 2 or filename not in text:
            raise SystemExit(f"Unvollständige Downloadangaben in {page}.")
        texts[page] = text

    for page, text in texts.items():
        page.write_text(text, encoding="utf-8", newline="\n")
    new_button.write_text(svg, encoding="utf-8", newline="\n")
    if old_button != new_button:
        old_button.unlink()
    print(f"Download geprüft: v{version} – {url}", flush=True)


def check_latest(release):
    if get(f"{RELEASES}/latest")["id"] != release["id"]:
        raise SystemExit("Das aktuelle Release hat sich geändert.")


def publish_docs(release, version):
    subprocess.run(["git", "add", "-A", "--", "README.md", "docs/Installation.md",
                    "docs/download-*.svg"], check=True)
    if not subprocess.check_output(["git", "diff", "--cached", "--name-only"]):
        return
    subprocess.run(["git", "-c", "user.name=github-actions[bot]", "-c",
                    "user.email=41898282+github-actions[bot]@users.noreply.github.com",
                    "commit", "-m", f"Download auf v{version} aktualisieren"], check=True)
    check_latest(release)
    subprocess.run(["git", "push", "origin", "HEAD:main"], check=True)


def published(release):
    return release["published_at"], release["id"]


def main():
    if os.environ.get("GITHUB_REPOSITORY") != REPO:
        raise SystemExit("Falsches Repository.")
    latest, asset, version = current_build()
    update_docs(latest["tag_name"], asset["name"], version)
    keep_legacy_link(latest, asset)
    publish_docs(latest, version)

    pages = get(f"{RELEASES}?per_page=100", "--paginate", "--slurp")
    for page in pages:
        for release in page:
            if release["draft"] or not release["published_at"]:
                continue
            if release["id"] == latest["id"] or published(release) >= published(latest):
                continue
            check_latest(latest)
            release_id = int(release["id"])
            subprocess.run(["gh", "api", "--method", "DELETE", f"{RELEASES}/{release_id}"], check=True)
            print(f"Altes Release {release_id} entfernt.", flush=True)


if __name__ == "__main__":
    main()
