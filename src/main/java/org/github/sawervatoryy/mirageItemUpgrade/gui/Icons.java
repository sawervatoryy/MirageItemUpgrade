package org.github.sawervatoryy.mirageItemUpgrade.gui;

import org.github.sawervatoryy.mirageItemUpgrade.config.PluginSettings;
import org.github.sawervatoryy.mirageItemUpgrade.hook.OraxenHook;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Icons {

    public static final String ORAXEN_PREFIX = "oraxen:";

    private final Supplier<PluginSettings> settings;
    private final ComponentLogger log;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile OraxenHook oraxen;

    public Icons(Supplier<PluginSettings> settings, ComponentLogger log) {
        this.settings = settings;
        this.log = log;
    }

    public static boolean isOraxenSpec(String spec) {
        return spec.regionMatches(true, 0, ORAXEN_PREFIX, 0, ORAXEN_PREFIX.length())
                && spec.length() > ORAXEN_PREFIX.length();
    }

    public ItemStack fromSpec(String spec, Material fallback) {
        if (isOraxenSpec(spec)) {
            String id = spec.substring(ORAXEN_PREFIX.length());
            Optional<ItemStack> built = hook().flatMap(hook -> hook.build(id));
            if (built.isPresent()) {
                return built.get();
            }
            report(spec);
            return new ItemStack(fallback);
        }
        Material material = Material.matchMaterial(spec);
        if (material == null || !material.isItem()) {
            report(spec);
            return new ItemStack(fallback);
        }
        return new ItemStack(material);
    }

    public ItemStack icon(String key, Material fallback) {
        String spec = settings.get().resourcePack().icons().get(key);
        return spec == null ? new ItemStack(fallback) : fromSpec(spec, fallback);
    }

    public ItemStack filler(Material fallback) {
        return GuiItems.blank(icon("filler", fallback));
    }

    public ItemStack filler(String spec) {
        return GuiItems.blank(fromSpec(spec, Material.GRAY_STAINED_GLASS_PANE));
    }

    private void report(String spec) {
        if (reported.add(spec)) {
            log.warn("Предмет {} не найден, используется запасной вариант", spec);
        }
    }

    private Optional<OraxenHook> hook() {
        OraxenHook current = oraxen;
        if (current != null) {
            return Optional.of(current);
        }
        if (!Bukkit.getPluginManager().isPluginEnabled("Oraxen")) {
            return Optional.empty();
        }
        current = OraxenHook.create(log).orElse(null);
        oraxen = current;
        return Optional.ofNullable(current);
    }
}
