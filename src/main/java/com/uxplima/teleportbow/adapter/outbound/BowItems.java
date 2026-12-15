package com.uxplima.teleportbow.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import com.uxplima.teleportbow.application.message.Keys;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Items;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class BowItems {

    public enum Kind {
        BOW,
        AMMO;

        private String tag() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final NamespacedKey key;
    private final Messages messages;

    public BowItems(NamespacedKey key, Messages messages) {
        this.key = Objects.requireNonNull(key, "key");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    public ItemStack bow(Player viewer, PluginSettings.Bow settings, Duration cooldown) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cooldown, "cooldown");

        ItemBuilder builder = ItemBuilder.of(material(settings.material(), Material.BOW))
                .name(messages.render(viewer, Keys.BOW_NAME))
                .lore(lore(key -> messages.render(viewer, key), settings.loreLines()))
                .glow(settings.glow())
                .unbreakable(settings.unbreakable());
        if (settings.customModelData() > 0) {
            builder.customModelData(settings.customModelData());
        }
        ItemStack bow = stamp(builder.vanillaTooltip(false).build(), Kind.BOW);
        if (!cooldown.isZero() && !cooldown.isNegative()) {
            bow.setData(DataComponentTypes.USE_COOLDOWN, useCooldown(cooldown));
        }
        return bow;
    }

    public ItemStack worded(ItemStack real, PluginSettings.Bow settings, Locale locale, @Nullable String viewerName) {
        Objects.requireNonNull(real, "real");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(locale, "locale");
        Function<MessageKey, Component> words = key -> messages.render(locale, viewerName, key);
        ItemMeta drawn = ItemBuilder.of(real.getType())
                .name(words.apply(Keys.BOW_NAME))
                .lore(lore(words, settings.loreLines()))
                .build()
                .getItemMeta();
        ItemStack shown = real.clone();
        shown.editMeta(meta -> {
            meta.displayName(drawn.displayName());
            meta.lore(drawn.lore());
        });
        return shown;
    }

    private static UseCooldown useCooldown(Duration cooldown) {
        return UseCooldown.useCooldown(Math.max(0.05f, cooldown.toMillis() / 1000f))
                .cooldownGroup(Key.key("uxmteleportbow", "bow"))
                .build();
    }

    public ItemStack ammo(PluginSettings.Ammo settings) {
        Objects.requireNonNull(settings, "settings");
        ItemStack arrow = ItemBuilder.of(material(settings.material(), Material.ARROW))
                .amount(settings.amount())
                .vanillaTooltip(false)
                .build();
        return stamp(arrow, Kind.AMMO);
    }

    public Optional<Kind> kindOf(ItemStack item) {
        if (item.isEmpty()) {
            return Optional.empty();
        }
        return Pdc.read(item).get(key, PersistentDataType.STRING).flatMap(BowItems::parse);
    }

    public boolean isBow(ItemStack item) {
        return kindOf(item).filter(kind -> kind == Kind.BOW).isPresent();
    }

    public boolean isAmmo(ItemStack item) {
        return kindOf(item).filter(kind -> kind == Kind.AMMO).isPresent();
    }

    public boolean isOurs(ItemStack item) {
        return kindOf(item).isPresent();
    }

    private ItemStack stamp(ItemStack item, Kind kind) {
        Items.editPdc(item, pdc -> Pdc.set(pdc, key, PersistentDataType.STRING, kind.tag()));
        return item;
    }

    private static List<Component> lore(Function<MessageKey, Component> words, int lines) {
        List<Component> lore = new ArrayList<>(lines);
        for (int line = 1; line <= lines; line++) {
            lore.add(words.apply(Keys.bowLore(line)));
        }
        return lore;
    }

    private static Optional<Kind> parse(String tag) {
        for (Kind kind : Kind.values()) {
            if (kind.tag().equals(tag)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }

    private static Material material(String name, Material fallback) {
        Material found = Material.getMaterial(name.trim().toUpperCase(Locale.ROOT));
        return found == null ? fallback : found;
    }
}
