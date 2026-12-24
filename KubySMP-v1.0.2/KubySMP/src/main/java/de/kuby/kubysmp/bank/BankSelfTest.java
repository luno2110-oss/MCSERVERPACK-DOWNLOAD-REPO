package de.kuby.kubysmp.bank;

import de.kuby.kubyplugins.KubyPlugins;

/** Meldet die Prüfungen der SMP-Bank beim Selbsttest an (/kp selftest und Server-Test). */
public final class BankSelfTest {

    private BankSelfTest() {}

    public static void register(KubyPlugins core, BankService bank) {
        BankPanel.samples(core::registerSelfTestCanvas);
        core.registerSelfTestCheck("SMP-Bank Buchungen", BankCheck::run);
        core.registerSelfTestCheck("SMP-Bank Beträge", BankMenus::amountTest);
        core.registerSelfTestCheck("SMP-Bank Datei", () -> bank.ledger().locked() ? "smp-bank.yml ist nicht lesbar, die Bank ist gesperrt" : bank.ledger().save() ? null
                : "smp-bank.yml lässt sich nicht speichern");
        core.registerSelfTestCheck("SMP-Bank Befehl", () -> {
            var cmd = org.bukkit.Bukkit.getPluginCommand("bank");
            return cmd != null && cmd.getExecutor().getClass().getName().contains("BankCommand") ? null : "/bank führt im SMP nicht zur SMP-Bank";
        });
    }
}
