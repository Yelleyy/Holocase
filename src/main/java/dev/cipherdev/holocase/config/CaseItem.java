package dev.cipherdev.holocase.config;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;

import java.util.List;

public record CaseItem(String id, String rarity, double weight, String displayName, String footerText,
                       Material material, Integer customModelData, List<String> commands) {

    public ItemStack icon() {
        ItemStack stack = new ItemStack(material);
        if (customModelData != null) {
            ItemMeta meta = stack.getItemMeta();
            CustomModelDataComponent cmd = meta.getCustomModelDataComponent();
            cmd.setFloats(List.of(customModelData.floatValue()));
            meta.setCustomModelDataComponent(cmd);
            stack.setItemMeta(meta);
        }
        return stack;
    }
}
