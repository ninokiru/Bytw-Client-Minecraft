<p align="center">
<img src="https://meteorclient.com/icon.png" alt="Bytw Client logo" width="15%"/>
</p>

<h1 align="center">Bytw Client</h1>
<p align="center">A Minecraft Fabric utility mod for anarchy servers, forked from Meteor Client.</p>

<div align="center">
    <a href="https://github.com/ninokiru/Bytw-Client-Minecraft/actions/workflows/build.yml"><img src="https://github.com/ninokiru/Bytw-Client-Minecraft/actions/workflows/build.yml/badge.svg" alt="Build"/></a>
    <img src="https://img.shields.io/badge/license-LGPL--3.0-blue.svg" alt="License"/>
    <img src="https://img.shields.io/badge/minecraft-26.4.1-green.svg" alt="Minecraft"/>
</div>

## About

Bytw Client is a fork of [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) — a Fabric utility mod
built for anarchy servers. All credit for the original codebase goes to the Meteor Development team
([MineGame159](https://github.com/MineGame159), [squidoodly](https://github.com/squidoodly),
[seasnail](https://github.com/seasnail8169)) and the many Meteor contributors.

This fork tracks upstream features while applying its own fixes, quality improvements and builds.

## Usage

### Building
- Clone this repository
- Run `./gradlew build`

The built jar is produced in `build/libs/`. Every push to `main` is built by GitHub Actions and uploaded as an
artifact; pushing a `v*` tag also publishes a GitHub Release.

### Installation
Follow the [Meteor installation guide](https://meteorclient.com/faq/installation) — the process is identical.

## Contributions
We will review and help with all reasonable pull requests as long as the guidelines below are met.

- The license header must be applied to all java source code files.
- IDE or system-related files should be added to the `.gitignore`, never committed in pull requests.
- In general, check existing code to make sure your code matches relatively close to the code already in the project.
- Favour readability over compactness.
- If you need help, check out the [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html) for a reference.

## Bugs and Suggestions
Bug reports and suggestions should be made in this repo's [issue tracker](https://github.com/ninokiru/Bytw-Client-Minecraft/issues).

## Credits
[Cabaletta](https://github.com/cabaletta) and [WagYourTail](https://github.com/wagyourtail) for [Baritone](https://github.com/cabaletta/baritone)
The [Fabric Team](https://github.com/FabricMC) for [Fabric](https://github.com/FabricMC/fabric-loader) and [Yarn](https://github.com/FabricMC/yarn)
The [Meteor Development team](https://github.com/MeteorDevelopment) for the original [Meteor Client](https://github.com/MeteorDevelopment/meteor-client)

## Licensing
This project is licensed under the [GNU Lesser General Public License v3.0](https://www.gnu.org/licenses/lgpl-3.0.en.html) (see [LICENSE](LICENSE)); the text of the GNU General Public License v3.0 it incorporates is included in [LICENSE.GPL](LICENSE.GPL).

If you use **ANY** code from the source:
- You must state clearly and obviously to all end users that you are using code from this project.
- You must provide the source code of this project (including your modifications to it) to anyone who receives a binary built from it.
- Linking against this project from a larger work is permitted without requiring the larger work to be LGPL, but any modified version of this project's code itself must be licensed under LGPL-3.0 (or GPL-3.0).
- This project is a fork of [Meteor Client](https://github.com/MeteorDevelopment/meteor-client), originally licensed under GPL-3.0.

*If you have any questions about the original project, check the [Meteor FAQ](https://meteorclient.com/faq).*
