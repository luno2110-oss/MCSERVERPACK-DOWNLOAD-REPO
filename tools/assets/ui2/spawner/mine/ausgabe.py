"""Zerlegt die Mine mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Archiv> <Zielordner>. Grundbilder, Lichtkarten
und Laternen kommen danach nach tools/assets/ui2/spawner/mine/ (build_ui2_spawner.py uebernehmen), der Rest sind Vergleichsbilder."""
import base64, http.server, json, os, subprocess, sys, threading, urllib.parse
ui, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
here = os.path.dirname(os.path.abspath(__file__))
rd = lambda p: open(p, encoding='utf-8').read()
KAEFIGE = [('cage_header', 0), ('cage_count', 1), ('cage_0_zombie', 2), ('cage_3_iron_golem', 3), ('cage_2_blaze', 4), ('cage_1_skeleton', 5), ('cage_0_witch', 6), ('cage_0_slime', 7), ('cage_0_chicken', 0)]
ZEITEN = [0, 1.9, 3.6, 5.05, 6.75, 8.4, 9.95, 12.7, 13.9, 15.4]
b64 = lambda *p: 'data:image/png;base64,' + base64.b64encode(open(os.path.join(ui, *p), 'rb').read()).decode()
data = {n: b64('assets', n + '.png') for n in ['mine_90', 'mine_63', 'mine_51'] + [k for k, _ in KAEFIGE]}
data.update({'glut_' + k: b64('glut', k + '.png') for k, _ in KAEFIGE})
mine = rd(os.path.join(ui, 'ui', 'mine.js'))
alt = 'return {base,lamps,facets,'
if mine.count(alt) != 1: raise SystemExit('mine.js sieht anders aus als erwartet')
mine = mine.replace(alt, 'return {iron,timber,base,lamps,facets,')
html = '<!DOCTYPE html><meta charset=utf-8><body><script>const BILD=%s,KAEFIGE=%s,ZEITEN=%s;\n%s\n%s\n%s</script></body>' % (
    json.dumps(data), json.dumps(KAEFIGE), json.dumps(ZEITEN), mine, rd(os.path.join(ui, 'ui', 'glut.js')), rd(os.path.join(here, 'ausgabe.js')))
done = threading.Event()
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        b = html.encode() if self.path == '/' else b''
        self.send_response(200); self.send_header('Content-Type', 'text/html; charset=utf-8'); self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_POST(self):
        name = os.path.basename(urllib.parse.parse_qs(urllib.parse.urlparse(self.path).query)['name'][0])
        n = int(self.headers.get('Content-Length', 0)); b = self.rfile.read(n) if n else b''
        if name == 'ende': done.set()
        elif name == 'fehler': print('FEHLER', b.decode()[:1500]); done.set()
        else: open(os.path.join(out, name if name.endswith('.raw') else name + '.png'), 'wb').write(b)
        self.send_response(200); self.send_header('Content-Length', '0'); self.end_headers()
s = http.server.ThreadingHTTPServer(('127.0.0.1', 0), H); threading.Thread(target=s.serve_forever, daemon=True).start()
p = subprocess.Popen([r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe', '--headless=new', '--disable-gpu', '--no-first-run', '--disable-extensions', '--force-device-scale-factor=1', '--user-data-dir=' + os.path.join(out, '..', 'profil'), 'http://127.0.0.1:%d/' % s.server_port], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
ok = done.wait(100); p.terminate(); print('fertig' if ok else 'Zeit abgelaufen', len(os.listdir(out)))
