package de.kuby.kubyplugins.beta;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Speicher der Bug-Belohnungen (v2.07, Wunsch des Besitzers: „eine Art Datenbank: Beta-Tester werden fürs Finden von
 * Bugs belohnt, je nach Bug mehr oder weniger Juwelen, gutgeschrieben beim offiziellen Start, alles automatisch“).
 *
 * <p>Standard ist eine SQLite-Datei {@code plugins/KubyCore/beta-belohnungen.db} (Paper bringt den Treiber mit). Mit
 * MySQL/MariaDB ({@code beta.datenbank.typ: mysql}) können Beta- und Start-Server dieselbe Datenbank nutzen, dann
 * kommt die Gutschrift auch auf einem frisch aufgesetzten Server an. Fehlt der Treiber, schreibt der Ersatz alles in
 * {@code beta-belohnungen.yml}. Die Datei liegt nicht in den Welten: ein Welt-Reset vor dem Start löscht sie nicht.
 *
 * <p>Alle Aufrufe kommen aus einem eigenen Thread von {@link BugBounty} (nie aus dem Server-Takt).
 */
public interface BountyStore extends AutoCloseable {

    /** Bug-Meldung mit Bewertung. status: offen, bestaetigt, behoben, doppelt, abgelehnt. severity: leer oder Stufe. */
    final class Bug {
        public int id;
        public UUID player;
        public String name = "?";
        public long created;
        public String mode = "?";
        public String where = "";
        public String category = "sonstiges";
        public String text = "";
        public String diag = "";
        public String status = "offen";
        public String severity = "";
        public int reward;
        public int dupOf;
        public String reviewer = "";
        public long reviewed;
        public String note = "";
        /** Melder hat die letzte Änderung (Bewertung) schon gesehen. */
        public boolean notified = true;
        /** Bereich des Bugs (smp, survival, skyblock, lobby); bestimmt den Aufgabenbereich-Bonus (v2.07). */
        public String area = "";
        /** Davon Bonus für den Aufgabenbereich (in reward enthalten). */
        public int bonus;
        /** Bearbeitungsstand (14.12.2026): leer = neu, arbeit, erledigt, archiv. Unabhängig von Bewertung und Juwelen. */
        public String work = "";

        public Bug copy() {
            Bug b = new Bug();
            b.id = id;
            b.player = player;
            b.name = name;
            b.created = created;
            b.mode = mode;
            b.where = where;
            b.category = category;
            b.text = text;
            b.diag = diag;
            b.status = status;
            b.severity = severity;
            b.reward = reward;
            b.dupOf = dupOf;
            b.reviewer = reviewer;
            b.reviewed = reviewed;
            b.note = note;
            b.notified = notified;
            b.area = area;
            b.bonus = bonus;
            b.work = work;
            return b;
        }
    }

    /** Gutschrift: Juwelen für einen Spieler, aus einem Bug (bugId) oder von Hand (bugId 0). paid = 0 heißt offen. */
    final class Credit {
        public int id;
        public UUID player;
        public String name = "?";
        public long amount;
        public String reason = "";
        public int bugId;
        public long created;
        public long paid;
    }

    /** Lesbarer Name für Logs und den Selbsttest („SQLite“, „MySQL“, „Datei“). */
    String kind();

    List<Bug> loadBugs() throws Exception;

    List<Credit> loadCredits() throws Exception;

    Map<String, String> loadMeta() throws Exception;

    /** Neue Meldung: vergibt die ID. */
    int insertBug(Bug b) throws Exception;

    void updateBug(Bug b) throws Exception;

    int insertCredit(Credit c) throws Exception;

    void updateCredit(Credit c) throws Exception;

    void setMeta(String key, String value) throws Exception;

    /**
     * Auszahlung: alle offenen Gutschriften eines Spielers als bezahlt markieren (in einem Schritt) und zurückgeben.
     * Läuft dieselbe Datenbank auf zwei Servern, bekommt nur einer die Zeilen.
     */
    List<Credit> claim(UUID player, long now) throws Exception;

    @Override
    void close();

    // =================================================================================================================
    // SQL (SQLite oder MySQL)
    // =================================================================================================================

    final class Sql implements BountyStore {

        private final Connection con;
        private final boolean mysql;

