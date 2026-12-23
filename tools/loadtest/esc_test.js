// Menü-Tasten-Test mit einem echten Netzwerk-Spieler: ESC geht eine Seite zurück, Shift + ESC schließt ganz (Dialoge und
// Truhen-Menüs, siehe EscKey.java), Linksklick ins Leere sortiert die offene Kiste (ChestSortListener.java).
// Der Bot verhält sich wie der Client 1.21.11: ESC schließt das Fenster selbst und schickt nur den Knopf unten (Dialog)
// oder „Fenster zu“ (Truhe); ist Shift gedrückt, kommt sie im nächsten Tick als player_input.
// Aufruf: node esc_test.js   (Umgebung: HOST, PORT, MC_VERSION). Ausgabe: Zeilen „ESC-TEST OK|FEHLER …“.
const mineflayer = require('mineflayer');
const nbt = require('prismarine-nbt');

const bot = mineflayer.createBot({ host: process.env.HOST || '127.0.0.1', port: +(process.env.PORT || 25565), username: 'EscTest',
  version: process.env.MC_VERSION || false, auth: 'offline', locale: 'de_DE', hideErrors: false });
const c = bot._client;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let errors = 0, dialog = null, shows = 0, clears = 0;
const check = (ok, what) => { if (!ok) errors++; console.log('ESC-TEST ' + (ok ? 'OK ' : 'FEHLER ') + what); };

// ---------- Dialoge lesen ----------
const plain = (t) => t == null ? '' : typeof t === 'string' ? t : Array.isArray(t) ? t.map(plain).join('')
  : (t.text || '') + (t.extra ? plain(t.extra) : '');
c.on('show_dialog', (packet) => {
  const raw = packet.dialog && packet.dialog.data ? packet.dialog.data : packet.dialog;
  dialog = nbt.simplify(raw);
  dialog.raw = raw.value;
  shows++;
});
c.on('clear_dialog', () => { clears++; dialog = null; });
const title = () => dialog ? plain(dialog.title).trim() : '-';

/** Klickbare Flächen im Körper: [{ token, hover }]. */
function regions(d) {
  const out = [];
  const walk = (o) => {
    if (!o || typeof o !== 'object') return;
    if (Array.isArray(o)) { o.forEach(walk); return; }
    const k = o.click_event;
    if (k && k.id === 'kuby:ui' && !out.some((r) => r.token === k.payload)) {
      out.push({ token: k.payload, hover: o.hover_event ? plain(o.hover_event.value) : '' });
    }
    Object.values(o).forEach(walk);
  };
  walk(d.body);
  return out;
}
// Paket selbst schreiben: der NBT-Teil steht mit seiner Länge davor, das kennt die Bibliothek (noch) nicht
function varint(n) { const b = []; do { let x = n & 127; n >>>= 7; if (n) x |= 128; b.push(x); } while (n); return Buffer.from(b); }
function packetId(name) {
  const t = require('minecraft-data')(bot.version).protocol.play.toServer.types.packet[1][0].type[1].mappings;
  return +Object.entries(t).find(([, v]) => v === name)[0];
}
function send(id, value) {
  const data = nbt.protos.big.createPacketBuffer('anonymousNbt', value);
  const key = Buffer.from(id, 'utf8');
  c.writeRaw(Buffer.concat([varint(packetId('custom_click_action')), varint(key.length), key, varint(data.length), data]));
}
const region = (r) => send('kuby:ui', { type: 'string', value: r.token });

/** Was ESC im Client auslöst: Bestätigung = Nein, eine Meldung = ihr Knopf, sonst der Knopf unten; null = nichts. */
function escAction(d) {
  const t = String(d.type).replace('minecraft:', '');
  const key = t === 'confirmation' ? 'no' : t === 'notice' ? 'action' : 'exit_action';
  if (!d[key] || !d[key].action) return null;
  return { id: d[key].action.id, additions: d.raw[key].value.action.value.additions || { type: 'compound', value: {} } };
}
const shift = (on) => c.write('player_input', { inputs: { forward: false, backward: false, left: false, right: false, jump: false, shift: on, sprint: false } });
function esc(withShift, delay = 50) {
  const a = dialog && escAction(dialog);
  dialog = null;
  if (a) send(a.id, a.additions);
  if (withShift) { setTimeout(() => shift(true), delay); setTimeout(() => shift(false), delay + 400); }
}
async function command(cmd) {
  dialog = null;
  bot.chat(cmd);
  for (let i = 0; i < 40 && !dialog && !bot.currentWindow; i++) await sleep(50);
  await sleep(1200);                       // Öffnen-Animation abwarten
  return dialog;
}

