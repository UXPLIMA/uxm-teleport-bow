package com.uxplima.teleportbow.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    LANGUAGE_CURRENT("language.current", "<tag:'BOW'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'BOW'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'BOW'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'BOW'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'BOW'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER("language.set-player", "<tag:'BOW'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'BOW'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'BOW'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'BOW'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'BOW'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    USAGE("admin.usage", "<tag:'BOW'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'BOW'> <body>uxmTeleportBow <value><version>"),
    RELOADED("admin.reloaded", "<tag:'BOW'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),

    PLAYER_ONLY("error.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),

    BOW_NAME("item.bow-name", "<h:'Teleport Bow':1>"),
    ITEM_BOW_LORE_1("item.bow-lore-1", "<subtext>Shoot, and go where the arrow lands."),
    ITEM_BOW_LORE_2("item.bow-lore-2", "<dim>You cannot drop this."),

    GIVEN("give.given", "<tag:'BOW'> <body>The teleport bow is yours."),
    GIVEN_TO("give.given-to", "<tag:'BOW'> <body>The teleport bow is now with <value><player><body>."),

    REFUSED_COOLDOWN(
            "refused.cooldown", "<etag:'ERROR'> <body>Wait <value><seconds><body> seconds before you shoot again."),
    REFUSED_WORLD("refused.world", "<etag:'ERROR'> <body>The teleport bow does nothing in <value><world><body>."),
    REFUSED_DEPARTURE("refused.departure", "<etag:'ERROR'> <body>You may not leave this area with the bow."),
    REFUSED_DESTINATION("refused.destination", "<etag:'ERROR'> <body>You may not teleport into that area."),
    REFUSED_VOID("refused.void", "<etag:'ERROR'> <body>The arrow fell too far. You stay where you are."),
    REFUSED_HEADROOM("refused.headroom", "<etag:'ERROR'> <body>There is no room to stand where the arrow landed."),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'BOW'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");

    public static MessageKey bowLore(int line) {
        if (line < 1) {
            throw new IllegalArgumentException("a lore line is numbered from 1, got: " + line);
        }
        return MessageKey.of("item.bow-lore-" + line, "Shoot, and go where the arrow lands.");
    }

    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
