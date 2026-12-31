"""Read the actual Play copy and site. No browser, network or file writes."""
from html.parser import HTMLParser
from pathlib import Path
from struct import unpack

BASE = Path(__file__).resolve().parent

class Page(HTMLParser):
    def __init__(self, path):
        super().__init__()
        self.language = ""
        self.heading = []
        self.text = []
        self.images = set()
        self.path = path
        self.in_heading = False
        self.feed(path.read_text(encoding="utf-8"))
        self.close()

    def handle_starttag(self, name, attrs):
        values = dict(attrs)
        if name == "html":
            self.language = values["lang"]
        if name == "h1":
            self.in_heading = True
        if name == "img":
            image = (self.path.parent / values["src"]).resolve()
            assert image.is_relative_to(BASE.parent) and image.is_file(), image
            self.images.add(image)

    def handle_data(self, data):
        if self.in_heading:
            self.heading.extend(data.split())
        self.text.extend(data.lower().split())

    def handle_endtag(self, name):
        if name == "h1":
            self.in_heading = False

def dimensions(path):
    with path.open("rb") as file:
        header = file.read(24)
    assert header[:8] == b"\x89PNG\r\n\x1a\n", path
    return unpack(">II", header[16:24])

def check(lang):
    de = lang == "de"
    site = Page(BASE / "site" / ("index.html" if de else "en.html"))
    store = BASE / ("play-" + lang)
    feature = Page(store / "feature.html")
    assert lang == site.language == feature.language
    assert " ".join(site.heading) == " ".join(feature.heading) == (
        "Deine PDF. Deine Schrift." if de else "Your PDF. Your writing.")
    assert dimensions(store / "feature.png") == (1024,500)
    device = BASE.parent / "screenshots" / "FULL_APP_AUDIT"
    sources = [device / (lang.upper() + "-" + suffix + ".png") for suffix in
               ("10-start","21-example","40-preview","20-library","30-solver")]
    for image in sources:
        assert image in site.images and dimensions(image) == (1080,2400), image
    assert feature.images == {BASE / "site" / "icon.svg", sources[1]} <= site.images
    assert dimensions(BASE / "play-icon.png") == (512,512)
    copy = {item.stem: item.read_text(encoding="utf8").strip() for item in store.glob("*.txt")}
    assert copy["title"].startswith("Handwriting")
    assert "pdf" in copy["short"].lower()
    full = copy["full"].lower()
    page = " ".join(site.text)
    terms = (("handschrift","handschrift"),("vorlage","vorlage"),("markierbarem text","auswählbarem text"),
             ("tintenfarbe","tintenfarbe"),("sechs bilder","sechs fotos"),("bestätigtes konto","bestätigtes konto")) if de else (
             ("handwriting","handwriting"),("template","template"),("selectable text","selectable text"),
             ("ink colour","ink colour"),("six images","six photos"),("confirmed account","confirmed account"))
    for left,right in terms:
        assert left in full and right in page, (lang,left,right)
    for service in ("openai","supabase"):
        assert service in copy["cloud"].lower() and service in page and service not in full
    assert "luna" not in full
    assert copy["preview-15"] == copy["full"] + "\n\n" + copy["cloud"]
    assert len(copy["preview-15"]) <= 4000
    faq=(store / "FAQ.md").read_text("utf8")
    # Keep the older release notes, screenshots and preview text as historical evidence.
    assert "preview-8" in copy and all("1.0.0 (8)" in doc for doc in (copy["notes"], page))
    for doc in (full, page, faq.lower()):
        assert "version 15" in doc
        assert ("beim start" if de else "at startup") in doc
        assert not any(term in doc for term in ("ohne konto", "kein konto", "no account", "without an account"))
    for doc in (copy["notes"],page,copy["cloud"],faq):
        assert "luna" in doc.lower() and ("abo" if de else "subscription") in doc.lower()
    print(lang.upper(), "OK. Shared heading, icon, five audit images, six feature terms and separate cloud text.")
    print(" | ".join(f"{key} {len(copy[key])}" for key in ("title","short","full","notes","cloud")))

if __name__ == "__main__":
    for language in ("de","en"):
        check(language)
