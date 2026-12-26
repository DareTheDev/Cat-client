<p align="center">
<img src="src/main/resources/assets/catclient/icon.png" alt="CatClient logo" width="15%"/>
</p>

<h1 align="center">CatClient</h1>
<p align="center">A Fabric utility client for Minecraft Java Edition, based on Meteor Client.</p>

**Based on Meteor Client.** CatClient is a GPL-3.0 fork of [Meteor Client](https://github.com/MeteorDevelopment/meteor-client). Original Meteor copyright notices and the LICENSE file are kept in this repository.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) for the Minecraft version this build targets (see `gradle/libs.versions.toml`, currently **26.4.1**).
2. Download or build the CatClient jar.
3. Drop the jar into your Minecraft `mods` folder.
4. Launch the Fabric profile.

Baritone is bundled with Meteor's pathing integration when available. Credit: [Baritone](https://github.com/cabaletta/baritone) (LGPL-3.0).

## Build

- Clone this repository
- Use JDK 25
- Run `./gradlew build`

The jar is written to `build/libs/`.

## GUI

Open the GUI with Right Shift.

- **ClickGUI**: single window, category sidebar, module cards, search, and a Bots tab
- **Dropdown**: classic movable category cards

Switch modes in GUI settings (`gui-mode`).

## Credits

- [Meteor Development](https://github.com/MeteorDevelopment/meteor-client) for Meteor Client
- [Cabaletta](https://github.com/cabaletta) and [WagYourTail](https://github.com/wagyourtail) for [Baritone](https://github.com/cabaletta/baritone)
- The [Fabric Team](https://github.com/FabricMC) for Fabric

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).

If you use **any** code from this project:
- You must disclose the source of your modified work
- You must state clearly that you are using code from Meteor Client / CatClient
- Your application must also be licensed under GPL-3.0
