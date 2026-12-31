"""Open both synthetic preview drafts after an in-place update. No device file picker."""
from device import guard,adb,pkg,check,record,dest
from touch import shell,nodes,boxes
import csv,time

def action(label,edge=True):
    entries=dict(boxes(nodes()))
    a,b,c,d=entries[label]
    writer.writerow([lang,label,a,b,c,d,c-a,d-b])
    check(c-a>=126 and d-b>=126)
    shell('input','tap',(a+c)//2,d-1 if edge else (b+d)//2)
    time.sleep(.8)

def visit():
    shell('am','force-stop',pkg)
    shell('cmd','locale','set-app-locales',pkg,'--locales',lang)
    shell('am','start','-W','-n',pkg+'/com.handscript.app.MainActivity')
    time.sleep(2)
    shell('input','swipe',441,1900,441,740,500)
    time.sleep(.8)
    table=dict(boxes(nodes()))
    check('Auth Preview' in table)
    name='Preview 1' if lang=='de' else 'Preview 2'
    option=('Optionen für ' if lang=='de' else 'Options for ')+name
    a,b,c,d=table[option]
    writer.writerow([lang,option,a,b,c,d,c-a,d-b])
    check(c-a>=126 and d-b>=126)
    action(name,False)
    style='Stil ändern' if lang=='de' else 'Change style'
    action(style)
    action('Fertig' if lang=='de' else 'Done')
    check(style in dict(boxes(nodes())))
    record('Updated draft, style and done taps in last pixel row OK '+lang+' 420dpi')

if __name__=='__main__':
    guard()
    check(shell('wm','size').startswith('Physical size: 900x1920'))
    check(shell('wm','density').startswith('Physical density: 320'))
    with (dest/'editor-touch.csv').open('w',newline='',encoding='utf8') as out:
        writer=csv.writer(out)
        writer.writerow(['language','label','left','top','right','bottom','width_px','height_px'])
        try:
            shell('wm','size','1080x2400')
            shell('wm','density','420')
            time.sleep(1.5)
            check(shell('wm','density').split()[-1]=='420')
            for lang in ['de','en']:visit()
        finally:
            shell('am','force-stop',pkg)
            shell('wm','size','reset')
            shell('wm','density','reset')
            check(shell('wm','size')=='Physical size: 900x1920')
            check(shell('wm','density')=='Physical density: 320')
