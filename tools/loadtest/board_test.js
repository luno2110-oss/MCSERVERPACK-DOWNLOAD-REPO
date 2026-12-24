// Tafel-Test mit zwei echten Netzwerk-Spielern (deutsch und englisch) für die Ranglisten in der Welt (BoardService.java):
// gespeicherte Tafel steht nach dem Start da, /kp tafel halbkreis, jeder blättert für sich, Links- und Rechtsklick,
// Weggehen und Wiederkommen ohne doppelte Anzeigen, Anordnung aller zusammen (/kp editor tafeln und /kp tafel alle), Entfernen.
// Vorher bereitgelegt (server-test.yml): Spielzeiten von 25 Spielern und den beiden Bots, eine Tafel in tafeln.yml.
// Aufruf: node board_test.js   (Umgebung: HOST, PORT, MC_VERSION). Ausgabe: Zeilen „TAFEL-TEST OK|FEHLER …“.
const mineflayer = require('mineflayer');
const nbt = require('prismarine-nbt');
const { Vec3 } = require('vec3');

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let errors = 0;
const check = (ok, what) => { if (!ok) errors++; console.log('TAFEL-TEST ' + (ok ? 'OK ' : 'FEHLER ') + what); };
const STAND = [0.5, 200, 0.5], FERN = 3000;

const plain = (t) => t == null ? '' : typeof t === 'string' ? t : Array.isArray(t) ? t.map(plain).join('')
  : (t.text || t[''] || '') + (t.extra ? plain(t.extra) : '');

function join(username, locale) {
  const bot = mineflayer.createBot({ host: process.env.HOST || '127.0.0.1', port: +(process.env.PORT || 25565), username,
    version: process.env.MC_VERSION || false, auth: 'offline', locale, hideErrors: false });
  bot.texts = new Map();
  bot.chatLog = [];
  bot.on('messagestr', (m) => bot.chatLog.push(m));
  bot._client.on('entity_metadata', (packet) => {
    for (const m of packet.metadata) {
      const v = m.value;
      if (v && typeof v === 'object' && v.type && v.value !== undefined && (v.type === 'compound' || v.type === 'string')) {
        bot.texts.set(packet.entityId, plain(nbt.simplify(v)));
      }
    }
  });
  bot.on('kicked', (r) => { check(false, username + ' Kick: ' + JSON.stringify(r).slice(0, 300)); process.exit(1); });
  bot.on('error', (e) => console.log('TAFEL-TEST Info ' + username + ' Verbindung: ' + e));
  // mineflayer meldet sonst immer en_US
  return new Promise((r) => bot.once('spawn', () => { bot.setSettings({ locale }); r(bot); }));
}

const near = (bot, name) => Object.values(bot.entities).filter((e) => e.name === name
  && e.position.distanceTo(new Vec3(...STAND)) < 14);
const shown = (bot) => near(bot, 'text_display').map((e) => bot.texts.get(e.id) || '');
/** Texte des Abschnitts „Dein Platz“. */
const own = (bot) => shown(bot).filter((t) => /DEIN PLATZ|YOUR PLACE/.test(t));
/** Alles, was im Chat stand. */
const texts = (bot) => bot.chatLog;
const sees = (bot, re) => shown(bot).some((t) => re.test(t));
/** Bis zu ms warten, bis die Bedingung stimmt. */
async function until(f, ms = 4000) {
  for (let i = 0; i < ms / 100; i++) { if (f()) return true; await sleep(100); }
  return f();
}
async function goTo(bot, x, y, z) {
  bot.chat('/minecraft:execute in minecraft:overworld run tp @s ' + x + ' ' + y + ' ' + z + ' 0 0');
  await sleep(1500);
}

