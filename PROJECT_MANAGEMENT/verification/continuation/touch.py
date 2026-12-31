from fresh import *
import csv
dest=qa/'touch.csv'
def capture(scene):
 with dest.open('a',encoding='utf-8',newline='') as f:
    w=csv.writer(f,delimiter=';')
    density=int(sh('wm','density').split()[-1])
    for e in nodes():
        if e.get('package')!=pkg or e.get('clickable')!='true' or e.get('enabled')!='true':continue
        txt=next((label(t) for t in e.iter('node') if label(t)),e.get('class'))[:55]
        a,b,c,d=bounds(e)
        if '@' in txt:continue
        w.writerow([scene,txt,round((c-a)*160/density,1),round((d-b)*160/density,1),b,d])
 print(scene,flush=True)
def scroll():
 sh('input','swipe','470','1810','470','1230','465')
 time.sleep(.8)
def local(lang):
 launch(lang)
 capture(lang+' start')
 swipe()
 capture(lang+' scrolled start')
 swipe(True)
 hit('Meine Dokumente|My documents');capture(lang+' docs')
 hit('Der Wasserkreislauf');time.sleep(1)
 capture(lang+' preview')
 hit('Stil ändern|Change style')
 capture(lang+' style top')
 for num in range(3):
    scroll();capture(lang+' style '+str(num+1))
 key(4)
 launch()
 hit('Lokal rechnen|Solve offline',True);capture(lang+' local')
 hit('PDF wählen|Choose PDF');hit('F-Rechnen.pdf',True);time.sleep(2)
 capture(lang+' solved top');scroll();capture(lang+' solved scrolled')
 hit('Details anzeigen|Show details',True);scroll();capture(lang+' details')
if __name__=='__main__':
 dest.write_text('Szene;Beschriftung;Breite_dp;Hoehe_dp;oben_px;unten_px\n','utf-8')
 for lang in ['de','en']:local(lang)
 scroll();capture('en details end')
 hit('Change style');swipe();swipe();swipe();capture('en style end')
 key(4);launch('de')
 hit('Lokal rechnen',True);hit('PDF wählen');hit('F-Rechnen.pdf',True)
 time.sleep(2);scroll();hit('Details anzeigen',True);swipe();swipe();capture('de details end')
