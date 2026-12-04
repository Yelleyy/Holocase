package dev.cipherdev.holocase;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Loads messages.yml; keys missing from the user's file fall back to the bundled defaults. */
public final class Messages {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final JavaPlugin plugin;
    private YamlConfiguration user, defaults;

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) plugin.saveResource("messages.yml", false);
        user = YamlConfiguration.loadConfiguration(file);
        var in = plugin.getResource("messages.yml");
        defaults = in == null ? new YamlConfiguration()
                : YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    /** Raw MiniMessage string with {placeholders} replaced. pairs = name1, value1, name2, value2 ... */
    public String raw(String key, Object... pairs) {
        String s = user.getString(key, defaults.getString(key, key));
        for (int i = 0; i + 1 < pairs.length; i += 2) s = s.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        return s;
    }

    public Component get(String key, Object... pairs) { return MM.deserialize(raw(key, pairs)); }

    public void send(CommandSender to, String key, Object... pairs) {
        String s = raw(key, pairs);
        if (!s.isBlank()) to.sendMessage(MM.deserialize(s)); // an empty value silences a message
    }
}
