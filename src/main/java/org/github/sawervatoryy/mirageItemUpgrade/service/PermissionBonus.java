package org.github.sawervatoryy.mirageItemUpgrade.service;

import org.github.sawervatoryy.mirageItemUpgrade.config.PluginSettings;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.function.Supplier;

public final class PermissionBonus {

    private final Supplier<PluginSettings> settings;

    public PermissionBonus(Supplier<PluginSettings> settings) {
        this.settings = settings;
    }

    public double of(Player player) {
        PluginSettings.Bonus bonus = settings.get().bonus();
        String prefix = bonus.permissionPrefix();
        double best = 0;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            String node = info.getPermission();
            if (!info.getValue() || !node.regionMatches(true, 0, prefix, 0, prefix.length())) {
                continue;
            }
            try {
                best = Math.max(best, Double.parseDouble(node.substring(prefix.length())));
            } catch (NumberFormatException ex) {
                continue;
            }
        }
        return Math.min(best, bonus.max());
    }
}
