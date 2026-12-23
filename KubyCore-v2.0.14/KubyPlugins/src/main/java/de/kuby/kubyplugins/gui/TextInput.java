package de.kuby.kubyplugins.gui;

import de.kuby.kubyplugins.casino.CasinoText;
import de.kuby.kubyplugins.util.Msg;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Kleines Eingabefenster mit einem oder mehreren Textfeldern für die Truhen (Suche, neue Order). ESC = Abbrechen. */
public final class TextInput {

    /** Ein Feld: Beschriftung, Länge, Vorbelegung. */
    public record Field(String label, int max, String initial) {}

    private TextInput() {
    }

    /** onValue bekommt die Eingaben in der Reihenfolge der Felder (nie null), onCancel kommt nach „Abbrechen“. */
    public static void ask(Player p, String title, List<String> lines, List<Field> fields, String confirm,
                           BiConsumer<Player, List<String>> onValue, Consumer<Player> onCancel) {
        List<DialogInput> inputs = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            Field f = fields.get(i);
            inputs.add(DialogInput.text("f" + i, Msg.parse("<gray>" + f.label())).width(200).maxLength(f.max()).initial(f.initial()).build());
        }
        DialogBase base = DialogBase.builder(Msg.parse(CasinoText.title("#F2B829", title)))
                .canCloseWithEscape(true)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(List.of(DialogBody.plainMessage(Msg.parse(String.join("\n", lines)), 260)))
                .inputs(inputs)
                .build();
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();
        ActionButton yes = ActionButton.create(Msg.parse("<green><b>" + confirm + "</b>"), null, 100,
                DialogAction.customClick((response, audience) -> {
                    if (!(audience instanceof Player pl)) return;
                    List<String> out = new ArrayList<>();
                    for (int i = 0; i < fields.size(); i++) {
                        String s = response.getText("f" + i);
                        out.add(s == null ? "" : s.trim());
                    }
                    onValue.accept(pl, out);
                }, once));
        ActionButton no = ActionButton.create(Msg.parse("<gray>Abbrechen"), null, 100,
                DialogAction.customClick((response, audience) -> {
                    if (audience instanceof Player pl) onCancel.accept(pl);
                }, once));
        p.closeInventory();
        de.kuby.kubyplugins.ui.UiDialog.open(p, Dialog.create(b -> b.empty().base(base).type(DialogType.confirmation(yes, no))));
    }
}
