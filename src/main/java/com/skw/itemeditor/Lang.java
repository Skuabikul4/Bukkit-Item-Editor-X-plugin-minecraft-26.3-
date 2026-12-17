package com.skw.itemeditor;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Language manager. Files live in plugins/ItemEditor/lang/*.yml; any new file there becomes a language.
 * Missing keys fall back to the copy bundled inside the jar, then to English.
 */
public final class Lang {
    private static final String[] BUILTIN = {"en", "es"};
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final ItemEditorPlugin plugin;
    private final Map<String, YamlConfiguration> files = new HashMap<>();
    private final Map<String, YamlConfiguration> bundled = new HashMap<>();

    public Lang(ItemEditorPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        files.clear();
        bundled.clear();
        File dir = new File(plugin.getDataFolder(), "lang");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        for (String code : BUILTIN) {
            File f = new File(dir, code + ".yml");
            if (!f.exists()) plugin.saveResource("lang/" + code + ".yml", false);
            InputStream in = plugin.getResource("lang/" + code + ".yml");
            if (in != null) {
                try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    bundled.put(code, YamlConfiguration.loadConfiguration(r));
                } catch (IOException ignored) {
                    // fall back to disk copy only
                }
            }
        }
        File[] list = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (list != null) {
            for (File f : list) {
                String code = f.getName().substring(0, f.getName().length() - 4).toLowerCase(Locale.ROOT);
                files.put(code, YamlConfiguration.loadConfiguration(f));
            }
        }
    }

    public TreeSet<String> available() {
        TreeSet<String> set = new TreeSet<>(files.keySet());
        set.addAll(bundled.keySet());
        return set;
    }

    public String defaultCode() {
        String d = plugin.getConfig().getString("default-language", "en").toLowerCase(Locale.ROOT);
        return available().contains(d) ? d : "en";
    }

    public String code(CommandSender s) {
        if (s instanceof Player p) {
            String c = plugin.settings().language(p.getUniqueId());
            if (c != null && available().contains(c)) return c;
        }
        return defaultCode();
    }

    public String name(String code) {
        String n = rawString(code, "language.name");
        return n == null ? code : n;
    }

    // ------------------------------------------------------------------ raw access

    private YamlConfiguration[] chain(String code) {
        List<YamlConfiguration> l = new ArrayList<>();
        add(l, files.get(code));
        add(l, bundled.get(code));
        if (!code.equals("en")) {
            add(l, files.get("en"));
            add(l, bundled.get("en"));
        }
        return l.toArray(new YamlConfiguration[0]);
    }

    private static void add(List<YamlConfiguration> l, YamlConfiguration c) {
        if (c != null) l.add(c);
    }

    public String rawString(String code, String key) {
        for (YamlConfiguration c : chain(code)) {
            if (c.isString(key)) return c.getString(key);
            if (c.isList(key)) return String.join("\n", c.getStringList(key));
        }
        return null;
    }

    public List<String> rawList(String code, String key) {
        for (YamlConfiguration c : chain(code)) {
            if (c.isList(key)) return c.getStringList(key);
            if (c.isString(key)) return List.of(c.getString(key));
        }
        return List.of();
    }

    public String raw(CommandSender s, String key) {
        String v = rawString(code(s), key);
        return v == null ? key : v;
    }

    public List<String> rawLines(CommandSender s, String key) {
        List<String> v = rawList(code(s), key);
        return v.isEmpty() ? List.of(key) : v;
    }

    // ------------------------------------------------------------------ components

    private static TagResolver[] resolvers(Object[] kv) {
        List<TagResolver> r = new ArrayList<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            String n = String.valueOf(kv[i]);
            Object v = kv[i + 1];
            if (v instanceof ComponentLike cl) r.add(Placeholder.component(n, cl));
            else r.add(Placeholder.unparsed(n, String.valueOf(v)));
        }
        return r.toArray(new TagResolver[0]);
    }

    /** Component for an optional key, or null when the language files do not define it. */
    public Component opt(CommandSender s, String key) {
        String v = rawString(code(s), key);
        return v == null ? null : MM.deserialize(v);
    }

    public Component c(CommandSender s, String key, Object... kv) {
        return MM.deserialize(raw(s, key), resolvers(kv));
    }

    public List<Component> l(CommandSender s, String key, Object... kv) {
        TagResolver[] res = resolvers(kv);
        List<Component> out = new ArrayList<>();
        for (String line : rawLines(s, key)) out.add(MM.deserialize(line, res));
        return out;
    }
}
