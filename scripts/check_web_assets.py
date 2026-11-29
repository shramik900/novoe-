#!/usr/bin/env python3
"""Fast, dependency-free checks for the HTML app bundled into Android."""
from html.parser import HTMLParser
from pathlib import Path
import subprocess
import tempfile

HTML = Path("extracted/znanie3d-android/app/src/main/assets/index.html")

class AppParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.ids = []
        self.scripts = []
        self.in_script = False
        self.current_script = []

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if "id" in attrs:
            self.ids.append(attrs["id"])
        if tag == "script":
            self.in_script = True
            self.current_script = []

    def handle_data(self, data):
        if self.in_script:
            self.current_script.append(data)

    def handle_endtag(self, tag):
        if tag == "script" and self.in_script:
            self.scripts.append("".join(self.current_script))
            self.in_script = False

source = HTML.read_text(encoding="utf-8")
parser = AppParser()
parser.feed(source)
parser.close()

seen = set()
duplicates = sorted({item for item in parser.ids if item in seen or seen.add(item)})
if duplicates:
    raise SystemExit("Duplicate HTML id values: " + ", ".join(duplicates))
if not parser.scripts or not any(script.strip() for script in parser.scripts):
    raise SystemExit("No inline application JavaScript found")
if 'name="viewport"' not in source or "user-scalable=no" in source or "maximum-scale=1" in source:
    raise SystemExit("Viewport must allow users to zoom")
if '<html lang="ru">' not in source:
    raise SystemExit("The document language must be declared as Russian")

for index, script in enumerate(parser.scripts, start=1):
    if not script.strip():
        continue
    with tempfile.NamedTemporaryFile("w", suffix=".js", encoding="utf-8") as temp:
        temp.write(script)
        temp.flush()
        result = subprocess.run(["node", "--check", temp.name], capture_output=True, text=True)
        if result.returncode:
            raise SystemExit(f"JavaScript syntax check failed (script {index}):\n{result.stderr}")

print(f"Web app checks passed: {len(parser.ids)} IDs, {len(parser.scripts)} script block(s), zoom enabled.")
