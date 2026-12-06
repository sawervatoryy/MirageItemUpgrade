package org.github.sawervatoryy.mirageItemUpgrade.hook;

import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

public final class OraxenHook {

    private final ComponentLogger log;
    private final Method getItemById;
    private final Method build;

    private OraxenHook(ComponentLogger log, Method getItemById, Method build) {
        this.log = log;
        this.getItemById = getItemById;
        this.build = build;
    }

    public static Optional<OraxenHook> create(ComponentLogger log) {
        try {
            Class<?> items = Class.forName("io.th0rgal.oraxen.api.OraxenItems");
            Class<?> builder = Class.forName("io.th0rgal.oraxen.items.ItemBuilder");
            return Optional.of(new OraxenHook(log, items.getMethod("getItemById", String.class), builder.getMethod("build")));
        } catch (ReflectiveOperationException ex) {
            log.warn("Не удалось подключить API Oraxen, предметы oraxen:<id> будут заменены запасными", ex);
            return Optional.empty();
        }
    }

    public Optional<ItemStack> build(String id) {
        try {
            Object builder = getItemById.invoke(null, id);
            if (builder == null) {
                return Optional.empty();
            }
            return Optional.ofNullable((ItemStack) build.invoke(builder));
        } catch (ReflectiveOperationException | ClassCastException ex) {
            log.warn("Не удалось получить предмет Oraxen {}", id, ex);
            return Optional.empty();
        }
    }
}