        private Sql(Connection con, boolean mysql) throws SQLException {
            this.con = con;
            this.mysql = mysql;
            String auto = mysql ? "INT AUTO_INCREMENT PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";
            try (Statement st = con.createStatement()) {
                st.executeUpdate("CREATE TABLE IF NOT EXISTS kuby_bugs (id " + auto + ", player VARCHAR(36) NOT NULL, name VARCHAR(32),"
                        + " created BIGINT, mode VARCHAR(32), location VARCHAR(96), category VARCHAR(32), text VARCHAR(1000), diag VARCHAR(2000),"
                        + " status VARCHAR(16), severity VARCHAR(16), reward INT, dup_of INT, reviewer VARCHAR(32), reviewed BIGINT,"
                        + " note VARCHAR(500), notified INT)");
                st.executeUpdate("CREATE TABLE IF NOT EXISTS kuby_credits (id " + auto + ", player VARCHAR(36) NOT NULL, name VARCHAR(32),"
                        + " amount BIGINT, reason VARCHAR(200), bug_id INT, created BIGINT, paid BIGINT)");
                st.executeUpdate("CREATE TABLE IF NOT EXISTS kuby_meta (k VARCHAR(64) PRIMARY KEY, v VARCHAR(255))");
            }
            // v2.07: Bereich und Aufgabenbereich-Bonus (ältere Tabellen nachrüsten; „gibt es schon“ ist kein Fehler)
            for (String col : new String[]{"area VARCHAR(16)", "bonus INT", "work VARCHAR(16)"}) {
                try (Statement st = con.createStatement()) {
                    st.executeUpdate("ALTER TABLE kuby_bugs ADD COLUMN " + col);
                } catch (SQLException ignored) {
                    // Spalte vorhanden
                }
            }
        }

        /** SQLite-Datei. */
        public static Sql sqlite(File file) throws Exception {
            Class.forName("org.sqlite.JDBC");
            file.getParentFile().mkdirs();
            Connection c = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA busy_timeout=5000");
            }
            return new Sql(c, false);
        }

