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
  for (let i = 0; i < 80 && !dialog && !bot.currentWindow; i++) await sleep(50);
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
    for (let i = 0; i < 80 && !bot.currentWindow && dialog && title() === main; i++) await sleep(50);
    await sleep(1500);
    if (bot.currentWindow) { c.write('close_window', { windowId: bot.currentWindow.id }); bot.closeWindow(bot.currentWindow); await sleep(600); continue; }
    if (!dialog || title() === main) continue;
    const name = title();
    tested++;
    if (!escAction(dialog)) { check(false, '„' + name + '“ hat keinen Knopf für ESC'); continue; }
    sub = r.hover;
    // ein ausgelasteter Server antwortet auch mal später als nach 0,9 s: bis 4 s warten, die Zeit steht im Ergebnis
    const t0 = Date.now();
    esc(false);
    while (!dialog && Date.now() - t0 < 4000) await sleep(50);
    const ms = Date.now() - t0;
    await sleep(900);
    check(title() === main, '„' + name + '“: ESC führt zu „' + title() + '“ (nach ' + ms + ' ms)');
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
  // vorher ein Menü mit ESC ganz schließen: danach muss ESC in der Truhe trotzdem zurückführen
  await command('/menu');
  esc(false);
  await sleep(900);
  check(!dialog, 'Truhen-Menü: Hauptmenü vorher mit ESC geschlossen');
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
  const t0 = Date.now();
  close(false);
  while (!bot.currentWindow && Date.now() - t0 < 4000) await sleep(50);
  const ms = Date.now() - t0;
  await sleep(900);
  check(winTitle() === top, 'Truhen-Menü: ESC führt zu „' + winTitle() + '“ (nach ' + ms + ' ms)');
  if (!bot.currentWindow) return;
  await enter();
  close(true);
  await sleep(1200);
  check(!bot.currentWindow, 'Truhen-Menü: Shift + ESC schließt ganz');
  await command('/kadmin truhe');
  close(false);
  await sleep(900);
  check(!bot.currentWindow, 'Truhen-Menü: ESC auf der ersten Seite schließt');
}

