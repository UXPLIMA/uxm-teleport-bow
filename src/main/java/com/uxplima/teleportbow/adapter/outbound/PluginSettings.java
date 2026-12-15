package com.uxplima.teleportbow.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.uxplima.teleportbow.domain.FilterMode;
import com.uxplima.teleportbow.domain.NameFilter;
import com.uxplima.teleportbow.domain.RegionCheck;
import com.uxplima.teleportbow.domain.RegionFilter;
import com.uxplima.teleportbow.domain.TeleportRules;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources);
    }

    public record Bow(
            String material,
            int slot,
            int loreLines,
            int customModelData,
            boolean glow,
            boolean unbreakable,
            boolean infiniteArrows) {

        public Bow {
            Objects.requireNonNull(material, "material");
            requireSlot("item.bow.slot", slot);
            if (loreLines < 0) {
                throw new IllegalArgumentException("item.bow.lore-lines must not be negative, got: " + loreLines);
            }
            if (customModelData < 0) {
                throw new IllegalArgumentException(
                        "item.bow.custom-model-data must not be negative, got: " + customModelData);
            }
        }
    }

    public record Ammo(boolean enabled, String material, int slot, int amount) {

        public Ammo {
            Objects.requireNonNull(material, "material");
            requireSlot("item.ammo.slot", slot);
            if (amount < 1 || amount > 64) {
                throw new IllegalArgumentException("item.ammo.amount must be between 1 and 64, got: " + amount);
            }
        }
    }

    public record Give(boolean onJoin, boolean onRespawn, boolean onWorldChange, boolean respectWorldFilter) {}

    public record Restrict(boolean locked) {}

    public record Projectile(double damage, double speedMultiplier, boolean allowPickup) {

        public Projectile {
            if (damage < 0.0d || !Double.isFinite(damage)) {
                throw new IllegalArgumentException("teleport.arrow-damage must be zero or more, got: " + damage);
            }
            if (speedMultiplier <= 0.0d || !Double.isFinite(speedMultiplier)) {
                throw new IllegalArgumentException(
                        "teleport.arrow-speed-multiplier must be positive, got: " + speedMultiplier);
            }
        }
    }

    public record Puff(boolean enabled, String particle, int count, double offset, double speed) {

        public Puff {
            Objects.requireNonNull(particle, "particle");
            if (count < 0) {
                throw new IllegalArgumentException("a particle count must not be negative, got: " + count);
            }
            if (offset < 0.0d || speed < 0.0d) {
                throw new IllegalArgumentException("a particle offset and speed must not be negative");
            }
        }
    }

    public record Trail(Puff puff, Duration tick, Duration giveUpAfter) {

        public Trail {
            Objects.requireNonNull(puff, "puff");
            Objects.requireNonNull(tick, "tick");
            Objects.requireNonNull(giveUpAfter, "giveUpAfter");
            if (tick.isZero() || tick.isNegative()) {
                throw new IllegalArgumentException("trail.tick-ms must be positive, got: " + tick);
            }
            if (giveUpAfter.isZero() || giveUpAfter.isNegative()) {
                throw new IllegalArgumentException("trail.give-up-after-ms must be positive, got: " + giveUpAfter);
            }
        }
    }

    public record Effects(
            List<String> shot,
            List<String> departure,
            List<String> arrival,
            List<String> refusedCooldown,
            List<String> refusedWorld,
            List<String> refusedDeparture,
            List<String> refusedDestination,
            List<String> refusedVoid,
            List<String> refusedHeadroom) {

        public Effects {
            shot = List.copyOf(Objects.requireNonNull(shot, "shot"));
            departure = List.copyOf(Objects.requireNonNull(departure, "departure"));
            arrival = List.copyOf(Objects.requireNonNull(arrival, "arrival"));
            refusedCooldown = List.copyOf(Objects.requireNonNull(refusedCooldown, "refusedCooldown"));
            refusedWorld = List.copyOf(Objects.requireNonNull(refusedWorld, "refusedWorld"));
            refusedDeparture = List.copyOf(Objects.requireNonNull(refusedDeparture, "refusedDeparture"));
            refusedDestination = List.copyOf(Objects.requireNonNull(refusedDestination, "refusedDestination"));
            refusedVoid = List.copyOf(Objects.requireNonNull(refusedVoid, "refusedVoid"));
            refusedHeadroom = List.copyOf(Objects.requireNonNull(refusedHeadroom, "refusedHeadroom"));
        }
    }

    public record Snapshot(
            LanguageSettings language,
            Bow bow,
            Ammo ammo,
            Give give,
            Restrict restrict,
            TeleportRules rules,
            Projectile projectile,
            Trail trail,
            Effects effects,
            NameFilter worlds,
            RegionFilter regions) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(bow, "bow");
            Objects.requireNonNull(ammo, "ammo");
            Objects.requireNonNull(give, "give");
            Objects.requireNonNull(restrict, "restrict");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(projectile, "projectile");
            Objects.requireNonNull(trail, "trail");
            Objects.requireNonNull(effects, "effects");
            Objects.requireNonNull(worlds, "worlds");
            Objects.requireNonNull(regions, "regions");
        }
    }

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        return new Snapshot(
                language(config),
                readBow(config),
                readAmmo(config),
                readGive(config),
                readRestrict(config),
                readRules(config),
                readProjectile(config),
                readTrail(config),
                readEffects(config),
                readWorlds(config),
                readRegions(config));
    }

    private static Bow readBow(HoconConfig config) {
        return new Bow(
                config.getString("item.bow.material", "BOW"),
                config.getInt("item.bow.slot", 0),
                config.getInt("item.bow.lore-lines", 2),
                config.getInt("item.bow.custom-model-data", 0),
                config.getBoolean("item.bow.glow", true),
                config.getBoolean("item.bow.unbreakable", true),
                config.getBoolean("item.bow.infinite-arrows", true));
    }

    private static Ammo readAmmo(HoconConfig config) {
        return new Ammo(
                config.getBoolean("item.ammo.enabled", true),
                config.getString("item.ammo.material", "ARROW"),
                config.getInt("item.ammo.slot", 9),
                config.getInt("item.ammo.amount", 1));
    }

    private static Give readGive(HoconConfig config) {
        return new Give(
                config.getBoolean("item.give.on-join", true),
                config.getBoolean("item.give.on-respawn", true),
                config.getBoolean("item.give.on-world-change", true),
                config.getBoolean("item.give.respect-world-filter", true));
    }

    private static Restrict readRestrict(HoconConfig config) {
        return new Restrict(config.getBoolean("item.locked", true));
    }

    private static TeleportRules readRules(HoconConfig config) {
        return new TeleportRules(
                Duration.ofMillis(config.getLong("teleport.cooldown-ms", 3000L)),
                Duration.ofMillis(config.getLong("teleport.fall-damage-grace-ms", 6000L)),
                config.getInt("teleport.headroom-blocks", 2),
                config.getDouble("teleport.void-floor-y", -40.0d),
                config.getBoolean("teleport.refund-cooldown-on-refusal", true));
    }

    private static Projectile readProjectile(HoconConfig config) {
        return new Projectile(
                config.getDouble("teleport.arrow-damage", 0.0d),
                config.getDouble("teleport.arrow-speed-multiplier", 1.6d),
                config.getBoolean("teleport.arrow-allow-pickup", false));
    }

    private static Trail readTrail(HoconConfig config) {
        return new Trail(
                readPuff(config, "trail", "END_ROD", 2, 0.0d, 0.0d),
                Duration.ofMillis(config.getLong("trail.tick-ms", 100L)),
                Duration.ofMillis(config.getLong("trail.give-up-after-ms", 30_000L)));
    }

    private static Puff readPuff(
            HoconConfig config, String base, String particle, int count, double offset, double speed) {
        return new Puff(
                config.getBoolean(base + ".enabled", true),
                config.getString(base + ".particle", particle),
                config.getInt(base + ".count", count),
                config.getDouble(base + ".offset", offset),
                config.getDouble(base + ".speed", speed));
    }

    private static Effects readEffects(HoconConfig config) {
        return new Effects(
                readActions(config, "shot", List.of("[sound] entity.arrow.shoot 1 1.4")),
                readActions(config, "departure", List.of("[particle] portal 40 0.4")),
                readActions(
                        config,
                        "arrival",
                        List.of("[particle] reverse_portal 40 0.4", "[sound] entity.enderman.teleport 1 1")),
                readActions(config, "refused-cooldown", refusal("@refused.cooldown", "block.note_block.bass")),
                readActions(config, "refused-world", refusal("@refused.world", DENIED)),
                readActions(config, "refused-departure", refusal("@refused.departure", DENIED)),
                readActions(config, "refused-destination", refusal("@refused.destination", DENIED)),
                readActions(config, "refused-void", refusal("@refused.void", DENIED)),
                readActions(config, "refused-headroom", refusal("@refused.headroom", DENIED)));
    }

    private static final String DENIED = "block.note_block.didgeridoo";

    private static List<String> refusal(String words, String sound) {
        return List.of("[message] " + words, "[sound] " + sound + " 1 0.7");
    }

    private static List<String> readActions(HoconConfig config, String name, List<String> shipped) {
        if (config.nodeAt("effects", name).virtual()) {
            return shipped;
        }
        return List.copyOf(config.getList("effects." + name, String.class));
    }

    private static NameFilter readWorlds(HoconConfig config) {
        return new NameFilter(
                readMode(config, "filters.worlds.mode", FilterMode.DENY),
                Set.copyOf(config.getList("filters.worlds.list", String.class)));
    }

    private static RegionFilter readRegions(HoconConfig config) {
        return new RegionFilter(
                config.getBoolean("filters.regions.enabled", false),
                readCheck(config),
                new NameFilter(
                        readMode(config, "filters.regions.mode", FilterMode.DENY),
                        Set.copyOf(config.getList("filters.regions.list", String.class))));
    }

    private static FilterMode readMode(HoconConfig config, String path, FilterMode fallback) {
        return switch (config.getString(path, fallback.name()).trim().toUpperCase(Locale.ROOT)) {
            case "ALLOW" -> FilterMode.ALLOW;
            case "DENY" -> FilterMode.DENY;
            default -> fallback;
        };
    }

    private static RegionCheck readCheck(HoconConfig config) {
        return switch (config.getString("filters.regions.check", "BOTH").trim().toUpperCase(Locale.ROOT)) {
            case "DEPARTURE" -> RegionCheck.DEPARTURE;
            case "DESTINATION" -> RegionCheck.DESTINATION;
            default -> RegionCheck.BOTH;
        };
    }

    private static void requireSlot(String path, int slot) {
        if (slot < 0 || slot > 40) {
            throw new IllegalArgumentException(path + " must be a player inventory slot from 0 to 40, got: " + slot);
        }
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
