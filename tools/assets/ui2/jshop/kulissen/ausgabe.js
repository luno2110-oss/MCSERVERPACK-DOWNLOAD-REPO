// Läuft in der Vorschau des Archivs (siehe ausgabe.py): Grundbilder ohne bewegte Teile, freigestellte Teile, Vergleichsbilder.
(async () => {
 const post = (name, body) => fetch('/ablage?name=' + encodeURIComponent(name), {method: 'POST', body});
 const bild = async (name, c) => post(name + '.png', await new Promise(r => c.toBlob(r)));
 try {
  for (let i = 0; i < 600 && !document.body.dataset.ready; i++) await new Promise(r => setTimeout(r, 50));
  $('#motion').checked = false; stopFx();
  const liste = [];
  for (const n of ['treasury', 'castle', 'mine', 'ruby', 'frost']) {
   if (n !== 'treasury') TEILE.length = 0;   // die Schatzkammer hat schon die Startseite vorbereitet
   const it = ShopScenery.prepare(n);
   await bild('grund_' + n, it.base);
   let i = 0;
   for (const p of TEILE.slice()) {
    const name = n + '_' + p.art + (p.c ? i++ : '');
    if (p.c) await bild('teil_' + name, p.c);
    liste.push({szene: n, name, art: p.art, x: p.x, y: p.y, w: p.w, h: p.h, extra: p.extra});
   }
   for (const t of ZEITEN) await bild('szene_' + n + '_' + t, it.draw(t));
  }
  // Lore: beide Seitenansichten, vier Bildpunkte je Einheit
  for (const side of [1, -1]) {
   const k = can(28 * 4, 24 * 4), c = k.getContext('2d'); c.scale(4, 4); c.translate(14, 22);
   const shape = (c, p, col) => { c.beginPath(); for (const [x, y] of p) c.lineTo(x, y); c.closePath(); c.fillStyle = col; c.fill(); };
   (function () { /*LORE*/ })();
   await bild('teil_mine_lore' + (side > 0 ? 0 : 1), k);
  }
  const felder = [];
  for (const [m, p] of [['SMP', 'home'], ['Skyblock', 'home'], ['SMP', 'keys'], ['Survival', 'pass'], ['SMP', 'pass'], ['SMP', 'gift'], ['SMP', 'store'], ['SMP', 'ranks']]) {
   $('#mode').value = m; $('#mode').onchange({target: {value: m}}); go(p); stopFx();
   await bild('schirm_' + m + '-' + p, screenEl);
   const fs = ShopScenery.fields;
   for (let i = 0; i < fs.length; i++) {
    const f = fs[i];
    felder.push({ansicht: m + '-' + p, i, name: f.name, x: f.x, y: f.y, w: f.w, h: f.h, dx: f.dx, dy: f.dy, iw: f.iw, ih: f.ih, dim: f.dim});
    await bild('vorn_' + m + '-' + p + '_' + i, f.front);
   }
   for (const t of ZEITEN) { ShopScenery.draw(t); await bild('feld_' + m + '-' + p + '_' + t, atmosphere.canvas); }
  }
  await post('liste.json', JSON.stringify({teile: liste, felder}));
  await post('ende', '');
 } catch (e) { await post('fehler', String(e && e.stack || e)); }
})();
