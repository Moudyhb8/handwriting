"""Capture offline layout evidence. Use the existing synthetic Android 10 user only."""
from pathlib import Path
import sys
import json
import re
import time
from PIL import Image

pm = Path(__file__).resolve().parents[2]
qa = pm / "test-results/continuation"
grid = {
    # Home number, configuration, library, example and preview.
    "60-small": ("720x1280", 360, "1.0", "no", None, None, None),
    "61-dark": ("1080x2400", 420, "1.0", "yes", "68-dark-library", None, None),
    "62-tablet": ("1600x2560", 320, "1.0", "no", "63-tablet-library", "64-tablet-example", "65-tablet-preview"),
    "66-font140": ("1080x2400", 420, "1.4", "no", "69-font140-library", None, None),
    "67-small140": ("720x1280", 360, "1.4", "no", None, None, None),
    "70-phone916": ("1080x1920", 420, "1.0", "no", "71-phone916-library", "72-phone916-example", "73-phone916-preview")
}
if __name__ != "__main__" or sys.flags.optimize or sys.argv[1:2] != ["--synthetic"]:
    raise SystemExit("Use --synthetic and optionally one or more home configuration names.")
selected = sys.argv[2:] or list(grid)
assert all(key in grid for key in selected)
assert (qa / "android-final.txt").exists()
import audit as a
a.guard()
assert a.user == "10"
version = a.sh("dumpsys", "package", a.pkg)
assert re.search(r"\bversionCode=8\b", version)
assert re.search(r"\bversionName=1\.0\.0\b", version)

def state():
    return dict(
        size=a.sh("wm", "size"), density=a.sh("wm", "density"),
        font=a.sh("settings","--user",a.user,"get","system","font_scale"),
        dark=a.sh("cmd","uimode","night").split()[-1],
        locale=a.sh("cmd","locale","get-app-locales",a.pkg,"--user",a.user).split("[")[-1].rstrip("]")
    )

def configure(size, density, font, dark):
    a.guard()
    a.sh("wm", "size", size)
    a.sh("wm", "density", str(density))
    a.sh("settings", "--user", a.user, "put", "system", "font_scale", font)
    a.sh("cmd", "uimode", "night", dark)
    time.sleep(.8)

def capture(name, label):
    a.shot(tag+"-"+name, label)
    meta = json.loads((qa/(tag+"-"+name+".json")).read_text("utf8"))
    assert [meta[k] for k in ("size","density","font","dark")] == list(grid[home][:4])
    with Image.open(a.out/(tag+"-"+name+".png")) as image:
        assert image.size == tuple(map(int, meta["size"].split("x")))
    record=dict(name=tag+"-"+name,sha256=meta["checksum"])
    if name==home:
        primary = a.option("Getippte PDF wählen|Choose typed PDF")
        record["primaryVisible"] = primary is not None
        if primary is not None:
            record["primaryBounds"] = a.bounds(primary)
        record["profileVisible"] = a.option("Meine Schrift") is not None
        print(record["name"],"primary",record["primaryVisible"],"profile",record["profileVisible"], flush=True)
    records.append(record)

initial = state()
assert "Override" not in initial["size"] and "Override" not in initial["density"]
assert initial["font"] in ("1","1.0") and initial["dark"] in ("custom_bedtime","yes","no","auto")
assert initial["locale"] in ("de","en","")
records = []
print("initial",initial,flush=True)
try:
    for home in selected:
        size, density, font, dark, library, example, preview = grid[home]
        configure(size, density, font, dark)
        for tag in ("EN", "DE"):
            a.launch(tag.lower())
            capture(home, "Meine Dokumente" if tag == "DE" else "My documents")
            if library:
                a.hit("Meine Dokumente|My documents")
                capture(library, "Beispiel ansehen|View example")
            if example:
                a.hit("Beispiel ansehen|View example")
                capture(example, "Vorher und nachher|Before and after")
                a.key(4)
            if preview:
                a.hit("Der Wasserkreislauf")
                capture(preview, "PDF speichern|Save PDF")
finally:
    configure("reset", "reset", initial["font"], initial["dark"])
    a.sh("cmd","locale","set-app-locales",a.pkg,"--user",a.user,"--locales",initial["locale"] or "de")
    a.launch()
    final=state()
    assert final == dict(initial,locale=initial["locale"] or "de"),final
    print("restored",final,flush=True)
if selected==list(grid):
    assert len(records)==28
    (qa/"release-grid.json").write_text(json.dumps(dict(before=initial,after=final,records=records), indent=2)+"\n","utf8")
