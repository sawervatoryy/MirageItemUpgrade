package org.github.sawervatoryy.mirageItemUpgrade.model;

import java.util.Locale;

public enum PaymentMode {
    BOTH,
    COINS,
    ENZYMES;

    public boolean usesCoins() {
        return this != ENZYMES;
    }

    public boolean usesEnzymes() {
        return this != COINS;
    }

    public PaymentMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public String langKey() {
        return "payment." + name().toLowerCase(Locale.ROOT);
    }

    public static PaymentMode parse(String raw, PaymentMode fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
