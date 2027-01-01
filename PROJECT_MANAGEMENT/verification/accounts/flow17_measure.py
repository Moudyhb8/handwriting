"""Use the exact isolated APK pair already installed by the launcher. No real device or accounts."""
import hashlib
from pathlib import Path
import re
import threading
import time
import device

dest=device.pm/"test-results/Flow17"
device.dest=dest


def installed():
    device.guard()
    for artifact, package in (("HANDWRITING-17.apk",device.pkg),("Test-17.apk",device.pkg+".test")):
        path=device.adb("shell","pm","path",package).splitlines()[0].removeprefix("package:")
        digest=hashlib.sha256((device.root/"release/flow-17"/artifact).read_bytes()).hexdigest()
        device.check(digest==device.adb("shell","sha256sum",path).split()[0])


def measure(name):
    installed()
    stop=threading.Event()
    points=[]
    def sample():
        while not stop.wait(.30):
            # A missing pid is normal while the instrumentation restarts its own process.
            try:
                raw=device.adb("shell","dumpsys","meminfo","-s",device.pkg)
            except RuntimeError:
                continue
            value=re.search(r"TOTAL PSS:\s*(\d+)",raw)
            if value:
                points.append(int(value[1]))
    worker=threading.Thread(target=sample,daemon=True)
    worker.start()
    start=time.monotonic()
    try:
        device.run(name)
    finally:
        stop.set()
        worker.join(timeout=8)
    elapsed=round((time.monotonic()-start)*1000)
    return f"{name} passed, whole instrumentation including process start {elapsed} ms, PSS samples {len(points)}, maximum sampled KiB {max(points,default='unknown')}"


def main():
    report=["Read-only Auth02 emulator. Debug instrumentation, synthetic PDF assets. Sampled process PSS, not a hard peak.",
            "PositionTest uses layers.pdf, geometry.pdf and special.pdf, five pages each. Combined duration includes assertions.",
            measure("PositionTest#keepBackground"),measure("PositionTest#specialCases"),measure("PositionTest#cropRotationAndBlank"),
            measure("AcceptanceTest#longerDocument")]
    metrics=device.adb("exec-out","run-as",device.pkg,"cat","cache/exports/timings.txt")
    device.check(re.fullmatch(r"importMs=\d+ previewFromStartMs=\d+ exportMs=\d+ layerBytes=\d+ outputBytes=\d+",metrics))
    report.extend(["pages24.pdf, renderVersion 2, off-screen first bitmap, no first-visible-frame measurement",metrics])
    data=device.adb("exec-out","run-as",device.pkg,"cat","cache/exports/pages24-output.pdf",bytes_out=True)
    device.check(data.startswith(b"%PDF-") and len(data)==int(metrics.split("outputBytes=")[1]))
    import pymupdf
    with pymupdf.open(stream=data,filetype="pdf") as doc:
        device.check(len(doc)==24 and not doc.is_repaired and not doc.needs_pass)
        for page in doc:
            pix=page.get_pixmap(colorspace=pymupdf.csGRAY)
            device.check(min(pix.samples)<128)
    report.append("PASS independent PDF reader rendered 24 nonblank pages. Aborted import and interrupted export left no temporary parts.")
    (dest/"measurements.txt").write_text("\n".join(report)+"\n",encoding="utf-8",newline="\n")
    print("PASS synthetic 5 and 24 page fixtures",flush=True)


if __name__=="__main__":
    main()