        /** MySQL/MariaDB. */
        public static Sql mysql(String host, int port, String db, String user, String password) throws Exception {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
            } catch (ClassNotFoundException e) {
                Class.forName("org.mariadb.jdbc.Driver");
            }
            String url = "jdbc:mysql://" + host + ":" + port + "/" + db + "?useUnicode=true&characterEncoding=utf8&autoReconnect=true";
            return new Sql(DriverManager.getConnection(url, user, password), true);
        }

        @Override
        public String kind() {
            return mysql ? "MySQL" : "SQLite";
        }

        private void alive() throws SQLException {
            if (mysql && !con.isValid(2)) throw new SQLException("Verbindung zur Datenbank verloren");
        }

        @Override
        public synchronized List<Bug> loadBugs() throws SQLException {
            List<Bug> out = new ArrayList<>();
            try (Statement st = con.createStatement(); ResultSet r = st.executeQuery("SELECT * FROM kuby_bugs ORDER BY id")) {
                while (r.next()) {
                    Bug b = new Bug();
                    b.id = r.getInt("id");
                    try {
                        b.player = UUID.fromString(r.getString("player"));
                    } catch (IllegalArgumentException e) {
                        continue;
                    }
                    b.name = nz(r.getString("name"));
                    b.created = r.getLong("created");
                    b.mode = nz(r.getString("mode"));
                    b.where = nz(r.getString("location"));
                    b.category = nz(r.getString("category"));
                    b.text = nz(r.getString("text"));
                    b.diag = nz(r.getString("diag"));
                    b.status = nz(r.getString("status"));
                    b.severity = nz(r.getString("severity"));
                    b.reward = r.getInt("reward");
                    b.dupOf = r.getInt("dup_of");
                    b.reviewer = nz(r.getString("reviewer"));
                    b.reviewed = r.getLong("reviewed");
                    b.note = nz(r.getString("note"));
                    b.notified = r.getInt("notified") != 0;
                    b.area = nz(r.getString("area"));
                    b.bonus = r.getInt("bonus");
                    b.work = nz(r.getString("work"));
                    out.add(b);
                }
            }
            return out;
        }

        @Override
        public synchronized List<Credit> loadCredits() throws SQLException {
            List<Credit> out = new ArrayList<>();
            try (Statement st = con.createStatement(); ResultSet r = st.executeQuery("SELECT * FROM kuby_credits ORDER BY id")) {
                while (r.next()) {
                    Credit c = credit(r);
                    if (c != null) out.add(c);
                }
            }
            return out;
        }

        private static Credit credit(ResultSet r) throws SQLException {
            Credit c = new Credit();
            c.id = r.getInt("id");
            try {
                c.player = UUID.fromString(r.getString("player"));
            } catch (IllegalArgumentException e) {
                return null;
            }
            c.name = nz(r.getString("name"));
            c.amount = r.getLong("amount");
            c.reason = nz(r.getString("reason"));
            c.bugId = r.getInt("bug_id");
            c.created = r.getLong("created");
            c.paid = r.getLong("paid");
            return c;
        }

        @Override
        public synchronized Map<String, String> loadMeta() throws SQLException {
            Map<String, String> out = new LinkedHashMap<>();
            try (Statement st = con.createStatement(); ResultSet r = st.executeQuery("SELECT k, v FROM kuby_meta")) {
                while (r.next()) out.put(r.getString(1), r.getString(2));
            }
            return out;
        }

        @Override
        public synchronized int insertBug(Bug b) throws SQLException {
            alive();
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO kuby_bugs (player, name, created, mode, location, category, text, diag,"
                    + " status, severity, reward, dup_of, reviewer, reviewed, note, notified, area, bonus, work) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                bindBug(ps, b);
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) {
                    if (k.next()) return k.getInt(1);
                }
            }
            throw new SQLException("keine ID vergeben");
        }

        private static void bindBug(PreparedStatement ps, Bug b) throws SQLException {
            ps.setString(1, b.player.toString());
            ps.setString(2, cut(b.name, 32));
            ps.setLong(3, b.created);
            ps.setString(4, cut(b.mode, 32));
            ps.setString(5, cut(b.where, 96));
            ps.setString(6, cut(b.category, 32));
            ps.setString(7, cut(b.text, 1000));
            ps.setString(8, cut(b.diag, 2000));
            ps.setString(9, cut(b.status, 16));
            ps.setString(10, cut(b.severity, 16));
            ps.setInt(11, b.reward);
            ps.setInt(12, b.dupOf);
            ps.setString(13, cut(b.reviewer, 32));
            ps.setLong(14, b.reviewed);
            ps.setString(15, cut(b.note, 500));
            ps.setInt(16, b.notified ? 1 : 0);
            ps.setString(17, cut(b.area, 16));
            ps.setInt(18, b.bonus);
            ps.setString(19, cut(b.work, 16));
        }

        @Override
        public synchronized void updateBug(Bug b) throws SQLException {
            alive();
            try (PreparedStatement ps = con.prepareStatement("UPDATE kuby_bugs SET player=?, name=?, created=?, mode=?, location=?, category=?,"
                    + " text=?, diag=?, status=?, severity=?, reward=?, dup_of=?, reviewer=?, reviewed=?, note=?, notified=?, area=?, bonus=?, work=? WHERE id=?")) {
                bindBug(ps, b);
                ps.setInt(20, b.id);
                ps.executeUpdate();
            }
        }

        @Override
        public synchronized int insertCredit(Credit c) throws SQLException {
            alive();
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO kuby_credits (player, name, amount, reason, bug_id, created, paid)"
                    + " VALUES (?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, c.player.toString());
                ps.setString(2, cut(c.name, 32));
                ps.setLong(3, c.amount);
                ps.setString(4, cut(c.reason, 200));
                ps.setInt(5, c.bugId);
                ps.setLong(6, c.created);
                ps.setLong(7, c.paid);
                ps.executeUpdate();
                try (ResultSet k = ps.getGeneratedKeys()) {
                    if (k.next()) return k.getInt(1);
                }
            }
            throw new SQLException("keine ID vergeben");
        }

        @Override
        public synchronized void updateCredit(Credit c) throws SQLException {
            alive();
            // bezahlte Zeilen bleiben, wie sie sind (Betrag nachträglich ändern ginge sonst an der Auszahlung vorbei)
            try (PreparedStatement ps = con.prepareStatement("UPDATE kuby_credits SET amount=?, reason=? WHERE id=? AND paid=0")) {
                ps.setLong(1, c.amount);
                ps.setString(2, cut(c.reason, 200));
                ps.setInt(3, c.id);
                ps.executeUpdate();
            }
        }

        @Override
        public synchronized void setMeta(String key, String value) throws SQLException {
            alive();
            try (PreparedStatement del = con.prepareStatement("DELETE FROM kuby_meta WHERE k=?")) {
                del.setString(1, key);
                del.executeUpdate();
            }
            if (value == null) return;
            try (PreparedStatement ps = con.prepareStatement("INSERT INTO kuby_meta (k, v) VALUES (?,?)")) {
                ps.setString(1, key);
                ps.setString(2, value);
                ps.executeUpdate();
            }
        }

        @Override
        public synchronized List<Credit> claim(UUID player, long now) throws SQLException {
            alive();
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            List<Credit> out = new ArrayList<>();
            try {
                List<Credit> open = new ArrayList<>();
                try (PreparedStatement ps = con.prepareStatement("SELECT * FROM kuby_credits WHERE player=? AND paid=0")) {
                    ps.setString(1, player.toString());
                    try (ResultSet r = ps.executeQuery()) {
                        while (r.next()) {
                            Credit c = credit(r);
                            if (c != null) open.add(c);
                        }
                    }
                }
                try (PreparedStatement up = con.prepareStatement("UPDATE kuby_credits SET paid=? WHERE id=? AND paid=0")) {
                    for (Credit c : open) {
                        up.setLong(1, now);
                        up.setInt(2, c.id);
                        if (up.executeUpdate() == 1) {
                            c.paid = now;
                            out.add(c);
                        }
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(auto);
            }
            return out;
        }

        @Override
        public synchronized void close() {
            try {
                con.close();
            } catch (SQLException ignored) {
                // schon zu
            }
        }

        private static String nz(String s) {
            return s == null ? "" : s;
        }

        private static String cut(String s, int max) {
            if (s == null) return "";
            return s.length() > max ? s.substring(0, max) : s;
        }
    }

    // =================================================================================================================
    // Ersatz ohne Datenbank-Treiber: eine YAML-Datei
    // =================================================================================================================

    final class Yaml implements BountyStore {

        private final File file;
        private final Map<Integer, Bug> bugs = new LinkedHashMap<>();
        private final Map<Integer, Credit> credits = new LinkedHashMap<>();
        private final Map<String, String> meta = new LinkedHashMap<>();
        private int nextBug = 1, nextCredit = 1;

        public Yaml(File file) {
            this.file = file;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
            nextBug = y.getInt("naechster-bug", 1);
            nextCredit = y.getInt("naechste-gutschrift", 1);
            ConfigurationSection bs = y.getConfigurationSection("bugs");
            if (bs != null) {
                for (String k : bs.getKeys(false)) {
                    ConfigurationSection s = bs.getConfigurationSection(k);
                    if (s == null) continue;
                    try {
                        Bug b = new Bug();
                        b.id = Integer.parseInt(k);
                        b.player = UUID.fromString(s.getString("spieler", ""));
                        b.name = s.getString("name", "?");
                        b.created = s.getLong("zeit");
                        b.mode = s.getString("modus", "?");
                        b.where = s.getString("ort", "");
                        b.category = s.getString("kategorie", "sonstiges");
                        b.text = s.getString("text", "");
                        b.diag = s.getString("diagnose", "");
                        b.status = s.getString("status", "offen");
                        b.severity = s.getString("stufe", "");
                        b.reward = s.getInt("juwelen");
                        b.dupOf = s.getInt("doppelt-zu");
                        b.reviewer = s.getString("bewertet-von", "");
                        b.reviewed = s.getLong("bewertet-am");
                        b.note = s.getString("notiz", "");
                        b.notified = s.getBoolean("gesehen", true);
                        b.area = s.getString("bereich", "");
                        b.bonus = s.getInt("bonus");
                        b.work = s.getString("bearbeitung", "");
                        bugs.put(b.id, b);
                    } catch (IllegalArgumentException ignored) {
                        // kaputter Eintrag
                    }
                }
            }
            ConfigurationSection cs = y.getConfigurationSection("gutschriften");
            if (cs != null) {
                for (String k : cs.getKeys(false)) {
                    ConfigurationSection s = cs.getConfigurationSection(k);
                    if (s == null) continue;
                    try {
                        Credit c = new Credit();
                        c.id = Integer.parseInt(k);
                        c.player = UUID.fromString(s.getString("spieler", ""));
                        c.name = s.getString("name", "?");
                        c.amount = s.getLong("juwelen");
                        c.reason = s.getString("grund", "");
                        c.bugId = s.getInt("bug");
                        c.created = s.getLong("zeit");
                        c.paid = s.getLong("ausgezahlt");
                        credits.put(c.id, c);
                    } catch (IllegalArgumentException ignored) {
                        // kaputter Eintrag
                    }
                }
            }
            ConfigurationSection ms = y.getConfigurationSection("meta");
            if (ms != null) for (String k : ms.getKeys(false)) meta.put(k, ms.getString(k));
        }

        @Override
        public String kind() {
            return "Datei";
        }

        @Override
        public synchronized List<Bug> loadBugs() {
            List<Bug> out = new ArrayList<>();
            for (Bug b : bugs.values()) out.add(b.copy());
            return out;
        }

        @Override
        public synchronized List<Credit> loadCredits() {
            return new ArrayList<>(credits.values());
        }

        @Override
        public synchronized Map<String, String> loadMeta() {
            return new LinkedHashMap<>(meta);
        }

        @Override
        public synchronized int insertBug(Bug b) throws IOException {
            b.id = nextBug++;
            bugs.put(b.id, b.copy());
            save();
            return b.id;
        }

        @Override
        public synchronized void updateBug(Bug b) throws IOException {
            bugs.put(b.id, b.copy());
            save();
        }

        @Override
        public synchronized int insertCredit(Credit c) throws IOException {
            Credit n = copy(c);
            n.id = nextCredit++;
            credits.put(n.id, n);
            save();
            return n.id;
        }

        @Override
        public synchronized void updateCredit(Credit c) throws IOException {
            Credit old = credits.get(c.id);
            if (old == null || old.paid != 0) return;
            old.amount = c.amount;
            old.reason = c.reason;
            save();
        }

        @Override
        public synchronized void setMeta(String key, String value) throws IOException {
            if (value == null) meta.remove(key);
            else meta.put(key, value);
            save();
        }

        @Override
        public synchronized List<Credit> claim(UUID player, long now) throws IOException {
            List<Credit> out = new ArrayList<>();
            for (Credit c : credits.values()) {
                if (c.player.equals(player) && c.paid == 0) {
                    c.paid = now;
                    out.add(copy(c));
                }
            }
            if (!out.isEmpty()) save();
            return out;
        }

        private static Credit copy(Credit c) {
            Credit n = new Credit();
            n.id = c.id;
            n.player = c.player;
            n.name = c.name;
            n.amount = c.amount;
            n.reason = c.reason;
            n.bugId = c.bugId;
            n.created = c.created;
            n.paid = c.paid;
            return n;
        }

        private void save() throws IOException {
            YamlConfiguration y = new YamlConfiguration();
            y.set("naechster-bug", nextBug);
            y.set("naechste-gutschrift", nextCredit);
            for (Bug b : bugs.values()) {
                String k = "bugs." + b.id + ".";
                y.set(k + "spieler", b.player.toString());
                y.set(k + "name", b.name);
                y.set(k + "zeit", b.created);
                y.set(k + "modus", b.mode);
                y.set(k + "ort", b.where);
                y.set(k + "kategorie", b.category);
                y.set(k + "text", b.text);
                y.set(k + "diagnose", b.diag);
                y.set(k + "status", b.status);
                y.set(k + "stufe", b.severity);
                y.set(k + "juwelen", b.reward);
                y.set(k + "doppelt-zu", b.dupOf);
                y.set(k + "bewertet-von", b.reviewer);
                y.set(k + "bewertet-am", b.reviewed);
                y.set(k + "notiz", b.note);
                y.set(k + "gesehen", b.notified);
                y.set(k + "bereich", b.area);
                y.set(k + "bonus", b.bonus);
                y.set(k + "bearbeitung", b.work);
            }
            for (Credit c : credits.values()) {
                String k = "gutschriften." + c.id + ".";
                y.set(k + "spieler", c.player.toString());
                y.set(k + "name", c.name);
                y.set(k + "juwelen", c.amount);
                y.set(k + "grund", c.reason);
                y.set(k + "bug", c.bugId);
                y.set(k + "zeit", c.created);
                y.set(k + "ausgezahlt", c.paid);
            }
            meta.forEach((k, v) -> y.set("meta." + k, v));
            file.getParentFile().mkdirs();
            y.save(file);
        }

        @Override
        public void close() {
            // nichts offen
        }
    }
}
