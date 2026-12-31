<p align="center">
<img src="docs/catclient.png" alt="CatClient" width="240"/>
</p>

# CatClient

CatClient is a Fabric utility client for Minecraft Java Edition, based on Meteor Client.

CatClient by DareTheDev, based on Meteor Client.

## Features

- Two module menus, switchable in GUI settings. ClickGUI is the default: a frosted window with a category sidebar, search, filter pills, and module cards. Dropdown shows a movable column for each category. Left click toggles a module, right click opens its settings.
- 15 bots in a Bots tab.
  - Combat: Crystal PvP, Sword PvP, Mace PvP, UHC PvP, and SMP PvP.
  - Utility: Auto Builder, Area Miner, Auto Ore Miner, Tree Farmer, Elytra Finder, Elytra Pilot, Villager Trader, Base Alert, Anchor Hunter, and Auto TPA.
- Built-in Baritone, used by the miners, Tree Farmer, and Elytra bots.
- Extra modules: Safe Anchor, Auto Crystal, Aim Assist, Trigger Bot, Custom Sky, Auto Spear, Pearl Prediction, and Player ESP.
- PvP modules: Hit Select, Shield Breaker, Auto Double Hand, Pearl Wind Macro, Fast Crystal, and Anchor Macro. `.share-config export` copies every module setting, keybind, favorite, and active state, not only PvP modules. `.share-config import` replaces the current module setup and saves immediately, so export the current setup before importing.
- Base Alert can RTP, scan for storage, spawners, and beds, then log the find and add a waypoint. Chunk Finder highlights new, old, and unusual chunks.
- HUD editor with drag, snap, and scroll-to-resize. Default HUD shows the CatClient watermark, active modules, coordinates, FPS, and ping.
- Friends are ignored by combat targeting that checks friend membership. Enemies are highlighted in ESP and nametags. Waypoints can be sent to Baritone with Go to. Do not install CatClient together with Meteor Client.
- TheAltening Generate & Join uses the saved API key to create an alt, add it, log in, and connect to the selected or last server. The button is on by default and can be turned off. Allow insecure TheAltening login is off by default. When it is on, login still tries HTTPS first, and a failed certificate check is accepted only for the TheAltening auth and session hosts. The alt token can then be read by anyone on the network.

## Supported version

Minecraft Java Edition **26.4.1**, with Fabric.

## Download

Download CatClient from the [Releases](https://github.com/DareTheDev/Cat-client/releases) page. No GitHub sign-in is required.

The current pre-release is [CatClient 1.0.0 Beta 2 for Minecraft 26.4.1](https://github.com/DareTheDev/Cat-client/releases/tag/v1.0.0-beta.2). Download [`catclient-26.4.1-beta.2.jar`](https://github.com/DareTheDev/Cat-client/releases/download/v1.0.0-beta.2/catclient-26.4.1-beta.2.jar). Do not use a `-sources` jar.

The current development work is in [pull request #1](https://github.com/DareTheDev/Cat-client/pull/1).

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft 26.4.1.
2. Install [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 26.4.1.
3. Put the `catclient` jar, not the `-sources` jar, in `.minecraft/mods`.
4. Launch the Fabric profile.

Baritone is bundled inside the CatClient jar, so it does not need to be installed separately.

## Build from source

- Clone this repository.
- Use JDK 25.
- Run `./gradlew build`.

The jars are written to `build/libs/`. Use the jar whose name does not end in `-sources`.

## Usage

- Open the ClickGUI with **Right Shift**.
- Use the sidebar for pinned modules, friends and enemies, waypoints, profiles, GUI settings, and the HUD editor.
- Press Ctrl+F to search modules.
- Chat messages from the client use the `[Cat]` prefix.
- Commands use the `.` prefix by default. For example, `.help` lists commands. The prefix can be changed in the client config.

## Credits

CatClient by DareTheDev, based on Meteor Client.

CatClient is built on [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) by MeteorDevelopment, licensed under GPL-3.0.

Baritone is bundled for pathing. Credit: [Baritone](https://github.com/cabaletta/baritone) by [Cabaletta](https://github.com/cabaletta) and [WagYourTail](https://github.com/wagyourtail), licensed under LGPL-3.0. The Baritone license notice is in [`licenses/BARITONE-NOTICE.txt`](licenses/BARITONE-NOTICE.txt) and [`licenses/BARITONE-LGPL-3.0.txt`](licenses/BARITONE-LGPL-3.0.txt).

Fabric is provided by the [Fabric Team](https://github.com/FabricMC).

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for copyright and attribution.

If you use any code from this project:

- You must disclose the source of your modified work.
- You must state clearly that you are using code from Meteor Client / CatClient.
- Your application must also be licensed under GPL-3.0.

## Disclaimer

Using hack clients on servers can get you banned. You are responsible for how you use CatClient.
