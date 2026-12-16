package com.skw.itemeditor;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Text input through Paper dialogs. Nothing here uses the chat, so it works with login plugins
 * that take over the chat (such as SparkLogin).
 */
public final class DialogPrompts {
    private static final String KEY = "text";

    /** Extra button shown next to Accept / Cancel. The action receives the current text. */
    public record Extra(Component label, Consumer<String> action) {}

    private final ItemEditorPlugin plugin;

    public DialogPrompts(ItemEditorPlugin plugin) {
        this.plugin = plugin;
    }

    /** Small single-line input. */
    public void ask(Player p, Component title, Component body, String initial,
                    Consumer<String> onSubmit, Runnable onCancel) {
        show(p, title, List.of(body), initial, 1000, 360, null, 20,
                plugin.lang().c(p, "gui.accept"), plugin.lang().c(p, "gui.cancel"),
                List.of(), onSubmit, onCancel);
    }

    /**
     * Generic dialog with one text field.
     *
     * @param maxLines null for unlimited lines; use a number to cap them
     * @param height   height of the field in pixels (1..512)
     */
    public void show(Player p, Component title, List<Component> body, String initial, int maxLength,
                     int width, Integer maxLines, int height, Component acceptLabel, Component cancelLabel,
                     List<Extra> extras, Consumer<String> onSubmit, Runnable onCancel) {
        ClickCallback.Options opts = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofMinutes(30))
                .build();

        TextDialogInput.MultilineOptions ml = height > 30 || (maxLines != null && maxLines > 1)
                ? TextDialogInput.MultilineOptions.create(maxLines, Math.min(512, height))
                : null;

        DialogInput input = DialogInput.text(KEY, Math.min(1024, width), Component.text(" "), false,
                initial == null ? "" : initial, maxLength, ml);

        List<DialogBody> bodies = new ArrayList<>();
        if (!body.isEmpty()) {
            bodies.add(DialogBody.plainMessage(Component.join(JoinConfiguration.newlines(), body),
                    Math.min(1024, Math.max(width, 200))));
        }

        ActionButton accept = ActionButton.create(acceptLabel, null, 120,
                DialogAction.customClick((view, audience) -> {
                    String text = view.getText(KEY);
                    run(() -> onSubmit.accept(text == null ? "" : text));
                }, opts));

        ActionButton cancel = ActionButton.create(cancelLabel, null, 120,
                DialogAction.customClick((view, audience) -> run(onCancel), opts));

        List<ActionButton> buttons = new ArrayList<>();
        buttons.add(accept);
        for (Extra ex : extras) {
            buttons.add(ActionButton.create(ex.label(), null, 120,
                    DialogAction.customClick((view, audience) -> {
                        String text = view.getText(KEY);
                        run(() -> ex.action().accept(text == null ? "" : text));
                    }, opts)));
        }

        Dialog dialog = Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(title)
                        .canCloseWithEscape(true)
                        .body(bodies)
                        .inputs(List.of(input))
                        .build())
                .type(DialogType.multiAction(buttons, cancel, Math.min(3, buttons.size()))));

        p.showDialog(dialog);
    }

    private void run(Runnable r) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            try {
                r.run();
            } catch (Exception ex) {
                plugin.getLogger().warning("Dialog callback failed: " + ex);
            }
        });
    }
}
