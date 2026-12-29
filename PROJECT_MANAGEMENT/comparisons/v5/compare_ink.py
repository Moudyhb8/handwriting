"""Only the four locally generated Android answer sheets and matching assignments."""
import hashlib
from pathlib import Path
import pymupdf as pdf
import numpy as np

base = Path(__file__).parent
out = pdf.open()
for language in ["de", "en"]:
    title = f"structured-{language}"
    digest = lambda path: hashlib.sha256(path.read_bytes()).digest()
    if digest(base/"vorher"/(title+".pdf")) != digest(base/(title+".pdf")):
        raise ValueError("Input PDFs changed")
    page = out.new_page(width=800,height=511)
    page.insert_text((32,36),"Stiftdicke bei Variablen und Zahlen   /   "+language.upper(),fontsize=18,fontname="hebo")
    for x, folder, caption in [(32,base/"vorher","Vorher"), (425,base,"Nachher")]:
        page.insert_text((x,66),caption,fontsize=13,fontname="hebo",color=(.19,.28,.66))
        with pdf.open(folder/(title+"-answers.pdf")) as doc:
            assert len(doc)==1
            rect=pdf.Rect(28,30,371,446)
            image=doc[0].get_pixmap(matrix=pdf.Matrix(2,2),clip=rect)
            image.save(folder/(title+".png"))
            page.show_pdf_page(pdf.Rect(x,76,x+343,492),doc,0,clip=rect)
            screen=doc[0].get_pixmap(matrix=pdf.Matrix(2,2),colorspace=pdf.csGRAY)
            ink=np.frombuffer(screen.samples,np.uint8).reshape(screen.height,screen.width)<120
            y,xs=np.where(ink)
            assert xs.min()>8 and xs.max()<screen.width-8 and y.min()>8 and y.max()<screen.height-8
            print(language,caption,len(xs),"dark pixels")
out.save(base/"Stiftvergleich.pdf",garbage=4,deflate=True)
with pdf.open(base/"Stiftvergleich.pdf") as check:
    assert len(check)==2
    for page in check:
        assert page.get_pixmap().width==800
