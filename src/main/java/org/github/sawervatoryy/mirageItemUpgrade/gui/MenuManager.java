package org.github.sawervatoryy.mirageItemUpgrade.gui;

import org.github.sawervatoryy.mirageItemUpgrade.MirageItemUpgrade;
import org.github.sawervatoryy.mirageItemUpgrade.config.Lang;
import org.github.sawervatoryy.mirageItemUpgrade.config.PluginSettings;
import org.github.sawervatoryy.mirageItemUpgrade.model.RecipeDraft;
import org.github.sawervatoryy.mirageItemUpgrade.repository.RecipeRepository;
import org.github.sawervatoryy.mirageItemUpgrade.service.EconomyService;
import org.github.sawervatoryy.mirageItemUpgrade.service.UpgradeService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class MenuManager {

    private final MirageItemUpgrade plugin;
    private final Lang lang;
    private final RecipeRepository recipes;
    private final UpgradeService upgrades;
    private final EconomyService economy;
    private final Icons icons;

    public MenuManager(MirageItemUpgrade plugin, Lang lang, RecipeRepository recipes, UpgradeService upgrades,
                       EconomyService economy, Icons icons) {
        this.plugin = plugin;
        this.lang = lang;
        this.recipes = recipes;
        this.upgrades = upgrades;
        this.economy = economy;
        this.icons = icons;
    }

    public MirageItemUpgrade plugin() {
        return plugin;
    }

    public Lang lang() {
        return lang;
    }

    public PluginSettings settings() {
        return plugin.settings();
    }

    public RecipeRepository recipes() {
        return recipes;
    }

    public UpgradeService upgrades() {
        return upgrades;
    }

    public EconomyService economy() {
        return economy;
    }

    public Icons icons() {
        return icons;
    }

    public ItemStack icon(String key, Material fallback, Component name, List<Component> lore) {
        return GuiItems.of(icons.icon(key, fallback), name, lore);
    }

    public Component title(Player player, String key, TagResolver... resolvers) {
        String effective = settings().resourcePack().enabled() ? key + "-pack" : key;
        return lang.get(player, effective, resolvers);
    }

    public void openUpgrade(Player player) {
        player.openInventory(new UpgradeMenu(this, player).getInventory());
    }

    public void openList(Player player, int page) {
        player.openInventory(new RecipeListMenu(this, player, page).getInventory());
    }

    public void openEditor(Player player, RecipeDraft draft) {
        player.openInventory(new RecipeEditorMenu(this, player, draft).getInventory());
    }
}