(async () => {
  const de = await join('TafelDe', 'de_DE'), en = await join('TafelEn', 'en_US');
  await sleep(4000);
  const from = de.entity.position.floored().toString();
  for (const b of [de, en]) b.chat('/einfuehrung ueberspringen');
  await sleep(2500);
  for (const b of [de, en]) { b.chat('/minecraft:gamemode creative'); await sleep(400); b.creative.startFlying(); }
  await goTo(de, ...STAND);
  // Boden unter den Spielern: /fill schlägt fehl, solange die Gegend noch nicht geladen ist, darum wiederholen
  const floor = async (x, z) => {
    const lies = () => { const b = de.blockAt(new Vec3(x, 199, z)); return !!b && b.name === 'barrier'; };
    for (let i = 0; i < 20 && !lies(); i++) {
      de.chat('/minecraft:fill ' + (x - 9) + ' 199 ' + (z - 9) + ' ' + (x + 9) + ' 199 ' + (z + 9) + ' minecraft:barrier');
      await sleep(1000);
      await goTo(de, x + 0.5, 200, z + 0.5);
    }
    check(lies(), 'Boden für die Test-Spieler liegt bei ' + x + ' ' + z);
  };

  // gespeicherte Tafel (tafeln.yml) nach dem Serverstart. Sie steht weit weg vom Start, wo noch nie jemand war: so ist es
  // auch nach einem Neustart für den ersten Spieler, der hinkommt
  await goTo(de, FERN + 0.5, 200, FERN + 0.5);
  const far = () => Object.values(de.entities).filter((e) => e.name === 'text_display');
  let spawned = 0, gone = 0;
  de._client.on('spawn_entity', () => { spawned++; });
  de._client.on('entity_destroy', (p) => { gone += p.entityIds.length; });
  await floor(FERN, FERN);
  const t0 = Date.now(), up = await until(() => far().length > 5, 20000), ms = Date.now() - t0;
  const n0 = de.chatLog.length;
  de.chat('/minecraft:execute if entity @e[type=minecraft:text_display,distance=..30]');
  de.chat('/minecraft:data get entity @e[type=minecraft:text_display,distance=..30,limit=1,sort=nearest] Pos');
  await sleep(1000);
  check(up, 'gespeicherte Tafel steht nach dem Start (' + far().length + ' Anzeigen, nach ' + ms + ' ms, Spieler '
    + de.entity.position.floored() + ', erschienen ' + spawned + ', verschwunden ' + gone + ', Server: '
    + de.chatLog.slice(n0).join(' / ').slice(0, 300) + ', Start ' + from + ')');
  if (!up) {
    await goTo(de, FERN + 200.5, 200, FERN + 0.5);
    await goTo(de, FERN + 0.5, 200, FERN + 0.5);
    await sleep(3000);
    console.log('TAFEL-TEST Info nach Weggehen und Wiederkommen: ' + far().length + ' Anzeigen');
  }
  // der Fehler kam nur bei etwa jedem zweiten Mal: darum noch drei weitere ferne Tafeln, danach wieder abgebaut
  for (const x of [6000, 9000, 12000]) {
    await goTo(de, x + 0.5, 200, x + 0.5);
    const t = Date.now(), ok = await until(() => far().length > 5, 10000);
    check(ok, 'ferne Tafel bei ' + x + ' erscheint (' + far().length + ' Anzeigen, nach ' + (1500 + Date.now() - t) + ' ms)');
    de.chat('/kp tafel waehlen trophaeen-' + x);
    await sleep(300);
    de.chat('/kp tafel entfernen');
    await sleep(500);
  }

  await goTo(de, ...STAND);
  await floor(0, 0);
  await goTo(de, ...STAND);
  await goTo(en, ...STAND);
  de.chat('/kp tafel halbkreis');
  await until(() => sees(de, /Seite 1 \/ 3/) && sees(en, /Page 1 \/ 3/));
  console.log('TAFEL-TEST Info Texte: ' + JSON.stringify(shown(de).filter((t) => t.trim())).slice(0, 1500));
  check(sees(de, /Seite 1 \/ 3/) && !sees(de, /Page \d/), 'deutscher Spieler sieht „Seite 1 / 3“');
  check(sees(en, /Page 1 \/ 3/) && !sees(en, /Seite \d/), 'englischer Spieler sieht „Page 1 / 3“');
  for (const b of [de, en]) {
    const o = own(b);
    check(o.length === 2 && o.every((t) => t.includes(b.username)), b.username + ' sieht unten nur sich selbst (' + o.length + ' Tafeln)');
  }
  check(own(de).some((t) => /26\./.test(t)) && own(en).some((t) => /27\./.test(t)), 'eigener Platz bei der Spielzeit: 26 und 27');
  const full = shown(de).length;
  check(full > 20, 'drei Tafeln stehen (' + full + ' Anzeigen, ' + near(de, 'interaction').length + ' Trefferflächen)');

  // Linksklick aus der Entfernung: Mitte des Knopfs WEITER der Tafel Spielzeit
  const knob = new Vec3(4.40, 201.73, 5.965);
  await de.lookAt(knob, true);
  await sleep(500);
  de.swingArm('right');
  check(await until(() => sees(de, /Seite 2 \/ 3/)), 'Linksklick auf WEITER: Seite 2');
  check(sees(en, /Page 1 \/ 3/), 'der andere Spieler bleibt auf Seite 1');
  check(shown(de).length <= full + 1, 'Blättern hinterlässt keine alte Seite (' + shown(de).length + ')');

  // Rechtsklick auf eine Trefferfläche
  await goTo(de, 2.87, 200, 4.68);
  const hit = near(de, 'interaction').sort((a, b) => a.position.distanceTo(knob) - b.position.distanceTo(knob))[0];
  if (!hit) check(false, 'keine Trefferfläche für den Rechtsklick');
  else {
    const at = hit.position.offset(0, 0.15, 0);
    await de.lookAt(at, true);
    await sleep(500);
    de._client.write('use_entity', { target: hit.id, mouse: 0, hand: 0, sneaking: false });
    check(await until(() => sees(de, /Seite 3 \/ 3/)), 'Rechtsklick auf WEITER: Seite 3');
    await sleep(400);
    de.swingArm('right');
    await sleep(800);
    check(sees(de, /Seite 3 \/ 3/), 'auf der letzten Seite bleibt WEITER ohne Wirkung');
  }

  // weggehen und wiederkommen
  await goTo(de, 200.5, 200, 0.5);
  await goTo(en, 200.5, 200, 0.5);
  check(await until(() => shown(de).length === 0 && shown(en).length === 0), 'weit weg ist nichts mehr da (' + shown(de).length + ')');
  await goTo(de, ...STAND);
  check(await until(() => sees(de, /Seite 1 \/ 3/)), 'nach dem Wiederkommen steht Seite 1 da');
  await sleep(600);
  check(shown(de).length === full, 'keine doppelten Anzeigen: ' + shown(de).length + ' statt ' + full);

  // Rückseite: hinter allen drei Tafeln steht dasselbe andersherum, auch mit der aufgeschlagenen Seite
  const yaws = (bot) => [...new Set(near(bot, 'text_display').map((e) => Math.round(((e.yaw * 180 / Math.PI) % 360 + 360) % 360)))].sort((a, b) => a - b).join(' ');
  const turned = (t) => t.split(' ').map((a) => (+a + 180) % 360).sort((a, b) => a - b).join(' ');
  await de.lookAt(knob, true);
  await sleep(500);
  de.swingArm('right');
  await until(() => sees(de, /Seite 2 \/ 3/));
  const before = yaws(de);
  await goTo(de, 0.5, 200, 12.5);
  check(await until(() => sees(de, /Seite 2 \/ 3/) && shown(de).length === full && yaws(de) === turned(before)),
    'von hinten steht die Rückseite da, Seite 2 bleibt offen (' + shown(de).length + ' Anzeigen, Drehung ' + before + ' -> ' + yaws(de) + ')');
  check(sees(en, /Page 1 \/ 3/) || en.entity.position.x > 100, 'der andere Spieler merkt davon nichts');
  await goTo(de, ...STAND);
  check(await until(() => shown(de).length === full && yaws(de) === before), 'wieder vorn: Vorderseite, nichts doppelt (' + shown(de).length + ')');

  // alle zusammen: Radius, Größe, Reihe; geprüft wird, wo die Anzeigen danach stehen
  const spots = (bot) => {
    const by = new Map();
    for (const e of Object.values(bot.entities)) {
      if (e.name !== 'text_display' || e.position.distanceTo(new Vec3(...STAND)) > 40) continue;
      by.set(e.position.x.toFixed(1) + ' ' + e.position.z.toFixed(1), e.position);
    }
    return [...by.values()].sort((a, b) => b.x - a.x);
  };
  const flat = (p) => Math.hypot(p.x - 0.5, p.z - 0.5);
  const all = async (cmd, ok, what) => {
    de.chat('/kp tafel alle ' + cmd);
    const good = await until(() => { const s = spots(de); return s.length === 3 && ok(s); });
    check(good, what + ' (' + spots(de).map((p) => p.x.toFixed(2) + '/' + p.z.toFixed(2)).join(' ') + ')');
    await sleep(300);
  };
  await all('radius 10', (s) => s.every((p) => Math.abs(flat(p) - 10) < 0.1), 'Radius 10: alle drei 10 Blöcke weg');
  await all('winkel 60', (s) => Math.abs(s[0].x - 0.5 - 10 * Math.sin(Math.PI / 3)) < 0.1, 'Winkel 60 Grad');
  await all('form reihe', (s) => s.every((p) => Math.abs(p.z - 10.5) < 0.1), 'Reihe: alle auf einer Linie');
  await all('abstand 2', (s) => Math.abs(s[0].x - s[1].x - 7.32) < 0.1 && Math.abs(s[1].x - s[2].x - 7.32) < 0.1, 'Abstand 2 Blöcke zwischen den Rändern');
  // eine einzelne verschieben: der Versatz bleibt, bis „ordnen“ kommt
  de.chat('/kp tafel waehlen teams');
  await sleep(300);
  de.chat('/kp tafel vor 1');
  await sleep(500);
  await all('hoch 1', (s) => Math.abs(s[2].z - 9.5) < 0.1 && Math.abs(s[0].z - 10.5) < 0.1 && s.every((p) => Math.abs(p.y - 201.5) < 0.1),
    'alle 1 hoch, die einzeln verschobene bleibt 1 Block weiter vorn');
  await all('ordnen', (s) => s.every((p) => Math.abs(p.z - 10.5) < 0.1), 'Ordnen stellt alle genau auf ihren Platz');
  // das Menü geht auf und die Kategorie kennt die Tafeln
  let menus = 0;
  de._client.on('show_dialog', () => { menus++; });
  de.chat('/kp editor tafeln');
  await sleep(700);
  de.chat('/kp editor tafeln alle');
  await sleep(700);
  check(texts(de).some((t) => /Alle Tafeln zusammen/.test(t)) || menus > 0, 'Editor-Bereich Ranglisten-Tafeln öffnet (' + menus + ' Menüs)');
  de.chat('/kp tafel halbkreis');
  await until(() => near(de, 'text_display').length === full);
  await sleep(600);
  check(shown(de).length === full && spots(de).every((p) => Math.abs(flat(p) - 10) < 0.1), 'Halbkreis übernimmt den Radius 10 (' + shown(de).length + ' Anzeigen)');

  // drehen, dann alle entfernen
  de.chat('/kp tafel waehlen teams');
  await sleep(300);
  de.chat('/kp tafel drehen 45');
  await sleep(1200);
  check(shown(de).length === full, 'nach dem Drehen gleich viele Anzeigen (' + shown(de).length + ')');
  for (const id of ['spielzeit', 'trophaeen', 'teams']) {
    de.chat('/kp tafel waehlen ' + id);
    await sleep(300);
    de.chat('/kp tafel entfernen');
    await sleep(500);
  }
  check(await until(() => near(de, 'text_display').length + near(de, 'interaction').length === 0), 'alles entfernt');
  // für die Prüfung der Datei: eine Tafel bleibt stehen
  de.chat('/kp tafel setzen teams');
  await sleep(800);
  de.quit();
  en.quit();
})().catch((e) => check(false, 'Abbruch: ' + (e.stack || e))).finally(() => {
  console.log('TAFEL-TEST ENDE ' + errors + ' Fehler');
  setTimeout(() => process.exit(errors ? 1 : 0), 500);
});
setTimeout(() => { check(false, 'nach 220 s nicht fertig'); process.exit(1); }, 220000);
