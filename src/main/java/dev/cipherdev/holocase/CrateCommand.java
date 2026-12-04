package dev.cipherdev.holocase;

import dev.cipherdev.holocase.config.CaseDef;
import dev.cipherdev.holocase.session.CrateLocations;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class CrateCommand implements TabExecutor {
    private final HoloCasePlugin plugin;

    public CrateCommand(HoloCasePlugin plugin) { this.plugin = plugin; }

    private Messages m() { return plugin.messages(); }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        String sub = a.length == 0 ? "" : a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "open" -> {
                if (!(sender instanceof Player p)) { m().send(sender, "general.players-only"); return true; }
                if (!p.hasPermission("holocase.open")) { m().send(p, "general.no-permission"); return true; }
                CaseDef def = a.length > 1 ? plugin.cases().get(a[1]) : null;
                if (def == null) { m().send(p, "general.unknown-case"); return true; }
                plugin.sessions().open(p, def);
            }
            case "givekey" -> {
                if (!sender.hasPermission("holocase.admin")) { m().send(sender, "general.no-permission"); return true; }
                if (a.length < 3) { m().send(sender, "keys.usage"); return true; }
                Player target = Bukkit.getPlayerExact(a[1]);
                CaseDef def = plugin.cases().get(a[2]);
                if (target == null || def == null) { m().send(sender, "general.unknown-player-or-case"); return true; }
                int amount = 1;
                try { if (a.length > 3) amount = Math.max(1, Math.min(64, Integer.parseInt(a[3]))); }
                catch (NumberFormatException ex) { m().send(sender, "keys.bad-amount"); return true; }
                target.give(plugin.keys().create(def, amount));
                m().send(sender, "keys.given", "amount", amount, "case", def.id(), "player", target.getName());
            }
            case "givebox" -> {
                if (!sender.hasPermission("holocase.admin")) { m().send(sender, "general.no-permission"); return true; }
                if (a.length < 3) { m().send(sender, "box.usage"); return true; }
                Player target = Bukkit.getPlayerExact(a[1]);
                CaseDef def = plugin.cases().get(a[2]);
                if (target == null || def == null) { m().send(sender, "general.unknown-player-or-case"); return true; }
                int amount = 1;
                try { if (a.length > 3) amount = Math.max(1, Math.min(64, Integer.parseInt(a[3]))); }
                catch (NumberFormatException ex) { m().send(sender, "keys.bad-amount"); return true; }
                target.give(plugin.keys().createBox(def, amount));
                m().send(sender, "box.given", "amount", amount, "case", def.id(), "player", target.getName());
            }
            case "bind", "unbind" -> {
                if (!(sender instanceof Player p)) { m().send(sender, "general.players-only"); return true; }
                if (!p.hasPermission("holocase.admin")) { m().send(p, "general.no-permission"); return true; }
                boolean unbind = sub.equals("unbind");
                String caseId = null;
                if (!unbind) {
                    CaseDef def = a.length > 1 ? plugin.cases().get(a[1]) : null;
                    if (def == null) { m().send(p, "blocks.bind-usage"); return true; }
                    caseId = def.id();
                }
                plugin.locations().request(p.getUniqueId(), new CrateLocations.Request(unbind, caseId, System.currentTimeMillis() + 30_000));
                if (unbind) m().send(p, "blocks.unbind-prompt"); else m().send(p, "blocks.bind-prompt", "case", caseId);
            }
            case "blocks" -> {
                if (!sender.hasPermission("holocase.admin")) { m().send(sender, "general.no-permission"); return true; }
                var all = plugin.locations().all();
                if (all.isEmpty()) m().send(sender, "blocks.none");
                all.forEach((k, v) -> {
                    String[] f = k.split(";");
                    m().send(sender, "blocks.entry", "world", f[0], "x", f[1], "y", f[2], "z", f[3], "case", v);
                });
            }
            case "list" -> m().send(sender, "general.cases-list", "cases",
                    String.join(", ", plugin.cases().all().stream().map(CaseDef::id).toList()));
            case "reload" -> {
                if (!sender.hasPermission("holocase.admin")) { m().send(sender, "general.no-permission"); return true; }
                plugin.reloadCases();
                m().send(sender, "general.reloaded", "count", plugin.cases().all().size());
            }
            default -> m().send(sender, "general.usage");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] a) {
        if (a.length == 1) return List.of("open", "givekey", "givebox", "bind", "unbind", "blocks", "list", "reload").stream()
                .filter(s -> s.startsWith(a[0].toLowerCase(Locale.ROOT))).toList();
        if ((a.length == 2 && (a[0].equalsIgnoreCase("open") || a[0].equalsIgnoreCase("bind")))
                || (a.length == 3 && (a[0].equalsIgnoreCase("givekey") || a[0].equalsIgnoreCase("givebox"))))
            return plugin.cases().all().stream().map(CaseDef::id).toList();
        if (a.length == 2 && (a[0].equalsIgnoreCase("givekey") || a[0].equalsIgnoreCase("givebox"))) return null;
        return List.of();
    }
}
