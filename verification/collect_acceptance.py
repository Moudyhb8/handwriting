"""Collect the synthetic Android results after running AcceptanceTest via am instrument."""
import os
from pathlib import Path
import shutil
import subprocess
import pymupdf as pdf

root = Path(__file__).resolve().parent
adb = shutil.which("adb") or str(Path(os.environ["LOCALAPPDATA"])/"Android/Sdk/platform-tools/adb.exe")
out = root / "Vergleich"
out.mkdir(exist_ok=True)
names = ["Flow", "Layout"]
styles = ["Fest", "Proben", "Natuerlich"]
for name in [f"{mode}-{style}.pdf" for mode in names for style in styles] + [
        "comparison.csv", "timings.txt", "pages24-output.pdf"]:
    data = subprocess.check_output([adb, "exec-out", "run-as", "com.handscript.app.debug",
                                    "cat", "cache/exports/" + name])
    assert data and (not name.endswith(".pdf") or data.startswith(b"%PDF-")), name
    (out / name).write_bytes(data)

doc = pdf.open()
for mode, title in zip(names, ["Freier Umbruch", "Originalpositionen"]):
    page = doc.new_page(width=595, height=520)
    page.insert_text((32,45),title,fontsize=23,fontname="hebo",color=(.08,.12,.23))
    page.insert_text((32,71),"Synthetische Schrift   /   Demo.pdf   /   gleicher Text und Seed",fontsize=11)
    for i, (style, label) in enumerate(zip(styles, ["Eine feste Form", "Mehrere Proben", "Mehrere Proben mit Variation"])):
        top = 100+132*i
        page.draw_line((32,top),(563,top),color=(.84,.86,.93))
        page.insert_text((32,top+24),label,fontname="hebo",fontsize=13,color=(.22,.28,.7))
        with pdf.open(out / f"{mode}-{style}.pdf") as src:
            clip = pdf.Rect(0,30,595,118)
            page.show_pdf_page(pdf.Rect(0,top+29,595,top+117),src,0,clip=clip)
(root / "Schriftvergleich.pdf").write_bytes(doc.tobytes(garbage=4, deflate=True))
print((out / "comparison.csv").read_text(), (out/"timings.txt").read_text())