// ---------- Neue Truhen: Markt, Orders, Abholbox, Anbieten, Verkaufen ----------
/** Klick im offenen Fenster als rohes Paket (button 0 links, 1 rechts; mode 0 normal, 1 mit Shift). */
async function click(slot, button = 0, mode = 0, wait = 900) {
  const w = bot.currentWindow;
  if (!w) return;
  c.write('window_click', { windowId: w.id, stateId: w.stateId ?? 0, slot, mouseButton: button, mode, changedSlots: [], cursorItem: undefined });
  await sleep(wait);
}
/** Eingabefenster bestätigen: der Ja-Knopf mit den Eingaben. */
async function answer(values) {
  const a = dialog && dialog.raw.yes && dialog.raw.yes.value.action.value;
  if (!a) { check(false, 'Eingabefenster fehlt (' + title() + ')'); return; }
  const value = { ...(a.additions ? a.additions.value : {}) };
  for (const [k, v] of Object.entries(values)) value[k] = { type: 'string', value: v };
  dialog = null;
  send(a.id.value, { type: 'compound', value });
  await sleep(1200);
}
async function chests() {
  const size = () => bot.currentWindow ? bot.currentWindow.inventoryStart : 0;
  const at = (n) => { const i = bot.currentWindow && bot.currentWindow.slots[n]; return i ? i.name + 'x' + i.count : null; };
  const find = (name) => bot.currentWindow.slots.findIndex((i, n) => n >= size() && i && i.name === name);
  const count = (name) => bot.inventory.items().filter((i) => i.name === name).reduce((a, i) => a + i.count, 0);
  const shut = async () => { if (bot.currentWindow) bot.closeWindow(bot.currentWindow); await sleep(500); shift(true); await sleep(200); shift(false); await sleep(500); };
  bot.chat('/minecraft:clear');
  await sleep(400);
  bot.chat('/minecraft:give @s diamond 100');
  bot.chat('/minecraft:give @s wooden_sword 20');
  await sleep(800);

  await command('/markt');
  check(size() === 54, 'Markt: Truhe mit ' + size() + ' Fächern');
  check([45, 46, 47, 51, 52, 53].every(at) && ![36, 40, 44, 48, 49, 50].some(at), 'Markt: Leiste mit sechs Knöpfen');
  await click(53);
  check(size() === 36, 'Markt: „Item anbieten“ öffnet das Fenster (' + size() + ' Fächer)');
  // Zu viele Stapel: nur die 18 Felder oben füllen sich, neben der Leiste landet nichts
  for (let i = 0; i < 20; i++) { const n = find('wooden_sword'); if (n < 0) break; await click(n, 0, 1, 150); }
  await sleep(600);
  const swords = bot.currentWindow.slots.slice(0, 36).map((i, n) => i && i.name === 'wooden_sword' ? n : -1).filter((n) => n >= 0);
  check(swords.length === 18 && Math.max(...swords) === 17, 'Anbieten: 18 Felder voll, letztes Feld ' + Math.max(...swords));
  for (const n of [20, 27, 30]) await click(n, 0, 1, 200);
  check(at(20) && at(27) && at(30), 'Anbieten: gesperrte Plätze und Symbole bleiben liegen');
  await click(35, 0, 0, 1500);
  check(count('wooden_sword') === 20, 'Anbieten: Abbrechen gibt alles zurück (' + count('wooden_sword') + ' von 20)');
  check(size() === 54, 'Anbieten: Abbrechen führt zum Markt');
  await click(53);
  await click(find('diamond'), 0, 1);
  await click(31, 0, 0, 1500);
  await answer({ betrag: '500' });
  await command('/markt');
  check(at(0) === 'diamondx64', 'Markt: Angebot steht drin (' + at(0) + ')');
  await click(47);
  check(at(0) === 'diamondx64' && size() === 54, 'Markt: Sortieren lässt das Fenster offen');
  await click(46, 0, 0, 1500);
  await answer({ f0: 'gibtesnicht' });
  check(size() === 54 && !!at(13) && !at(0), 'Markt: Suche ohne Treffer zeigt den Hinweis');
  await click(46, 1);
  check(at(0) === 'diamondx64', 'Markt: Rechtsklick löscht die Suche');
  await click(51);
  check(at(0) === 'diamondx64', 'Markt: „Meine Angebote“');
  await click(0);
  check(!at(0) || at(0) !== 'diamondx64', 'Markt: Angebot zurückgezogen');
  await shut();
  check(count('diamond') === 100, 'Markt: Items wieder da (' + count('diamond') + ' von 100)');

  await command('/sell');
  check(size() === 45, 'Verkaufen: Truhe mit ' + size() + ' Fächern');
  if (size() === 45) {
    const stack = bot.currentWindow.slots[find('diamond')].count;   // welcher Stapel zuerst liegt, ist egal
    await click(find('diamond'), 0, 1);
    await click(find('wooden_sword'), 0, 1);
    check(at(0) === 'diamondx' + stack && !!at(1) && !!at(40), 'Verkaufen: Items liegen drin (' + at(0) + ')');
    await click(40, 0, 0, 1500);
    check(!bot.currentWindow && count('diamond') === 100 - stack, 'Verkaufen: Stapel mit ' + stack + ' weg, ' + count('diamond') + ' Diamanten übrig');
  }

  await command('/orders');
  check(size() === 54 && [45, 46, 47, 51, 52, 53].every(at), 'Orders: Truhe mit Leiste');
  await click(53);
  check(!!at(0) && !!at(35) && !!at(50) && !at(48), 'Neue Order: Auswahl mit nächster Seite');
  await click(50);
  check(!!at(48) && !!at(0), 'Neue Order: Seite 2');
  await click(46, 0, 0, 1500);
  await answer({ f0: 'cobblestone' });
  const pick = bot.currentWindow ? bot.currentWindow.slots.findIndex((i, n) => n < 36 && i && i.name === 'cobblestone') : -1;
  check(pick >= 0, 'Neue Order: Suche findet Bruchstein');
  await click(pick, 0, 0, 1500);
  await answer({ f0: '10', f1: '1' });
  check(at(0) === 'cobblestonex10', 'Orders: eigene Order steht drin (' + at(0) + ')');
  await click(0);
  check(at(0) !== 'cobblestonex10', 'Orders: Order abgebrochen');
  await shut();

  await command('/abholbox');
  check(size() === 54 && [45, 46].every(at) && !at(48), 'Abholbox: Truhe mit Leiste');
  await click(45);
  check(size() === 54, 'Abholbox: „Alles abholen“ lässt das Fenster offen');
  await shut();

  // ---------- Lager: Enderchest und Team-Lager behalten ihren Inhalt, Knöpfe und gesperrte Plätze lassen sich nicht nehmen ----------
  bot.chat('/minecraft:clear');
  await sleep(300);
  bot.chat('/minecraft:give @s diamond 40');
  await sleep(700);
  const storage = async (cmd, name, slots, locked) => {
    await command(cmd);
    check([...slots, locked].every(at), name + ': Truhe mit ' + size() + ' Fächern und Leiste');
    if (!size()) return;
    await click(find('diamond'), 0, 1);
    check(at(0) === 'diamondx40', name + ': Items liegen drin (' + at(0) + ')');
    const own = () => bot.currentWindow.slots.slice(size()).filter(Boolean).length;
    const before = own();
    for (const n of [slots[0], locked]) await click(n, 0, 1, 300);
    check(at(slots[0]) && at(locked) && own() === before, name + ': Knopf und gesperrter Platz bleiben liegen');
    await shut();
    await command(cmd);
    check(at(0) === 'diamondx40', name + ': nach dem Schließen noch da (' + at(0) + ')');
    await click(0, 0, 1);
    await shut();
    check(count('diamond') === 40, name + ': wieder herausgenommen (' + count('diamond') + ' von 40)');
  };
  await storage('/enderchest', 'Enderchest', [45, 46, 53], 44);
  bot.chat('/team create EscTeam');
  await sleep(1200);
  await storage('/team lager', 'Team-Lager', [27, 35], 26);

  // ---------- Server-Shop: überall außer in Survival, /sell geht auch dort ----------
  check(!!await command('/shop'), 'Shop öffnet sich außerhalb von Survival');
  esc(true);
  await sleep(700);
  let said = '';
  const hear = (m) => { said += m + '\n'; };
  bot.on('messagestr', hear);
  bot.chat('/survival');
  await sleep(5000);
  bot.removeListener('messagestr', hear);
  const moved = /(jetzt|now) in Survival/.test(said);
  check(moved, 'Wechsel nach Survival' + (moved ? '' : ': ' + said.trim().slice(0, 200)));
  bot.chat('/einfuehrung ueberspringen');
  await sleep(1500);
  esc(true);
  await sleep(700);
  await command('/shop');
  check(!dialog && !bot.currentWindow, 'Survival: /shop bleibt zu' + (dialog ? ' (offen: ' + title() + ')' : ''));
  esc(true);
  await sleep(500);
  await command('/sell');
  check(size() === 45, 'Survival: /sell öffnet die Truhe (' + size() + ' Fächer)');
  await shut();
  await command('/heads');
  check(size() === 54 && [0, 9, 45, 46, 53].every(at), 'Köpfe: Truhe mit ' + size() + ' Fächern und Leiste');
  await shut();
  check(!bot.currentWindow, 'Truhen: am Ende alles zu');
  bot.chat('/minecraft:clear');
}

async function chest(kind) {
  const p = bot.entity.position.floored().offset(1, 0, 1);
  const items = [[3, 'stone', 40], [9, 'bread', 5], [14, 'stone', 40], [20, 'diamond', 3], [26, 'bread', 4]]
    .map(([s, id, n]) => '{Slot:' + s + 'b,id:' + id + ',count:' + n + '}').join(',');
  // Zufallswelt: Eine Truhe geht nicht auf, wenn ein Block darüber steht (ein Fass schon)
  bot.chat('/setblock ' + p.x + ' ' + (p.y + 1) + ' ' + p.z + ' air');
  await sleep(400);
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
    await chests();
  } catch (e) {
    check(false, 'Abbruch: ' + (e.stack || e));
  }
  console.log('ESC-TEST ENDE ' + errors + ' Fehler');
  bot.quit();
  setTimeout(() => process.exit(errors ? 1 : 0), 500);
});
bot.on('kicked', (r) => { check(false, 'Kick: ' + JSON.stringify(r).slice(0, 300)); process.exit(1); });
bot.on('error', (e) => console.log('ESC-TEST Info Verbindung: ' + e));
setTimeout(() => { check(false, 'nach 290 s nicht fertig'); process.exit(1); }, 290000);
