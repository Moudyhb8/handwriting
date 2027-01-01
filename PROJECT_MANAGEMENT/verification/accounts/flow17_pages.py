"""Inspect the two PDFs made from each synthetic template in the Auth02 lab."""
from hashlib import sha256
from pathlib import Path
import pymupdf

PROJECT=Path(__file__).resolve().parents[3]
RESULT=PROJECT/"PROJECT_MANAGEMENT/test-results/Flow17"
INPUT=PROJECT/"android/app/src/androidTest/assets/flow17.pdf"


def inspect(path):
    raw=path.read_bytes()
    if not raw.startswith(b"%PDF-") or len(raw)<1024:
        raise ValueError("Missing or incomplete PDF")
    with pymupdf.open(stream=raw,filetype="pdf") as doc:
        if doc.is_repaired or doc.needs_pass or len(doc)!=1:
            raise ValueError("Unexpected pages or repair needed")
        page=doc[0]
        pix=page.get_pixmap(matrix=pymupdf.Matrix(1,1),colorspace=pymupdf.csGRAY)
        samples=pix.samples
        dark=sum(px<128 for px in samples)
        if dark<300 or dark>len(samples)//3:
            raise ValueError("Unexpected empty or dark page")
        print(path.name, len(raw), "bytes", pix.width, "x", pix.height, "pt,", dark, "dark pixels")
        if path.parent==RESULT:
            page.get_pixmap().save(path.with_suffix(".png"))
        return sha256(raw).digest(),sha256(samples).digest()


def main():
    source=inspect(INPUT)
    for device in ("phone","tablet"):
        for language in ("de","en"):
            outputs=[inspect(RESULT/f"{device}-{language}-{kind}.pdf") for kind in ("template","convert")]
            for index in range(2):
                if len({item[index] for item in [source,*outputs]})!=3:
                    raise ValueError("Expected distinct source, solution and conversion")
    print("PASS 8 readable, single-page Android PDFs. Each pair distinct from each other and the input in bytes and pixels.")


if __name__=="__main__":
    main()
