package com.uxplima.teleportbow.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.uxmlib.condition.ItemStore;
import com.uxplima.uxmlib.condition.Wallet;
import com.uxplima.uxmlib.condition.action.ActionContext;
import com.uxplima.uxmlib.condition.action.ActionCostException;
import com.uxplima.uxmlib.condition.action.ActionList;
import com.uxplima.uxmlib.condition.wallet.BridgedWallet;
import com.uxplima.uxmlib.condition.wallet.Economies;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.message.MessageKey;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;

public final class BowMoments {

    private static final String KEY_MARK = "@";

    private static final String BROADCAST = "[broadcast]";

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;

    private final Wallet wallet;
    private final Styler styler;

    public BowMoments(Server server, Scheduler scheduler, Messages messages, Styler styler) {
        this.server = Objects.requireNonNull(server, "server");
        this.wallet = BridgedWallet.ofServer(Economies.vault(), System.getLogger("uxmTeleportBow"));
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.styler = Objects.requireNonNull(styler, "styler");
    }

    public void fire(Player player, List<String> lines, TagResolver... values) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(values, "values");
        if (lines.isEmpty()) {
            return;
        }
        ActionContext everybody = contextFor(player, server, player, values);
        for (String line : lines) {
            if (namesAKey(line) && reachesEverybody(line)) {
                for (Player viewer : server.getOnlinePlayers()) {
                    run(line, contextFor(player, viewer, viewer, values));
                }
                continue;
            }
            run(line, everybody);
        }
    }

    private static boolean namesAKey(String line) {
        int close = line.indexOf(']');
        return close >= 0 && line.substring(close + 1).strip().startsWith(KEY_MARK);
    }

    private static boolean reachesEverybody(String line) {
        int close = line.indexOf(']');
        return close >= 0 && line.substring(0, close + 1).strip().equals(BROADCAST);
    }

    private void run(String line, ActionContext context) {
        try {
            ActionList.parse(List.of(line)).run(context);
        } catch (IllegalArgumentException unreadable) {
            server.getLogger()
                    .warning("This line of an effects list cannot be read, so it did nothing: " + line + " ("
                            + unreadable.getMessage() + ")");
        } catch (ActionCostException unaffordable) {
            server.getLogger()
                    .fine("This line of an effects list asked for a cost the player could not pay: " + line + " ("
                            + unaffordable.getMessage() + ")");
        }
    }

    private ActionContext contextFor(Player player, Audience room, Player reader, TagResolver... values) {
        return ActionContext.builder(Operands.standard())
                .style(line -> styler.tokens(line, messages.localeOf(reader)))
                .words(path ->
                        MiniMessage.miniMessage().serialize(messages.render(reader, MessageKey.of(path, path), values)))
                .perReader(
                        (each, path) -> MiniMessage.miniMessage()
                                .serialize(messages.render(each, MessageKey.of(path, path), values)),
                        (each, line) -> styler.tokens(line, messages.localeOf(each)))
                .player(player)
                .itemStore(ItemStore.inventory())
                .wallet(wallet)
                .broadcast(room)
                .consoleSink(line -> scheduler.global(() -> server.dispatchCommand(server.getConsoleSender(), line)))
                .barShown((shownTo, shownBar) -> {})
                .playerSink(line -> server.dispatchCommand(player, line))
                .later(takesTheBarDown(player))
                .build();
    }

    private BiConsumer<Duration, Runnable> takesTheBarDown(Player subject) {
        return (delay, what) -> scheduler.entityLater(subject, delay, what);
    }
}
