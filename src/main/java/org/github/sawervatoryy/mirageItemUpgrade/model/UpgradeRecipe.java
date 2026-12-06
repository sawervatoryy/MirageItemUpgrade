package org.github.sawervatoryy.mirageItemUpgrade.model;

import org.github.sawervatoryy.mirageItemUpgrade.util.ItemMatcher;
import org.bukkit.inventory.ItemStack;

public record UpgradeRecipe(String id, ItemStack input, ItemStack result, double coins, int enzymes,
                            double chance, double bonusPerExtra, boolean loseOnFail, boolean strict,
                            PaymentMode payment) {

    public UpgradeRecipe {
        input = input.clone();
        input.setAmount(1);
        result = result.clone();
        payment = payment == null ? PaymentMode.BOTH : payment;
    }

    @Override
    public ItemStack input() {
        return input.clone();
    }

    @Override
    public ItemStack result() {
        return result.clone();
    }

    public UpgradeRecipe withId(String newId) {
        return new UpgradeRecipe(newId, input, result, coins, enzymes, chance, bonusPerExtra, loseOnFail, strict, payment);
    }

    public boolean accepts(ItemStack candidate) {
        return ItemMatcher.matches(candidate, input, strict);
    }

    public double chargedCoins() {
        return payment.usesCoins() ? coins : 0;
    }

    public int chargedEnzymes() {
        return payment.usesEnzymes() ? enzymes : 0;
    }

    public double successChance(int extras, double permissionBonus) {
        return Math.min(100.0, chance + extras * bonusPerExtra + permissionBonus);
    }
}
