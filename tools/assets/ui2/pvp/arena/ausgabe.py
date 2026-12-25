"""Zerlegt die beiden Arena-Banner mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Archiv> <Zielordner>.
Danach python tools/build_ui2_arena.py uebernehmen <Zielordner>. Die Bilder szene_<Name>_<Sekunden>.png dienen dem Vergleich."""
import http.server, os, subprocess, sys, threading, urllib.parse
archiv, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
code = open(os.path.join(archiv, 'Quelle', 'arena.js'), encoding='utf-8').read()
for alt, neu in (('return function render(', 'makeArena.innen={clean,original,flags,ridge,swags,ice};return function render('),
                 ('rows.push({y,v,strip})', 'rows.push({y,v,strip,left,right})'), ('flags.push({rows,amp,l})', 'flags.push({rows,amp,l,oben:(t+u)*.5,unten:y1})')):
    if code.count(alt) != 1: raise SystemExit('arena.js sieht anders aus als erwartet')
    code = code.replace(alt, neu)
JS = """
(async () => {
 const post = (name, body) => fetch('/ablage?name=' + encodeURIComponent(name), {method: 'POST', body});
 try {
  for (const name of ['Duelle', 'Turnier']) {
   const img = new Image(); img.src = '/Original/' + name + '/Banner.png'; await img.decode();
   const c = document.createElement('canvas'); c.width = img.width; c.height = img.height;
   c.getContext('2d', {willReadFrequently: true}).drawImage(img, 0, 0);
   const render = makeArena(c, name), m = makeArena.innen;
   await post(name + '_clean.raw', m.clean); await post(name + '_original.raw', m.original);
   const flags = m.flags.map(f => ({amp: f.amp, l: f.l, oben: f.oben, unten: f.unten, rows: f.rows.map(r => ({y: r.y, v: r.v, left: r.left, right: r.right, strip: r.strip.map(s => [s.i / 4, s.j / 4, s.x, s.f])}))}));
   await post(name + '.json', JSON.stringify({w: c.width, h: c.height, flags, ridge: Array.from(m.ridge, v => v ?? null), swags: m.swags,
    ice: m.ice.map(i => ({x: i.x, y: i.y, w: i.w, h: i.h, edge: i.edge.filter((_, k) => k % 2 === 0).map(v => v / 4)}))}));
   for (const t of [0, 1, 1.7, 2, 3, 3.9, 5.6, 7.2, 9.1, 11.3, 12.6, 14.8]) {
    const f = render(t * 1000);
    await post('szene_' + name + '_' + t + '.png', await new Promise(r => f.toBlob(r)));
   }
  }
  await post('ende', '');
 } catch (e) { await post('fehler', String(e && e.stack || e)); }
})();
"""
html = '<!doctype html><meta charset="utf-8"><script>' + code + '\n' + JS + '</script>'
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
ok = done.wait(60); p.terminate(); print('fertig' if ok else 'Zeit abgelaufen', len(os.listdir(out)))
