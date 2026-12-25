"""Zeichnet das Bug-Menü mit dem Code des Entwurfs (Edge ohne Fenster): python ausgabe.py <ui-Ordner des Archivs> <Zielordner>,
danach tools/build_ui2_bug.py aufnehmen <Zielordner>. Das Browser-Profil liegt im Zielordner."""
import base64, http.server, json, os, subprocess, sys, threading, urllib.parse, time, tempfile
ui, out = os.path.abspath(sys.argv[1]), os.path.abspath(sys.argv[2]); os.makedirs(out, exist_ok=True)
here = os.path.dirname(os.path.abspath(__file__))
SRC = ['canvas','state','interface','pages','landscape','air','garden','streamers','meadow','dusk','effects','detail','app']
rd = lambda p: open(p, encoding='utf-8').read()
skip = {'box.png','bugs_top3.png','skin_blue.png','skin_green.png','skin_red.png','skin_violet.png'}
data = {f[:-4]: 'data:image/png;base64,'+base64.b64encode(open(os.path.join(ui,'assets',f),'rb').read()).decode() for f in sorted(os.listdir(os.path.join(ui,'assets'))) if f.endswith('.png') and f not in skip}
book = {'metrics': json.loads(rd(os.path.join(ui,'metrics.json'))), **json.loads(rd(os.path.join(ui,'config.json')))}
html = rd(os.path.join(ui,'frame.html')).replace('__DATA__', json.dumps(data)).replace('__BOOK__', json.dumps(book)).replace('__JS__', '\n'.join(rd(os.path.join(ui,s+'.js')) for s in SRC))
html = html.replace('</body>', '<script>'+rd(os.path.join(here,'ausgabe.js'))+'</script></body>')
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
