package com.uxplima.teleportbow.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.teleportbow.adapter.inbound.command.AdminCommand;
import com.uxplima.teleportbow.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.teleportbow.adapter.inbound.listener.BowDeliveryListener;
import com.uxplima.teleportbow.adapter.inbound.listener.BowMoments;
import com.uxplima.teleportbow.adapter.inbound.listener.FallGraceListener;
import com.uxplima.teleportbow.adapter.inbound.listener.LanguageListener;
import com.uxplima.teleportbow.adapter.inbound.listener.TeleportBowListener;
import com.uxplima.teleportbow.adapter.outbound.ArrowTrails;
import com.uxplima.teleportbow.adapter.outbound.BowDelivery;
import com.uxplima.teleportbow.adapter.outbound.BowItemView;
import com.uxplima.teleportbow.adapter.outbound.BowItems;
import com.uxplima.teleportbow.adapter.outbound.HeldBow;
import com.uxplima.teleportbow.adapter.outbound.LibraryRegionQuery;
import com.uxplima.teleportbow.adapter.outbound.ParticleTrailPainter;
import com.uxplima.teleportbow.adapter.outbound.PluginHealth;
import com.uxplima.teleportbow.adapter.outbound.PluginSettings;
import com.uxplima.teleportbow.adapter.outbound.ServerEffects;
import com.uxplima.teleportbow.adapter.outbound.TeleportBowPlaceholders;
import com.uxplima.teleportbow.application.CheckArrival;
import com.uxplima.teleportbow.application.CheckDeparture;
import com.uxplima.teleportbow.application.ShootTeleportBow;
import com.uxplima.teleportbow.application.message.Keys;
import com.uxplima.teleportbow.application.port.RegionQuery;
import com.uxplima.teleportbow.domain.FallGrace;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandLine;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.PlayerCooldowns;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.item.HeldItemGuard;
import com.uxplima.uxmlib.packet.item.ItemViews;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String THEME_FOLDER = "uxmTheme";

    private boolean placeholdersPublished;

    private static final String MESSAGES = "messages";

    private static final Duration SWEEP = Duration.ofMinutes(2L);

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Runnable unpublish;

    private @Nullable Messages messages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable LanguageResolver resolver;

    private @Nullable Languages languages;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle saveTask;

    private static final java.time.Duration SAVE_PERIOD = java.time.Duration.ofMinutes(5L);

    private static final java.time.Duration LANGUAGE_WATCH = java.time.Duration.ofSeconds(1L);

    private @Nullable ItemViews itemViews;

    private @Nullable ArrowTrails trails;
    private @Nullable TaskHandle sweep;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Path dataFolder = plugin.getDataFolder().toPath();
        Scheduler scheduler = new PaperScheduler(plugin);
        this.languages = readLanguages();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver languageResolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        this.resolver = languageResolver;
        LanguageChoices languageChoices = new LanguageChoices(
                this::foundLocales, languageResolver, settings.current().language());

        Messages messages = buildMessages(languageResolver);
        this.messages = messages;
        settings.afterReload(this::reloadMessages);

        PlayerCooldowns cooldowns = PlayerCooldowns.create();
        FallGrace fallGrace = new FallGrace();
        HeldBow heldBow = new HeldBow();
        ServerEffects effects = new ServerEffects();

        BowItems items = new BowItems(new NamespacedKey(plugin, "item"), messages);
        NamespacedKey arrowKey = new NamespacedKey(plugin, "arrow-shooter");

        RegionQuery regions = openRegionQuery();
        ShootTeleportBow shoot = new ShootTeleportBow(
                cooldowns,
                () -> settings.current().rules(),
                () -> settings.current().worlds());
        CheckArrival arrival = new CheckArrival(
                regions,
                () -> settings.current().rules(),
                () -> settings.current().regions());
        CheckDeparture departure =
                new CheckDeparture(regions, () -> settings.current().regions());

        ArrowTrails openTrails = new ArrowTrails(
                scheduler,
                new ParticleTrailPainter(
                        scheduler, effects, () -> settings.current().trail().puff()),
                settings.current().trail().tick(),
                settings.current().trail().giveUpAfter());
        this.trails = openTrails;

        BowDelivery delivery = new BowDelivery(scheduler, items, heldBow, settings);

        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        new TeleportBowListener(
                                plugin.getServer(),
                                scheduler,
                                items,
                                shoot,
                                arrival,
                                departure,
                                cooldowns,
                                fallGrace,
                                openTrails,
                                new BowMoments(plugin.getServer(), scheduler, messages, styler()),
                                heldBow,
                                settings,
                                arrowKey),
                        plugin);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        new HeldItemGuard(item -> settings.current().restrict().locked() && items.isOurs(item)),
                        plugin);
        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        new BowDeliveryListener(delivery, items, heldBow, cooldowns, fallGrace, settings), plugin);
        plugin.getServer().getPluginManager().registerEvents(new FallGraceListener(fallGrace), plugin);

        this.sweep = scheduler.asyncTimer(SWEEP, SWEEP, handle -> {
            long now = System.currentTimeMillis();
            cooldowns.purgeExpired();
            fallGrace.purgeExpired(now);
        });

        registerCommands(dataFolder, scheduler, delivery, messages, languageChoices);
        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(languageResolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());
        ItemViews views = new ItemViews(
                plugin,
                scheduler,
                new BowItemView(items, () -> settings.current().bow(), this::languageOf, viewer -> {
                    Player online = plugin.getServer().getPlayer(viewer);
                    return online == null ? null : online.getName();
                }));
        views.followLanguage(holder -> messages.localeOf(holder).toLanguageTag(), LANGUAGE_WATCH);
        views.install();
        this.itemViews = views;
        registerPlaceholders(cooldowns, heldBow);
        warnAboutMissingRegionPlugin(regions);
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        return java.util.List.of(PluginHealth.placeholders(() -> placeholdersPublished));
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    void shutdown() {
        Operands.forgetEverything();
        takeThePlaceholdersDown();
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        if (itemViews != null) {
            itemViews.uninstall();
            itemViews = null;
        }
        saveChoices();
        if (sweep != null) {
            sweep.cancel();
            sweep = null;
        }
        if (trails != null) {
            trails.close();
            trails = null;
        }
    }

    private RegionQuery openRegionQuery() {
        return new LibraryRegionQuery(plugin.getServer());
    }

    private void warnAboutMissingRegionPlugin(RegionQuery regions) {
        if (settings.current().regions().enabled() && !regions.isAvailable()) {
            plugin.getSLF4JLogger()
                    .warn(
                            "filters.regions.enabled is true, but no region plugin (WorldGuard, the uxmEssentials guard or"
                                    + " Towny) is running. No region is checked.");
        }
    }

    private Optional<Locale> languageOf(UUID viewer) {
        ItemViews views = itemViews;
        return views == null ? Optional.empty() : views.languageOf(viewer).map(Locale::forLanguageTag);
    }

    private void registerPlaceholders(PlayerCooldowns cooldowns, HeldBow heldBow) {
        this.unpublish = PlaceholderExpansions.registered(
                        TeleportBowPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry().fallback(new TeleportBowPlaceholders(cooldowns, heldBow)),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
        this.placeholdersPublished = unpublish != null;
    }

    private void registerCommands(
            Path dataFolder,
            Scheduler scheduler,
            BowDelivery delivery,
            Messages messages,
            LanguageChoices languageChoices) {
        ConfiguredCommands commands = ConfiguredCommands.load(dataFolder.resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(languageChoices));

        if (commands.isEnabled(AdminCommand.KEY, "uxmteleportbow")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            delivery,
                            messages,
                            plugin.getPluginMeta().getVersion(),
                            scheduler,
                            this::healthChecks,
                            languageChoices,
                            () -> settings.current().language()),
                    resolvers,
                    scheduler);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private Messages buildMessages(LocaleSource locales) {
        return new Messages(loadCatalog(), locales);
    }

    private Locale defaultLocale() {
        return settings.current().language().defaultLocale();
    }

    private void reloadMessages() {
        if (messages == null) {
            return;
        }
        styler().reload(loadTheme());
        this.languages = readLanguages();
        reportLanguageProblems();
        LanguageResolver current = resolver;
        messages.reload(
                loadCatalog(),
                current == null ? LocaleSource.ofDefault(defaultLocale()) : current,
                Map.of(),
                TagResolver.empty());
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        Languages read = languages;
        if (read == null) {
            return;
        }
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private MessageCatalog loadCatalog() {
        Languages read = languages;
        if (read == null) {
            read = readLanguages();
            this.languages = read;
        }
        return styler().style(read.catalog(), everyKey(), read.entries(), defaultLocale());
    }

    private java.util.Set<Locale> foundLocales() {
        Languages read = languages;
        return read == null ? java.util.Set.of(defaultLocale()) : read.locales();
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private static List<MessageKey> everyKey() {
        List<MessageKey> keys = new ArrayList<>(List.of(Keys.values()));
        keys.addAll(List.of(CommandLine.values()));
        return keys;
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
