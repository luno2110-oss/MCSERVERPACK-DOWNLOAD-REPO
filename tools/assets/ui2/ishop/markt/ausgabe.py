"""Zerlegt den bewegten Abendmarkt des Itemshops mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Archiv> <Zielordner>.
Danach python tools/build_ui2_kulisse.py markt <Zielordner>. Die Bilder szene_<Sekunden>.png dienen dem Vergleich."""
import http.server, os, subprocess, sys, threading, urllib.parse
archiv, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
html = open(os.path.join(archiv, 'Vorschau.html'), encoding='utf-8').read()
alt = 'return {scene,begin,finish,draw,refresh,zoomUpdate,zoom};'
if html.count(alt) != 1: raise SystemExit('market.js sieht anders aus als erwartet')
html = html.replace(alt, 'return {scene,begin,finish,draw,refresh,zoomUpdate,zoom,innen:()=>({back,sky,fall,pennants,stalls,lights,leaves})};')
JS = """
(async () => {
 const post = (name, body) => fetch('/ablage?name=' + encodeURIComponent(name), {method: 'POST', body});
 const bild = async (name, c) => post(name + '.png', await new Promise(r => c.toBlob(r)));
 try {
  for (let i = 0; i < 600 && !document.body.dataset.ready; i++) await new Promise(r => setTimeout(r, 50));
  Market.scene(0);
  const m = Market.innen(), lagen = {};
  await bild('grund', m.back.canvas); await bild('maske_himmel', m.sky.mask); await bild('maske_wasser', m.fall.mask);
  await bild('wolken', m.sky.cloud);
  for (const [art, l] of [['fahne', m.sky.flags], ['wimpel', m.pennants], ['dach', m.stalls], ['lampe', m.lights], ['laub', m.leaves]])
   for (let i = 0; i < l.length; i++) { lagen[art + i] = [l[i].x, l[i].y, l[i].w, l[i].h]; await bild(art + i, l[i].a); }
  for (const t of [0, 1.7, 3.9, 5.6, 7.2, 9.1, 12.3, 14.8, 18.6, 27.4, 44.9, 58.2]) await bild('szene_' + t, Market.scene(t * 1000));
  await post('lagen.json', JSON.stringify(lagen));
  await post('ende', '');
 } catch (e) { await post('fehler', String(e && e.stack || e)); }
})();
"""
i = html.rindex('</script>')
html = html[:i] + ';\n' + JS + html[i:]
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
