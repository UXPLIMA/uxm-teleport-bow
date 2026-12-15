<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmTeleportBow: shoot, and go where the arrow lands" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-teleport-bow/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-teleport-bow%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-teleport-bow/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-teleport-bow/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmTeleportBow** hands players a bow whose arrow carries them to where it lands. It is a lobby toy: the arrow
does no damage, never runs out, and the landing is checked so a player is never put in a wall or under the
world. Every effect and line a player reads is a plain file, in seven languages.

One jar, nothing else required. WorldGuard, the uxmEssentials guard, Towny and PlaceholderAPI are used when
present.

**[Download](https://github.com/UXPLIMA/uxm-teleport-bow/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmteleportbow)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-teleport-bow/issues)**

## What it does

### Draw, shoot, arrive

<img src="docs/images/draw.jpg" alt="A player in a lobby drawing the teleport bow, with other players behind" width="100%">

The bow is handed out on join, on respawn or on a world change, in the slot you choose, and can be locked in
place. Shoot, and the player is carried to where the arrow lands. A cooldown spaces the shots, a short grace
spares the fall, and a trail of the particle you pick follows the arrow.

### Never in a wall

<img src="docs/images/item.jpg" alt="The Teleport bow tooltip: shoot, and go where the arrow lands; the arrow is never spent" width="100%">

A landing needs clear headroom above it, and a shot into the void or a forbidden place is refused with
its own message. Worlds are allowed or denied by list, and regions of WorldGuard, the uxmEssentials guard or
Towny can keep the bow out. Every moment, from the shot to each refusal, runs the titles, sounds and particles
you list.

## Install

Download `uxmTeleportBow-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-teleport-bow/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/`, set the worlds under `filters.worlds` and run
`/uxmteleportbow reload`. Paper or Folia 26.2 or later, Java 25. More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmteleportbow).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
