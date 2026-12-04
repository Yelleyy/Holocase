package dev.cipherdev.holocase.session;

import dev.cipherdev.holocase.config.CaseDef;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;

/** Keys are tagged with their case id so plain tripwire hooks cannot open a case. */
public final class KeyManager {
    private final NamespacedKey tag, boxTag;

    private final dev.cipherdev.holocase.HoloCasePlugin plugin;

    public KeyManager(dev.cipherdev.holocase.HoloCasePlugin plugin) {
        this.plugin = plugin;
        this.tag = new NamespacedKey(plugin, "case_key");
        this.boxTag = new NamespacedKey(plugin, "case_box");
    }

    public ItemStack create(CaseDef def, int amount) {
        ItemStack key = new ItemStack(def.keyMaterial(), amount);
        ItemMeta meta = key.getItemMeta();
        meta.getPersistentDataContainer().set(tag, PersistentDataType.STRING, def.id());
        meta.displayName(plugin.messages().get("keys.item-name", "title", def.title(), "subtitle", def.subtitle()));
        meta.lore(List.of(Component.empty(), plugin.messages().get("keys.item-lore", "title", def.title(), "subtitle", def.subtitle())));
        key.setItemMeta(meta);
        return key;
    }

    /** A box is a one-use item: right-click or place it and the case opens and spins at once. */
    public ItemStack createBox(CaseDef def, int amount) {
        ItemStack box = new ItemStack(def.boxMaterial(), amount);
        ItemMeta meta = box.getItemMeta();
        meta.getPersistentDataContainer().set(boxTag, PersistentDataType.STRING, def.id());
        meta.displayName(plugin.messages().get("box.item-name", "title", def.title(), "subtitle", def.subtitle()));
        meta.lore(List.of(Component.empty(), plugin.messages().get("box.item-lore", "title", def.title(), "subtitle", def.subtitle())));
        box.setItemMeta(meta);
        return box;
    }

    /** Case id stored on a box item, or null if the stack is not a box. */
    public String boxCaseId(ItemStack s) {
        if (s == null || !s.hasItemMeta()) return null;
        return s.getItemMeta().getPersistentDataContainer().get(boxTag, PersistentDataType.STRING);
    }

    private boolean matches(ItemStack s, CaseDef def) {
        if (s == null || s.getType() != def.keyMaterial() || !s.hasItemMeta()) return false;
        return def.id().equals(s.getItemMeta().getPersistentDataContainer().get(tag, PersistentDataType.STRING));
    }

    public int count(Player player, CaseDef def) {
        int n = 0;
        for (ItemStack s : player.getInventory().getContents()) if (matches(s, def)) n += s.getAmount();
        return n;
    }

    /** Removes one matching key. Returns false (and takes nothing) if the player has none. */
    public boolean consume(Player player, CaseDef def) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (matches(s, def)) {
                if (s.getAmount() <= 1) inv.setItem(i, null); else s.setAmount(s.getAmount() - 1);
                return true;
            }
        }
        return false;
    }
}
