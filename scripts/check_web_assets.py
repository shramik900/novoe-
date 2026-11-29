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

# Exercise the real question-bank declarations in Node, without needing a browser.
start = source.find("const QB=")
end = source.find("const olympiadCompetitions=", start)
if start < 0 or end < 0:
    raise SystemExit("Could not locate question-bank declarations for validation")
bank_source = source[start:end]
validation_js = "let grade=5;\\n" + bank_source + r'''
const banks = [["tier", QB], ["grade", GRADE_BANK], ["tatar", TATAR_BANK]];
const issues = [];
let total = 0;
for (const [bankName, bank] of banks) {
  for (const [gradeKey, subjects] of Object.entries(bank)) {
    for (const [subject, questions] of Object.entries(subjects)) {
      for (let i=0; i<questions.length; i++) {
        const q=questions[i]; total++;
        if (!Array.isArray(q) || q.length<4 || q.length>5 || typeof q[0]!=="string" || !q[0].trim() ||
            !Array.isArray(q[1]) || q[1].length!==4 || new Set(q[1]).size!==4 ||
            !q[1].every(x=>typeof x==="string" && x.trim()) || !q[1].includes(q[2]) ||
            !String(q[3]||"").trim() || (q.length===5 && !String(q[4]||"").trim())) {
          issues.push(bankName+"/"+gradeKey+"/"+subject+" question "+(i+1));
        }
      }
    }
  }
}
for (let g=1; g<=11; g++) {
  grade=g;
  const subjects=gradeSubjects[g]||[];
  if (!subjects.length) issues.push("No subjects configured for grade "+g);
  for (const subject of subjects) {
    const questions=qsFor(subject);
    if (!Array.isArray(questions) || !questions.length) issues.push("No question bank for grade "+g+"/"+subject);
  }
}
if (issues.length) { console.error(issues.join("\\n")); process.exit(1); }
console.log("Question banks passed: "+total+" valid stored questions; coverage checked for grades 1–11.");
'''
with tempfile.NamedTemporaryFile("w", suffix=".js", encoding="utf-8") as temp:
    temp.write(validation_js)
    temp.flush()
    result = subprocess.run(["node", temp.name], capture_output=True, text=True)
    if result.returncode:
        raise SystemExit("Question-bank validation failed:\\n" + result.stderr)
    print(result.stdout.strip())
