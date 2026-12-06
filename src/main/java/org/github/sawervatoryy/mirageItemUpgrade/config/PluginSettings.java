package org.github.sawervatoryy.mirageItemUpgrade.config;

import org.github.sawervatoryy.mirageItemUpgrade.model.PaymentMode;
import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record PluginSettings(MenuLayout layout, Enzymes enzymes, Editor editor, Defaults defaults,
                             Animation animation, Bonus bonus, DefaultRecipes defaultRecipes,
                             ResourcePack resourcePack, Map<String, SoundSpec> sounds) {

    public record Enzymes(String item, boolean glow) {
    }

    public record ResourcePack(boolean enabled, Map<String, String> icons) {
    }

    public record Editor(double coinStep, int enzymeStep, double chanceStep, double bonusStep, int shiftMultiplier) {
    }

    public record Defaults(double coins, int enzymes, double chance, double bonusPerExtra, boolean loseOnFail,
                           boolean strict, PaymentMode payment) {
    }

    public record Animation(boolean enabled, int durationTicks, int intervalTicks, List<String> panes) {
    }

    public record Bonus(String permissionPrefix, double max) {
    }

    public record DefaultRecipes(boolean enabled, List<Double> coins, List<Integer> enzymes, List<Double> chance,
                                 PaymentMode payment) {

        public double coinsAt(int step) {
            return at(coins, step);
        }

        public int enzymesAt(int step) {
            return at(enzymes, step);
        }

        public double chanceAt(int step) {
            return at(chance, step);
        }

        private static <T> T at(List<T> list, int step) {
            return list.get(Math.min(step, list.size() - 1));
        }
    }

    public record SoundSpec(Key key, float volume, float pitch) {

        static Optional<SoundSpec> parse(ConfigurationSection section, ComponentLogger log) {
            String raw = section.getString("sound");
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            try {
                return Optional.of(new SoundSpec(Key.key(raw.toLowerCase(Locale.ROOT)),
                        (float) section.getDouble("volume", 1.0), (float) section.getDouble("pitch", 1.0)));
            } catch (InvalidKeyException ex) {
                log.warn("Некорректный ключ звука {} в config.yml", raw);
                return Optional.empty();
            }
        }

        public Sound toSound() {
            return Sound.sound(key, Sound.Source.PLAYER, volume, pitch);
        }
    }

    private static final List<String> DEFAULT_PANES = List.of(
            "RED_STAINED_GLASS_PANE", "ORANGE_STAINED_GLASS_PANE", "YELLOW_STAINED_GLASS_PANE",
            "LIME_STAINED_GLASS_PANE", "CYAN_STAINED_GLASS_PANE", "LIGHT_BLUE_STAINED_GLASS_PANE",
            "PURPLE_STAINED_GLASS_PANE", "MAGENTA_STAINED_GLASS_PANE");

    public static PluginSettings load(ConfigurationSection config, ComponentLogger log) {
        MenuLayout layout = MenuLayout.load(config.getConfigurationSection("menu"), log);

        String enzymeItem = config.getString("enzymes.item", config.getString("enzymes.material", "PRISMARINE_SHARD"));
        if (!isSpec(enzymeItem)) {
            log.warn("Некорректный предмет ферментов улучшения, используется PRISMARINE_SHARD");
            enzymeItem = "PRISMARINE_SHARD";
        }
        Enzymes enzymes = new Enzymes(enzymeItem, config.getBoolean("enzymes.glow", true));

        Editor editor = new Editor(
                Math.max(0.01, config.getDouble("editor.coin-step", 100)),
                Math.max(1, config.getInt("editor.enzyme-step", 1)),
                Math.max(0.01, config.getDouble("editor.chance-step", 1)),
                Math.max(0.01, config.getDouble("editor.bonus-step", 1)),
                Math.max(1, config.getInt("editor.shift-multiplier", 10)));

        Defaults defaults = new Defaults(
                Math.max(0, config.getDouble("recipe-defaults.coins", 1000)),
                Math.max(0, config.getInt("recipe-defaults.enzymes", 5)),
                Math.clamp(config.getDouble("recipe-defaults.chance", 50), 0, 100),
                Math.clamp(config.getDouble("recipe-defaults.bonus-per-extra", 10), 0, 100),
                config.getBoolean("recipe-defaults.lose-on-fail", true),
                config.getBoolean("recipe-defaults.strict", true),
                PaymentMode.parse(config.getString("recipe-defaults.payment"), PaymentMode.BOTH));

        Animation animation = new Animation(
                config.getBoolean("animation.enabled", true),
                Math.max(2, config.getInt("animation.duration-ticks", 40)),
                Math.max(1, config.getInt("animation.interval-ticks", 2)),
                panes(config.getStringList("animation.panes"), log));

        Bonus bonus = new Bonus(
                config.getString("bonus.permission-prefix", "mirageitemupgrade.bonus."),
                Math.clamp(config.getDouble("bonus.max", 50), 0, 100));

        DefaultRecipes defaultRecipes = new DefaultRecipes(
                config.getBoolean("default-recipes.enabled", true),
                orElse(config.getDoubleList("default-recipes.coins"), List.of(500D, 1500D, 5000D, 15000D)),
                orElse(config.getIntegerList("default-recipes.enzymes"), List.of(1, 3, 8, 20)),
                orElse(config.getDoubleList("default-recipes.chance"), List.of(70D, 55D, 40D, 25D)),
                PaymentMode.parse(config.getString("default-recipes.payment"), PaymentMode.BOTH));

        boolean packEnabled = config.getBoolean("resource-pack.enabled", false);
        Map<String, String> icons = new HashMap<>();
        ConfigurationSection iconSection = config.getConfigurationSection("resource-pack.icons");
        if (iconSection != null) {
            for (String path : iconSection.getKeys(true)) {
                if (iconSection.isString(path)) {
                    String value = iconSection.getString(path, "").trim();
                    if (!value.isEmpty()) {
                        icons.put(path, value);
                    }
                }
            }
        }
        ResourcePack resourcePack = new ResourcePack(packEnabled, Map.copyOf(icons));

        Map<String, SoundSpec> sounds = new HashMap<>();
        ConfigurationSection soundSection = config.getConfigurationSection("sounds");
        if (soundSection != null) {
            for (String name : soundSection.getKeys(false)) {
                ConfigurationSection entry = soundSection.getConfigurationSection(name);
                if (entry != null) {
                    SoundSpec.parse(entry, log).ifPresent(spec -> sounds.put(name, spec));
                }
            }
        }
        return new PluginSettings(layout, enzymes, editor, defaults, animation, bonus, defaultRecipes, resourcePack,
                Map.copyOf(sounds));
    }

    private static <T> List<T> orElse(List<T> list, List<T> fallback) {
        return list.isEmpty() ? fallback : List.copyOf(list);
    }

    private static boolean isSpec(String value) {
        if (value.regionMatches(true, 0, "oraxen:", 0, 7)) {
            return value.length() > 7;
        }
        Material material = Material.matchMaterial(value);
        return material != null && material.isItem();
    }

    private static List<String> panes(List<String> names, ComponentLogger log) {
        List<String> result = names.stream().filter(PluginSettings::isSpec).toList();
        if (result.isEmpty()) {
            if (!names.isEmpty()) {
                log.warn("Список animation.panes некорректен, используется набор по умолчанию");
            }
            return DEFAULT_PANES;
        }
        return result;
    }

    public void play(Player player, String name) {
        SoundSpec spec = sounds.get(name);
        if (spec != null) {
            player.playSound(spec.toSound());
        }
    }
}
