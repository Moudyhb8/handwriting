"""Render both Android PDFs independently and check the changed rows at 72 and 144 dpi."""
from pathlib import Path
import pymupdf

folder = Path(__file__).resolve().parents[2]/"test-results/Flow17"

def raster(name, zoom):
    with pymupdf.open(folder/(name+".pdf")) as doc:
        assert len(doc)==1 and not doc.needs_pass and not doc.is_repaired
        page=doc[0]
        assert 590<=page.rect.width<=600 and 840<=page.rect.height<=845
        pix=page.get_pixmap(matrix=pymupdf.Matrix(zoom,zoom))
        if zoom==1:
            page.get_pixmap(matrix=pymupdf.Matrix(1.3,1.3),clip=pymupdf.Rect(0,0,page.rect.width,480)).save(folder/(name+".png"))
        return [pix.samples_mv[y*pix.stride:(y+1)*pix.stride].tobytes() for y in range(pix.height)]

for zoom in (1,2):
    before=raster("Vorher",zoom)
    after=raster("Dreisatz",zoom)
    assert len(before)==len(after)
    changes=[y for y,(a,b) in enumerate(zip(before,after)) if a!=b]
    assert len(changes)>30*zoom and 239*zoom<=min(changes)<max(changes)<315*zoom
    print("PASS A4, single page,",72*zoom,"dpi, changed rows",min(changes),max(changes),
          "only within the three changed steps of b. Identical pixels in a, result, c and footer.")
