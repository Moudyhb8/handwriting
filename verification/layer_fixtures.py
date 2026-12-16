"""Deterministic inputs. No external documents or fonts."""
import pymupdf as pdf
from pathlib import Path
root=Path(__file__).resolve().parent
assets=root.parent/"android/app/src/androidTest/assets"
doc=pdf.open()
page=doc.new_page(width=480,height=610)
page.draw_rect((0,0,480,100),color=None,fill=(.86,.94,.98))
page.insert_text((38,65),"Wasser und Salz",fontname="hebo",fontsize=26)
page.insert_text((38,142),"Das Wasser fliesst. Es ist nass.",fontsize=15)
for y in (180,220,260):page.draw_line((38,y),(442,y))
for x in (38,250,442):page.draw_line((x,180),(x,260))
for x,y,s in ((52,206,"Stoff"),(264,206,"Masse"),(52,246,"Salz"),(264,246,"15 g")):page.insert_text((x,y),s,fontsize=15)
page.insert_text((38,551),"1   Messung",fontsize=9)
pix=pdf.Pixmap(pdf.csRGB,pdf.IRect(0,0,140,96),0)
pix.set_rect(pix.irect,(42,115,171));pix.set_rect(pdf.IRect(45,28,95,68),(249,224,112))
page.insert_image((38,312,248,456),pixmap=pix)
flat=page.get_pixmap()
page=doc.new_page(width=480,height=610)
page.insert_image(page.rect,pixmap=flat)

page=doc.new_page(width=400,height=500)
page.draw_rect((25,45,370,440),color=(.1,.3,.2))
page.insert_text((82,128),"Salz",fontsize=17.5)
page.set_cropbox(pdf.Rect(20,40,380,460))
page.set_rotation(90)
page=doc.new_page(width=480,height=610)
page.insert_text((38,91),"Klippen",fontsize=25,render_mode=7)
page.draw_rect(page.rect,color=None,fill=(0,0,.7))
small=pdf.open()
small.new_page(width=210,height=80).insert_text((15,40),"Form",fontsize=18)
page=doc.new_page(width=480,height=610)
page.show_pdf_page(pdf.Rect(20,20,230,100),small,0)
page.show_pdf_page(pdf.Rect(20,140,230,220),small,0)
page.insert_text((40,270),"Form",fontsize=20)
data=doc.tobytes(garbage=4,deflate=True,no_new_id=True)
(assets/"layers.pdf").write_bytes(data)
(root/"Ebenen-Eingabe.pdf").write_bytes(data)

# One glyph can stand for several Unicode letters. A private-use mapping is unsafe.
special = pdf.open()
for font, code in (("helv", "FB01"), ("cour", "E000")):
    p = special.new_page(width=400, height=500)
    p.insert_text((40, 100), "A", fontname=font, fontsize=24)
    ref = p.get_fonts()[0][0]
    cmap = special.get_new_xref()
    special.update_object(cmap, "<< >>")
    special.update_stream(cmap, f"""/CIDInit /ProcSet findresource begin
12 dict begin begincmap
/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def
/CMapName /Adobe-Identity-UCS def /CMapType 2 def
1 begincodespacerange <00> <FF> endcodespacerange
1 beginbfchar <41> <{code}> endbfchar
endcmap CMapName currentdict /CMap defineresource pop end end""".encode("ascii"))
    special.xref_set_key(ref, "ToUnicode", f"{cmap} 0 R")
    if font == "helv":
        special.xref_set_key(ref, "Encoding", "<< /Type /Encoding /Differences [65 /fi] >>")
p = special.new_page(width=400, height=500)
p.draw_polyline([(20, 100), (48, 25), (76, 100)], width=5, closePath=False)
p.draw_line((32, 70), (64, 70), width=5)
p = special.new_page(width=400, height=500)
p.insert_text((40, 105), "So sieht es aus. So schreibe ich.", fontsize=16)
content = p.get_contents()[0]
special.update_stream(content, b"q 0 0 9 10 re W n 0 0 25 25 re f Q "+special.xref_stream(content))
p = special.new_page(width=400, height=500)
p.insert_text((40, 105), "So", fontsize=16, morph=(pdf.Point(40,105), pdf.Matrix(22)))
p.set_rotation(270)
(assets/"special.pdf").write_bytes(special.tobytes(garbage=4, deflate=True, no_new_id=True))

scan = pdf.open()
p = scan.new_page(width=480, height=360)
p.insert_text((32, 90), "Das Wasser ist klar.", fontsize=24)
p.insert_text((32, 165), "The water is clear.", fontsize=24)
image = p.get_pixmap(matrix=pdf.Matrix(2,2))
flat_doc = pdf.open()
flat_page = flat_doc.new_page(width=480, height=360)
flat_page.insert_image(flat_page.rect, pixmap=image)
(assets/"ocr.pdf").write_bytes(flat_doc.tobytes(garbage=4, deflate=True, no_new_id=True))