async function dialogs() {
  if (!await command('/menu')) { check(false, 'Hauptmenü öffnet sich nicht'); return; }
  const main = title();
  console.log('ESC-TEST Info Hauptmenü „' + main + '“, ' + regions(dialog).length + ' Flächen, Typ ' + dialog.type);
  check(!!escAction(dialog), 'Hauptmenü hat einen Knopf für ESC');
  let sub = null, tested = 0;
  for (const r of regions(dialog).slice(0, 40)) {
    if (tested >= 8) break;
    if (!dialog || title() !== main) await command('/menu');
    const now = regions(dialog).find((x) => x.hover === r.hover);
    if (!now) continue;
    region(now);
    await sleep(1500);
    if (bot.currentWindow) { c.write('close_window', { windowId: bot.currentWindow.id }); bot.closeWindow(bot.currentWindow); await sleep(600); continue; }
    if (!dialog || title() === main) continue;
    const name = title();
    tested++;
    if (!escAction(dialog)) { check(false, '„' + name + '“ hat keinen Knopf für ESC'); continue; }
    sub = r.hover;
    esc(false);
    await sleep(900);
    check(title() === main, '„' + name + '“: ESC führt zu „' + title() + '“');
  }
  check(tested >= 3, tested + ' Unterseiten geprüft');
  if (!sub) return;
  const open = async () => {
    await command('/menu');
    region(regions(dialog).find((x) => x.hover === sub));
    await sleep(1500);
  };
  for (const [delay, wait] of [[5, 1200], [50, 1200], [90, 1200], [350, 1500]]) {
    await open();
    const n = shows;
    esc(true, delay);
    await sleep(wait);
    check(!dialog, 'Shift + ESC (Taste nach ' + delay + ' ms) schließt ganz' + (shows > n ? ', Menü war kurz zu sehen' : ''));
  }
  await command('/menu');
  esc(false);
  await sleep(1000);
  check(!dialog, 'ESC im Hauptmenü schließt');
  // hohe Fenster ohne Knopf unten: der Server merkt das Schließen daran, dass sich der Spieler wieder umsieht
  for (const withShift of [false, true]) {
    const d = await command('/hilfe heiraten');
    if (!d) { check(false, '/hilfe heiraten öffnet sich nicht'); break; }
    const topics = regions(d).length;
    if (escAction(d)) console.log('ESC-TEST Info /hilfe heiraten hat doch einen Knopf unten');
    const n = shows;
    await sleep(700);
    check(shows === n && dialog, 'hohes Fenster bleibt offen, solange nichts passiert');
    esc(withShift);
    await sleep(120);
    await bot.look(bot.entity.yaw + 1, 0, true);
    await sleep(1200);
    // die Themen-Übersicht hat viel mehr Flächen als eine Themen-Seite
    const now = dialog ? regions(dialog).length : 0;
    check(withShift ? !dialog : now > topics + 10,
      'hohes Fenster: ' + (withShift ? 'Shift + ESC schließt ganz' : 'ESC und umsehen führt zur Übersicht (' + topics + ' → ' + now + ' Flächen)'));
  }
  // Fenster mit Eingabefeldern: ESC darf nie den Hauptknopf auslösen
  for (const cmd of ['/bug', '/friends', '/support', '/feedback', '/hilfe', '/settings', '/casino hilfe']) {
    const d = await command(cmd);
    if (!d) { console.log('ESC-TEST Info ' + cmd + ': kein Dialog'); continue; }
    const a = escAction(d);
    console.log('ESC-TEST Info ' + cmd + ': „' + title() + '“ ' + d.type + (a ? '' : ', ohne Knopf für ESC'));
    check(!String(d.type).includes('notice'), cmd + ': ESC löst nicht den Hauptknopf aus');
    esc(true);
    await sleep(900);
    check(!dialog, cmd + ': Shift + ESC schließt');
  }
}

