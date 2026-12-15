package com.uxplima.teleportbow.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.packet.item.ItemView;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BowItemView implements ItemView {

    private final BowItems items;
    private final Supplier<PluginSettings.Bow> settings;
    private final Function<UUID, Optional<Locale>> languageOf;
    private final Function<UUID, @Nullable String> nameOf;

    public BowItemView(
            BowItems items,
            Supplier<PluginSettings.Bow> settings,
            Function<UUID, Optional<Locale>> languageOf,
            Function<UUID, @Nullable String> nameOf) {
        this.items = Objects.requireNonNull(items, "items");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.languageOf = Objects.requireNonNull(languageOf, "languageOf");
        this.nameOf = Objects.requireNonNull(nameOf, "nameOf");
    }

    @Override
    public ItemStack shownTo(UUID viewer, ItemStack real) {
        if (!items.isBow(real)) {
            return real;
        }
        return languageOf
                .apply(viewer)
                .map(language -> items.worded(real, settings.get(), language, nameOf.apply(viewer)))
                .orElse(real);
    }
}
