package org.github.sawervatoryy.mirageItemUpgrade.util;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;

import java.util.Objects;

public final class ItemMatcher {

    private static final NamespacedKey ORAXEN_ID = NamespacedKey.fromString("oraxen:id");

    private ItemMatcher() {
    }

    public static String oraxenId(ItemStack stack) {
        if (ORAXEN_ID == null || isEmpty(stack) || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer().get(ORAXEN_ID, PersistentDataType.STRING);
    }

    public static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType().isAir() || stack.getAmount() <= 0;
    }

    public static ItemStack normalize(ItemStack stack) {
        ItemStack copy = stack.clone();
        copy.setAmount(1);
        copy.editMeta(Damageable.class, meta -> meta.setDamage(0));
        return copy;
    }

    public static boolean matches(ItemStack candidate, ItemStack template, boolean strict) {
        if (isEmpty(candidate) || isEmpty(template)) {
            return false;
        }
        if (!strict) {
            return candidate.getType() == template.getType();
        }
        String candidateId = oraxenId(candidate);
        String templateId = oraxenId(template);
        if (candidateId != null || templateId != null) {
            return Objects.equals(candidateId, templateId);
        }
        return normalize(candidate).isSimilar(normalize(template));
    }

    public static boolean same(ItemStack first, ItemStack second) {
        return matches(first, second, true);
    }
}
