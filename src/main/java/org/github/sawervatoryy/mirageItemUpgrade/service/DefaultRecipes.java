package org.github.sawervatoryy.mirageItemUpgrade.service;

import org.github.sawervatoryy.mirageItemUpgrade.config.PluginSettings;
import org.github.sawervatoryy.mirageItemUpgrade.model.UpgradeRecipe;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class DefaultRecipes {

    private static final List<String> TOOL_TYPES = List.of("SWORD", "PICKAXE", "AXE", "SHOVEL", "HOE");
    private static final List<String> TOOL_TIERS = List.of("WOODEN", "STONE", "IRON", "DIAMOND", "NETHERITE");
    private static final List<String> ARMOR_TYPES = List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");
    private static final List<String> ARMOR_TIERS = List.of("LEATHER", "CHAINMAIL", "IRON", "DIAMOND", "NETHERITE");

    private DefaultRecipes() {
    }

    public static List<UpgradeRecipe> build(PluginSettings settings) {
        List<UpgradeRecipe> recipes = new ArrayList<>();
        addChain(recipes, settings, TOOL_TIERS, TOOL_TYPES);
        addChain(recipes, settings, ARMOR_TIERS, ARMOR_TYPES);
        return recipes;
    }

    private static void addChain(List<UpgradeRecipe> recipes, PluginSettings settings, List<String> tiers,
                                 List<String> types) {
        PluginSettings.DefaultRecipes config = settings.defaultRecipes();
        PluginSettings.Defaults defaults = settings.defaults();
        for (String type : types) {
            for (int step = 0; step < tiers.size() - 1; step++) {
                Material from = Material.matchMaterial(tiers.get(step) + "_" + type);
                Material to = Material.matchMaterial(tiers.get(step + 1) + "_" + type);
                if (from == null || to == null) {
                    continue;
                }
                recipes.add(new UpgradeRecipe("", new ItemStack(from), new ItemStack(to),
                        config.coinsAt(step), config.enzymesAt(step), config.chanceAt(step),
                        defaults.bonusPerExtra(), defaults.loseOnFail(), true, config.payment()));
            }
        }
    }
}
