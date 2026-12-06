package org.github.sawervatoryy.mirageItemUpgrade.gui;

import org.github.sawervatoryy.mirageItemUpgrade.config.Lang;
import org.github.sawervatoryy.mirageItemUpgrade.config.MenuLayout;
import org.github.sawervatoryy.mirageItemUpgrade.config.PluginSettings;
import org.github.sawervatoryy.mirageItemUpgrade.model.UpgradeRecipe;
import org.github.sawervatoryy.mirageItemUpgrade.service.UpgradeOutcome;
import org.github.sawervatoryy.mirageItemUpgrade.service.UpgradeService;
import org.github.sawervatoryy.mirageItemUpgrade.util.ItemMatcher;
import org.github.sawervatoryy.mirageItemUpgrade.util.Numbers;
import org.github.sawervatoryy.mirageItemUpgrade.util.Tasks;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class UpgradeMenu extends Menu {

    private final MenuManager menus;
    private final Player player;
    private final MenuLayout layout;
    private final List<Integer> animationSlots = new ArrayList<>();
    private ScheduledTask animation;
    private int frame;
    private List<ItemStack> frames = List.of();

    public UpgradeMenu(MenuManager menus, Player player) {
        this.menus = menus;
        this.player = player;
        this.layout = menus.settings().layout();
        Set<Integer> reserved = new HashSet<>(layout.extraSlots());
        reserved.addAll(List.of(layout.itemSlot(), layout.resultSlot(), layout.infoSlot(),
                layout.confirmSlot(), layout.closeSlot()));
        for (int slot = 0; slot < MenuLayout.SIZE; slot++) {
            if (!reserved.contains(slot)) {
                animationSlots.add(slot);
            }
        }
        this.inventory = Bukkit.createInventory(this, MenuLayout.SIZE, menus.title(player, "menu.upgrade.title"));
        build();
    }

    private void build() {
        Lang lang = menus.lang();
        restoreFiller();
        inventory.setItem(layout.itemSlot(), null);
        layout.extraSlots().forEach(slot -> inventory.setItem(slot, null));
        inventory.setItem(layout.confirmSlot(), menus.icon("upgrade.confirm", Material.EMERALD,
                lang.get(player, "menu.upgrade.confirm-name"), lang.list(player, "menu.upgrade.confirm-lore")));
        inventory.setItem(layout.closeSlot(), menus.icon("upgrade.close", Material.BARRIER,
                lang.get(player, "menu.upgrade.close-name"), List.of()));
        showIdle();
    }

    private void restoreFiller() {
        ItemStack filler = menus.icons().filler(layout.filler());
        animationSlots.forEach(slot -> inventory.setItem(slot, filler));
    }

    private void showIdle() {
        Lang lang = menus.lang();
        inventory.setItem(layout.resultSlot(), menus.icon("upgrade.result-empty", Material.GRAY_STAINED_GLASS_PANE,
                lang.get(player, "menu.upgrade.result-empty-name"), lang.list(player, "menu.upgrade.result-empty-lore")));
        inventory.setItem(layout.infoSlot(), menus.icon("upgrade.info-idle", Material.PAPER,
                lang.get(player, "menu.upgrade.info-idle-name"), lang.list(player, "menu.upgrade.info-idle-lore")));
    }

    private void refresh() {
        Lang lang = menus.lang();
        ItemStack main = inventory.getItem(layout.itemSlot());
        if (ItemMatcher.isEmpty(main)) {
            showIdle();
            return;
        }
        Optional<UpgradeRecipe> found = menus.recipes().find(main);
        if (found.isEmpty()) {
            inventory.setItem(layout.resultSlot(), menus.icon("upgrade.result-none", Material.BARRIER,
                    lang.get(player, "menu.upgrade.result-none-name"), lang.list(player, "menu.upgrade.result-none-lore")));
            inventory.setItem(layout.infoSlot(), menus.icon("upgrade.info-idle", Material.PAPER,
                    lang.get(player, "menu.upgrade.info-idle-name"), lang.list(player, "menu.upgrade.info-idle-lore")));
            return;
        }
        UpgradeRecipe recipe = found.get();
        int extras = countExtras(main);
        double permissionBonus = menus.upgrades().permissionBonus(player);
        double coins = recipe.chargedCoins();
        int enzymes = recipe.chargedEnzymes();
        TagResolver[] resolvers = {
                Placeholder.unparsed("coins", menus.economy().format(coins)),
                Placeholder.unparsed("enzymes", String.valueOf(enzymes)),
                Placeholder.unparsed("base-chance", Numbers.plain(recipe.chance())),
                Placeholder.unparsed("extras", String.valueOf(extras)),
                Placeholder.unparsed("max-extras", String.valueOf(layout.extraSlots().size())),
                Placeholder.unparsed("bonus", Numbers.plain(recipe.bonusPerExtra())),
                Placeholder.unparsed("perm-bonus", Numbers.plain(permissionBonus)),
                Placeholder.unparsed("chance", Numbers.plain(recipe.successChance(extras, permissionBonus))),
                Placeholder.component("lose", lang.get(recipe.loseOnFail() ? "word.enabled" : "word.disabled")),
                Placeholder.component("payment", lang.get(recipe.payment().langKey()))
        };
        List<Component> lore = new ArrayList<>(lang.list(player, "menu.upgrade.info-top", resolvers));
        if (coins > 0) {
            lore.addAll(lang.list(player, "menu.upgrade.info-cost-coins", resolvers));
        }
        if (enzymes > 0) {
            lore.addAll(lang.list(player, "menu.upgrade.info-cost-enzymes", resolvers));
        }
        if (coins <= 0 && enzymes <= 0) {
            lore.addAll(lang.list(player, "menu.upgrade.info-cost-free", resolvers));
        }
        lore.addAll(lang.list(player, "menu.upgrade.info-chance", resolvers));
        if (permissionBonus > 0) {
            lore.addAll(lang.list(player, "menu.upgrade.info-perm-bonus", resolvers));
        }
        inventory.setItem(layout.resultSlot(), recipe.result());
        inventory.setItem(layout.infoSlot(), menus.icon("upgrade.info", Material.PAPER, lang.get(player, "menu.upgrade.info-name"), lore));
    }

    private int countExtras(ItemStack main) {
        int count = 0;
        for (int slot : layout.extraSlots()) {
            ItemStack extra = inventory.getItem(slot);
            if (!ItemMatcher.isEmpty(extra) && ItemMatcher.same(extra, main)) {
                count++;
            }
        }
        return count;
    }

    private void scheduleRefresh() {
        Tasks.sync(menus.plugin(), player, this::refresh);
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        if (animation != null) {
            event.setCancelled(true);
            return;
        }
        int raw = event.getRawSlot();
        if (raw < 0) {
            return;
        }
        if (event.getClick() == ClickType.DOUBLE_CLICK || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }
        if (raw < inventory.getSize()) {
            if (layout.isInteractive(raw)) {
                scheduleRefresh();
                return;
            }
            event.setCancelled(true);
            if (raw == layout.confirmSlot()) {
                confirm();
            } else if (raw == layout.closeSlot()) {
                Tasks.sync(menus.plugin(), player, player::closeInventory);
            }
            return;
        }
        if (event.getClick().isShiftClick()) {
            event.setCancelled(true);
            moveFromBottom(event);
            return;
        }
        scheduleRefresh();
    }

    private void moveFromBottom(InventoryClickEvent event) {
        ItemStack current = event.getCurrentItem();
        if (ItemMatcher.isEmpty(current)) {
            return;
        }
        ItemStack main = inventory.getItem(layout.itemSlot());
        if (ItemMatcher.isEmpty(main)) {
            inventory.setItem(layout.itemSlot(), current.clone());
            event.setCurrentItem(null);
        } else if (ItemMatcher.same(current, main)) {
            for (int slot : layout.extraSlots()) {
                if (ItemMatcher.isEmpty(inventory.getItem(slot))) {
                    ItemStack single = current.clone();
                    single.setAmount(1);
                    inventory.setItem(slot, single);
                    current.setAmount(current.getAmount() - 1);
                    event.setCurrentItem(current.getAmount() <= 0 ? null : current);
                    break;
                }
            }
        }
        refresh();
    }

    private void confirm() {
        Optional<UpgradeOutcome.Rejected> rejected = menus.upgrades().check(player, inventory, layout);
        if (rejected.isPresent()) {
            deliver(rejected.get());
            return;
        }
        PluginSettings.Animation settings = menus.settings().animation();
        if (!settings.enabled()) {
            finish();
            return;
        }
        frame = 0;
        frames = settings.panes().stream().map(spec -> menus.icons().filler(spec)).toList();
        int totalFrames = Math.max(1, settings.durationTicks() / settings.intervalTicks());
        animation = player.getScheduler().runAtFixedRate(menus.plugin(), task -> {
            if (frame >= totalFrames) {
                stopAnimation();
                finish();
                return;
            }
            drawFrame();
            frame++;
        }, null, 1L, settings.intervalTicks());
    }

    private void drawFrame() {
        for (int index = 0; index < animationSlots.size(); index++) {
            inventory.setItem(animationSlots.get(index), frames.get((index + frame) % frames.size()));
        }
        menus.settings().play(player, "tick");
    }

    private void stopAnimation() {
        if (animation != null) {
            animation.cancel();
            animation = null;
        }
    }

    private void finish() {
        restoreFiller();
        deliver(menus.upgrades().attempt(player, inventory, layout));
        refresh();
    }

    private void deliver(UpgradeOutcome outcome) {
        Lang lang = menus.lang();
        PluginSettings settings = menus.settings();
        switch (outcome) {
            case UpgradeOutcome.Rejected rejected -> {
                lang.send(player, rejected.key(), rejected.resolver());
                settings.play(player, "error");
            }
            case UpgradeOutcome.Success success -> {
                lang.send(player, "upgrade.success",
                        Placeholder.component("result", success.result().effectiveName()),
                        UpgradeService.chanceResolver(success.chance()));
                settings.play(player, "success");
            }
            case UpgradeOutcome.Failure failure -> {
                lang.send(player, failure.itemLost() ? "upgrade.failure-lost" : "upgrade.failure-kept",
                        UpgradeService.chanceResolver(failure.chance()));
                settings.play(player, "failure");
            }
        }
        if (outcome instanceof UpgradeOutcome.Rejected) {
            refresh();
        }
    }

    @Override
    public void handleDrag(InventoryDragEvent event) {
        if (animation != null) {
            event.setCancelled(true);
            return;
        }
        int size = inventory.getSize();
        for (int raw : event.getRawSlots()) {
            if (raw < size && !layout.isInteractive(raw)) {
                event.setCancelled(true);
                return;
            }
        }
        scheduleRefresh();
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        stopAnimation();
        giveBack(layout.itemSlot());
        layout.extraSlots().forEach(this::giveBack);
    }

    private void giveBack(int slot) {
        ItemStack stack = inventory.getItem(slot);
        if (ItemMatcher.isEmpty(stack)) {
            return;
        }
        inventory.setItem(slot, null);
        player.getInventory().addItem(stack)
                .values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }
}