async function menus() {
  // Titel sind Bilder aus dem Pack: Menüs am Inhalt unterscheiden (Größe und Items der oberen Fächer)
  const winTitle = () => {
    const w = bot.currentWindow;
    if (!w) return '-';
    const items = w.slots.slice(0, w.inventoryStart).map((i, n) => i ? n + ':' + i.name : null).filter(Boolean);
    return w.inventoryStart + ' Fächer, ' + items.length + ' Items, ' + items.slice(9, 14).join(' ');
  };
  await command('/kadmin truhe');
  if (!bot.currentWindow) { check(false, 'Admin-Panel öffnet sich nicht'); return; }
  const top = winTitle();
  const enter = async () => {
    await bot.clickWindow(28, 0, 0).catch(() => {});
    await sleep(800);
  };
  const close = (withShift) => {
    bot.closeWindow(bot.currentWindow);    // schickt „Fenster zu“ wie ESC
    if (withShift) { setTimeout(() => shift(true), 40); setTimeout(() => shift(false), 400); }
  };
  await enter();
  const second = winTitle();
  check(second !== top && second !== '-', 'Admin-Panel „' + top + '“ → „' + second + '“');
  close(false);
  await sleep(900);
  check(winTitle() === top, 'Truhen-Menü: ESC führt zu „' + winTitle() + '“');
  await enter();
  close(true);
  await sleep(1200);
  check(!bot.currentWindow, 'Truhen-Menü: Shift + ESC schließt ganz');
  await command('/kadmin truhe');
  close(false);
  await sleep(900);
  check(!bot.currentWindow, 'Truhen-Menü: ESC auf der ersten Seite schließt');
}

async function chest(kind) {
  const p = bot.entity.position.floored().offset(1, 0, 1);
  const items = [[3, 'stone', 40], [9, 'bread', 5], [14, 'stone', 40], [20, 'diamond', 3], [26, 'bread', 4]]
    .map(([s, id, n]) => '{Slot:' + s + 'b,id:' + id + ',count:' + n + '}').join(',');
  bot.chat('/setblock ' + p.x + ' ' + p.y + ' ' + p.z + ' ' + kind + '{Items:[' + items + ']}');
  await sleep(800);
  let w = null;
  try { w = await bot.openContainer(bot.blockAt(p)); } catch (e) { check(false, kind + ': öffnet sich nicht (' + e.message + ')'); return; }
  await sleep(300);
  const show = () => w.slots.slice(0, 27).map((i) => i ? i.name + 'x' + i.count : null);
  const list = () => show().filter(Boolean).join(' ');
  const before = list();
  c.write('window_click', { windowId: w.id, stateId: w.stateId ?? 0, slot: -999, mouseButton: 1, mode: 4, changedSlots: [], cursorItem: undefined });
  await sleep(500);
  check(list() === before, kind + ': Rechtsklick ins Leere ändert nichts');
  c.write('window_click', { windowId: w.id, stateId: w.stateId ?? 0, slot: -999, mouseButton: 0, mode: 4, changedSlots: [], cursorItem: undefined });
  await sleep(700);
  const s = show();
  check(s.slice(0, 5).every(Boolean) === false && s.slice(0, 4).every(Boolean) && s.slice(4).every((x) => !x)
    && [...s.slice(0, 4)].sort().join(' ') === 'breadx9 diamondx3 stonex16 stonex64', kind + ': sortiert zu ' + list());
  bot.closeWindow(w);
  await sleep(400);
  bot.chat('/setblock ' + p.x + ' ' + p.y + ' ' + p.z + ' air');
}

bot.once('spawn', async () => {
  try {
    await sleep(4000);
    bot.chat('/einfuehrung ueberspringen');
    await sleep(2500);
    esc(true);
    await sleep(800);
    await dialogs();
    await menus();
    bot.chat('/gamemode creative');
    await sleep(500);
    await chest('chest');
    await chest('barrel');
  } catch (e) {
    check(false, 'Abbruch: ' + (e.stack || e));
  }
  console.log('ESC-TEST ENDE ' + errors + ' Fehler');
  bot.quit();
  setTimeout(() => process.exit(errors ? 1 : 0), 500);
});
bot.on('kicked', (r) => { check(false, 'Kick: ' + JSON.stringify(r).slice(0, 300)); process.exit(1); });
bot.on('error', (e) => console.log('ESC-TEST Info Verbindung: ' + e));
setTimeout(() => { check(false, 'nach 150 s nicht fertig'); process.exit(1); }, 150000);
