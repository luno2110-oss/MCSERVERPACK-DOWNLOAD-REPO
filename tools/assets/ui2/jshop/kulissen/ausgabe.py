"""Zerlegt die bewegten Kulissen des Juwelenshops mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Archiv> <Zielordner>.
Grundbilder und Teile kommen danach mit build_ui2_kulisse.py <Zielordner> nach tools/assets/ui2/jshop/kulissen/, der Rest sind Vergleichsbilder."""
import http.server, os, re, subprocess, sys, threading, urllib.parse
archiv, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
here = os.path.dirname(os.path.abspath(__file__))
rd = lambda p: open(p, encoding='utf-8').read()
ZEITEN = '[0,1.3,2.6,3.9,5.1,6.7,8.2,9.6,11.4,13.7,15.2]'
html = rd(os.path.join(archiv, 'Vorschau.html'))
def ersetze(alt, neu):
    global html
    if html.count(alt) != 1: raise SystemExit('scenery.js sieht anders aus als erwartet: ' + alt[:50])
    html = html.replace(alt, neu)
ersetze('const ShopScenery=', 'const TEILE=[];const ShopScenery=')
ersetze('const silk=ctx(w,h);', "TEILE.push({art:'tuch',x,y,w,h,extra:[amp,phase],c:tex.canvas});const silk=ctx(w,h);")
ersetze('tex.putImageData(mask,0,0);base.putImageData(b,x,y);', "tex.putImageData(mask,0,0);base.putImageData(b,x,y);TEILE.push({art:'wolke',x,y,w,h,extra:[dx,phase,clip],c:tex.canvas});")
ersetze('let m=lamp.getImageData(0,0,w,h).data,', "TEILE.push({art:'laterne',x,y,w,h,extra:[ax,ay,cx,cy,phase,dir],c:lamp.canvas});let m=lamp.getImageData(0,0,w,h).data,")
ersetze('return (c,t)=>{\n   const z=wrap(t-1.6,16)/9.3;', "TEILE.push({art:'schiene',extra:Array.from({length:257},(_,i)=>at(i/256))});\n  return (c,t)=>{\n   const z=wrap(t-1.6,16)/9.3;")
lore = re.search(r"function bar\(x,y,w,h,col\).*?'#cae6d6'\);", html, re.S)[0]
js = rd(os.path.join(here, 'ausgabe.js')).replace('/*LORE*/', lore)
i = html.rindex('</script>')
html = html[:i] + ';const ZEITEN=' + ZEITEN + ';\n' + js + html[i:]
done = threading.Event()
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        p = os.path.normpath(os.path.join(archiv, urllib.parse.unquote(self.path.split('?')[0]).lstrip('/')))
        if self.path == '/': b, art = html.encode(), 'text/html; charset=utf-8'
        elif p.startswith(archiv + os.sep) and os.path.isfile(p): b, art = open(p, 'rb').read(), 'image/png'
        else: b, art = b'', 'text/plain'
        self.send_response(200); self.send_header('Content-Type', art); self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_POST(self):
        name = os.path.basename(urllib.parse.parse_qs(urllib.parse.urlparse(self.path).query)['name'][0])
        n = int(self.headers.get('Content-Length', 0)); b = self.rfile.read(n) if n else b''
        if name == 'ende': done.set()
        elif name == 'fehler': print('FEHLER', b.decode()[:1500]); done.set()
        else: open(os.path.join(out, name), 'wb').write(b)
        self.send_response(200); self.send_header('Content-Length', '0'); self.end_headers()
s = http.server.ThreadingHTTPServer(('127.0.0.1', 0), H); threading.Thread(target=s.serve_forever, daemon=True).start()
p = subprocess.Popen([r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe', '--headless=new', '--disable-gpu', '--no-first-run', '--disable-extensions', '--force-device-scale-factor=1', '--user-data-dir=' + os.path.join(out, '..', 'profil'), 'http://127.0.0.1:%d/' % s.server_port], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
ok = done.wait(200); p.terminate(); print('fertig' if ok else 'Zeit abgelaufen', len(os.listdir(out)))
