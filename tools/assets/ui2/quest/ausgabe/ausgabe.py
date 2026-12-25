"""Zeichnet die beiden Questbanner mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <Archiv> <Zielordner>,
danach tools/build_ui2_quest.py aufnehmen quest <Zielordner>. Das Browser-Profil liegt im Zielordner."""
import base64, http.server, json, os, subprocess, sys, threading, urllib.parse, time, tempfile
ui, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
here = os.path.dirname(os.path.abspath(__file__))
rd = lambda p: open(p, encoding='utf-8').read()
data = {n: 'data:image/png;base64,'+base64.b64encode(open(os.path.join(ui,'assets',n+'.png'),'rb').read()).decode() for n in ('row_trail_66','row_guild_66')}
wind = rd(os.path.join(ui,'ui','wind.js')); kopf = 'return {create,makeCanvas,'
if wind.count(kopf) != 1: raise SystemExit('wind.js sieht anders aus als erwartet')
wind = wind.replace(kopf, 'return {birds,nightLights,pixelStar,grad,create,makeCanvas,')
html = '<!DOCTYPE html><meta charset=utf-8><body><script>const BILD='+json.dumps(data)+';\n'+wind+'\n'+rd(os.path.join(here,'ausgabe.js'))+'</script></body>'
done = threading.Event(); meta = {}; t0 = time.time()
class H(http.server.BaseHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        b = html.encode() if self.path == '/' else b''
        self.send_response(200); self.send_header('Content-Type','text/html; charset=utf-8'); self.send_header('Content-Length', str(len(b))); self.end_headers(); self.wfile.write(b)
    def do_POST(self):
        q = {k: v[0] for k, v in urllib.parse.parse_qs(urllib.parse.urlparse(self.path).query).items()}
        n = int(self.headers.get('Content-Length', 0)); b = self.rfile.read(n) if n else b''
        name = os.path.basename(q.pop('name'))
        if name == 'ende': print('ende %.0f s' % (time.time()-t0)); done.set()
        elif name == 'fehler': print('FEHLER', b.decode()[:1500]); done.set()
        else:
            open(os.path.join(out, name + ('.raw' if name[:2] == 'f_' else '.png')), 'wb').write(b)
            if q: meta[name] = {k: float(v) if '.' in v else int(v) for k, v in q.items()}
        self.send_response(200); self.send_header('Content-Length','0'); self.end_headers()
s = http.server.ThreadingHTTPServer(('127.0.0.1', 0), H); threading.Thread(target=s.serve_forever, daemon=True).start()
p = subprocess.Popen([r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe','--headless=new','--disable-gpu','--no-first-run','--disable-extensions','--force-device-scale-factor=1','--user-data-dir='+os.path.join(out,'..','profil'),'http://127.0.0.1:%d/' % s.server_port], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
ok = done.wait(540); p.terminate()
json.dump(meta, open(os.path.join(out,'meta.json'),'w'), indent=0); print('fertig' if ok else 'Zeit abgelaufen', len(os.listdir(out)))
