"""Reproduce the UI checks on the read-only, offline copy launched by Test-Design18.ps1."""
import re
import sys
import struct
import time
import device

out = device.pm / 'test-results/Design18'
out.mkdir(parents=True, exist_ok=True)
device.dest = out


def viewport(name, size, lang):
    device.guard()
    device.adb('shell', 'am', 'force-stop', device.pkg)
    device.adb('shell', 'wm', 'size', size)
    device.adb('shell', 'cmd', 'locale', 'set-app-locales', device.pkg, '--locales', lang)
    time.sleep(2)
    device.record(f'{name} {size} 320dpi {lang}')
    width, height = (900,1920) if size == 'reset' else map(int,size.split('x'))
    captured = set()
    try:
        device.run('Design18Test')
    finally:
        for file in device.adb('shell','run-as',device.pkg,'ls','cache').splitlines():
            match = re.fullmatch(f'design18-{lang}-{width}-([a-z-]+)[.]png', file)
            if match:
                data = device.adb('exec-out','run-as',device.pkg,'cat','cache/'+file,bytes_out=True)
                device.check(data.startswith(b'\x89PNG'))
                device.check(struct.unpack('>II',data[16:24])==(width,height))
                captured.add(match[1])
                (out/f'{name}-{lang}-{match[1]}.png').write_bytes(data)
    device.check(all(shot in captured
                     for shot in ('welcome','intro','home','ready','choices','dark','large','choices-dark','template')))


if __name__ == '__main__':
    device.guard()
    device.check(device.adb('shell','wm','density') == 'Physical density: 320')
    device.check(device.adb('shell','wm','size') == 'Physical size: 900x1920')
    # The read-only Auth02 base can already contain an earlier synthetic test pair.
    # device.install verifies the new installed APK byte for byte.
    (out/'device.txt').write_text('',encoding='utf-8')
    device.install(device.built/'debug/app-debug.apk',device.pkg)
    device.install(device.built/'androidTest/debug/app-debug-androidTest.apk',device.pkg+'.test')
    if '--layout' not in sys.argv:
        device.run('StudioAccessibilityTest')
        device.run('CustomerUiTest')
    viewport('phone','reset','de')
    viewport('compact','640x1420','de')
    viewport('tablet','1800x1600','en')
    count = 9 if '--layout' in sys.argv else 16
    device.record(f'PASS {count} instrumentation tests, three viewports, two languages, no backend')
