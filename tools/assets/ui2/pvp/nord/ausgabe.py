"""Zerlegt die Nordlicht-Halle („Mein Rang“) mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Zielordner> [podium.js].
Schreibt halle.png (Sprite für den Text-Shader, tools/build_ui2_arena.py) und lage.txt neben dieses Skript. Die Bilder
szene_<Sekunden>.png im Zielordner dienen dem Vergleich, mit podium.js dazu podest_<Sekunden>.png."""
import http.server, json, os, subprocess, sys, threading, urllib.parse
from PIL import Image
hier = os.path.dirname(os.path.abspath(__file__)); out = os.path.abspath(sys.argv[1]); os.makedirs(out, exist_ok=True)
pack = os.path.join(hier, '..', 'pack')
VOR = 'return (ms,particlesOn=true,clothOn=true)=>{'
code = open(os.path.join(hier, 'aurora.js'), encoding='utf-8').read()
if code.count(VOR) != 1: raise SystemExit('aurora.js sieht anders aus als erwartet')
code = code.replace(VOR, 'makeNorth.innen={base,cloth,lights,banks,seeded,skySpans};' + VOR)
podium = open(sys.argv[2], encoding='utf-8').read() if len(sys.argv) > 2 else ''
ZEITEN = [0, 1.3, 2.9, 4.4, 6.1, 7.7, 11.2, 17.5, 23.8, 30.9, 55.3, 101.7]
quelle = {'halle': Image.new('RGBA', (1044, 612)), 'podest': Image.new('RGBA', (1044, 432))}
# Das Bild im Pack fängt 6 Bildpunkte über der Kulisse an (PVP_JOIN in tools/build_ui2_menu.py)
quelle['halle'].paste(Image.open(os.path.join(pack, 'halle.png')).convert('RGBA').crop((0, 6, 1044, 618)))
for i in range(3):
    for j in range(2): quelle['podest'].paste(Image.open(os.path.join(pack, 'podest_%d_%d.png' % (i, j))).convert('RGBA'), (348 * i, 306 * j))
for n, b in quelle.items(): b.save(os.path.join(out, 'quelle_%s.png' % n))
JS = """
const TAU=Math.PI*2,makeCanvas=(w,h)=>{const c=document.createElement('canvas');c.width=w;c.height=h;return c};
(async()=>{
 const post=(name,body)=>fetch('/ablage?name='+encodeURIComponent(name),{method:'POST',body});
 const png=c=>new Promise(r=>c.toBlob(r));
 try{
  const lade=async n=>{const i=new Image();i.src='/quelle_'+n+'.png';await i.decode();const c=makeCanvas(i.width,i.height);c.getContext('2d').drawImage(i,0,0);return c};
  const render=makeNorth(await lade('halle')),m=makeNorth.innen;
  await post('grund.png',await png(m.base.canvas));
  for(const [i,b] of m.banks.entries())await post('wolke'+i+'.png',await png(b));
  for(const [i,c] of m.cloth.entries()){const b=makeCanvas(c.w,c.h);b.getContext('2d').putImageData(new ImageData(c.strip,c.w,c.h),0,0);await post('fahne'+i+'.png',await png(b))}
  await post('teile.json',JSON.stringify({sterne:m.lights,himmel:Array.from({length:226},(_,y)=>m.skySpans(y)),
   rauschen:Array.from({length:428},(_,i)=>[m.seeded(Math.floor(i*.6)),m.seeded(Math.floor(i*.35))])}));
  for(const t of ZEITEN)await post('szene_'+t+'.png',await png(render(t*1000)));
  if(typeof makePodium==='function'){const p=makePodium(await lade('podest'));for(const t of ZEITEN)await post('podest_'+t+'.png',await png(p(t*1000)))}
  await post('ende','');
 }catch(e){await post('fehler',String(e&&e.stack||e))}
})();
"""
html = '<!doctype html><meta charset="utf-8"><script>' + code + '\n' + podium + '\nconst ZEITEN=' + json.dumps(ZEITEN) + ';\n' + JS + '</script>'
done, fehler = threading.Event(), []
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        p = os.path.join(out, os.path.basename(self.path))
        if self.path == '/': b, art = html.encode(), 'text/html; charset=utf-8'
        elif os.path.isfile(p): b, art = open(p, 'rb').read(), 'image/png'
        else: b, art = b'', 'text/plain'
        self.send_response(200); self.send_header('Content-Type', art); self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_POST(self):
        name = os.path.basename(urllib.parse.parse_qs(urllib.parse.urlparse(self.path).query)['name'][0])
        b = self.rfile.read(int(self.headers.get('Content-Length', 0)))
        if name == 'ende': done.set()
        elif name == 'fehler': fehler.append(b.decode()[:1500]); done.set()
        else: open(os.path.join(out, name), 'wb').write(b)
        self.send_response(200); self.send_header('Content-Length', '0'); self.end_headers()
s = http.server.ThreadingHTTPServer(('127.0.0.1', 0), H); threading.Thread(target=s.serve_forever, daemon=True).start()
p = subprocess.Popen([r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe', '--headless=new', '--disable-gpu', '--no-first-run', '--disable-extensions', '--force-device-scale-factor=1', '--force-color-profile=srgb', '--user-data-dir=' + os.path.join(out, '..', 'profil'), 'http://127.0.0.1:%d/' % s.server_port], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
ok = done.wait(80); p.terminate()
if fehler or not ok: raise SystemExit('FEHLER ' + (fehler[0] if fehler else 'Zeit abgelaufen'))

# ---- Sprite: Steuer-Pixel, 324 Reihen Grund (die ersten drei Rahmenreihen des Bilds), Fahnen und Wolken, Rauschen, Sternkarte
teile = json.load(open(os.path.join(out, 'teile.json'), encoding='utf-8'))
still = Image.open(os.path.join(pack, 'halle.png')).convert('RGBA')
grund = Image.open(os.path.join(out, 'grund.png')).convert('RGBA')
BREIT, HOCH, W, H = 1056, 640, 1044, 324
img = Image.new('RGBA', (BREIT, HOCH), (0, 0, 0, 0))
for i, c in enumerate([(255, 5, 216), (128, 255, 0), (11, 0, 0), (W >> 8, W & 255, 36), (H >> 8, H & 255, 2)]): img.putpixel((i, 0), c + (1,))
feld = still.crop((0, 0, W, H)); innen = grund.crop((72, 16, 972, 288)); assert innen.getextrema()[3] == (255, 255)
feld.paste(innen, (72, 22))
for y, stuecke in enumerate(teile['himmel']):        # Deckkraft 254: hier ist Himmel, je Reihe mehrere Abschnitte [von, bis)
    for von, bis in stuecke:
        assert 94 <= von < bis <= 950, (y, von, bis)
        for x in range(von, bis):
            r, g, b, _ = feld.getpixel((x, y + 6)); feld.putpixel((x, y + 6), (r, g, b, 254))
img.paste(feld, (0, 1)); z = 1 + H
for i in (0, 1): img.paste(Image.open(os.path.join(out, 'fahne%d.png' % i)).convert('RGBA'), (53 * i, z))
for i in (0, 1): img.paste(Image.open(os.path.join(out, 'wolke%d.png' % i)).convert('RGBA'), (106, z + 70 * i))
for i, (a, b) in enumerate(teile['rauschen']): img.putpixel((i, z + 140), (round(a * 255), round(b * 255), 0, 255))
# Sternkarte: Rot und Grün der Wert des Sterns, Blau 1 Kern, 2 waagrecht, 4 senkrecht
karte, doppelt = {}, 0
for s in teile['sterne']:
    x, y, v = s['x'], s['y'], s['v']; n = 2 if v > .57 else 1; mein = {}
    for dx in range(n):
        for dy in range(n): mein[x + dx, y + dy] = 1
    if v > .72:
        for k in range(-2, 4): mein[x + k, y] = mein.get((x + k, y), 0) | 2; mein[x, y + k] = mein.get((x, y + k), 0) | 4
    for p_, f in mein.items():
        if not 94 <= p_[0] < 950: continue        # Strahlen am Rand, dort ist nie Himmel
        doppelt += p_ in karte; karte[p_] = (v, f)
oben, unten = min(y for _, y in karte), max(y for _, y in karte); assert z + 141 + unten - oben < HOCH, (oben, unten)
for (x, y), (v, f) in karte.items():
    k = min(65535, round(v * 65536)); img.putpixel((x - 94, z + 141 + y - oben), (k >> 8, k & 255, f, 255))
img.save(os.path.join(hier, 'halle.png'), optimize=True)
open(os.path.join(hier, 'lage.txt'), 'w', encoding='utf-8', newline='\n').write('const ivec2 NORTH_STARS = ivec2(%d, %d);\n' % (oben, unten))
print('Sterne', len(teile['sterne']), 'doppelt belegte Punkte', doppelt, 'Reihen', oben, unten, os.path.getsize(os.path.join(hier, 'halle.png')))
