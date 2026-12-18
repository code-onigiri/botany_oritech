# Botany Oritech

**Summary:** Craft upgrades for Oritech machines with Botania materials, power your factory with mana, or turn surplus FE into mana.

## Description

Botania supplies the crafting stations, mana and Sparks. Oritech machines accept Botany Addons alongside their regular upgrades, and energy cables carry FE between the factory and the two conversion machines. JEI is optional and shows the recipes.

- **Forge 1.20.1:** Botania + Oritech Backported
- **NeoForge 1.21.1:** Botania Revived + Oritech

Start by crafting an Uninfused Botany Addon and dropping it into a Mana Pool. Upgrade it through the Runic Altar and Terrestrial Agglomeration Plate.

Attach up to 12 Botany Addons to an Oritech processing machine. Mix tiers I–IV with ordinary Oritech addons. Each tier adds 5% processing speed and 1% power draw per tick. For example, a tier IV addon gives 20% more speed for 4% more FE per tick.

- **Mana Converter:** put matching Sparks on a Mana Pool and the Converter, then connect an energy cable. By default, 1,000 mana produces 20,000 FE.
- **Mana Infuser:** connect power and right-click with an empty hand to cycle through Spark → Down → Up → North → South → West → East. Shift-right-click to go backwards. The action bar shows the selected output, stored mana and FE. Place a pool on the chosen side, or use two ordinary Sparks of the same color within 12 blocks for Spark output. By default, 20,000 FE produces 800 mana.

Install on both client and server. Back up your world before testing a beta. This is an independent addon, not an official release by either mod team.

## File: Botany Oritech 0.2.0 — Forge 1.20.1 (Beta)

- File: `botany_oritech-forge-1.20.1-0.2.0.jar` · Java 17 · Forge 47.4.28
- Required relations: [Botania](https://www.curseforge.com/minecraft/mc-mods/botania/files/8901969) and [Oritech Backported](https://www.curseforge.com/minecraft/mc-mods/oritech-backported/files/10210002). Install their dependencies, including Patchouli, Architectury API and GeckoLib.
- Optional: [JEI](https://www.curseforge.com/minecraft/mc-mods/jei).
- Changelog: Adds four Botany Addon tiers, Mana Converter, Mana Infuser, configurable conversion rates and limits, and English and Japanese translations.

## File: Botany Oritech 0.2.0 — NeoForge 1.21.1 (Beta)

- File: `botany_oritech-neoforge-1.21.1-0.2.0.jar` · Java 21 · NeoForge 21.1.264
- Required relations: [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived/files/10398469) and [Oritech](https://www.curseforge.com/minecraft/mc-mods/oritech/files/9872030). Install Patchouli 93, Architectury API, GeckoLib and Athena as well.
- Optional: [JEI](https://www.curseforge.com/minecraft/mc-mods/jei).
- Changelog: Ports the four upgrades and both conversion machines to NeoForge. Uses Botania Revived instead of official Botania, and official Oritech instead of Backported. Do not mix jars from different Minecraft versions.

## Project settings

Minecraft Mods · Technology / Magic · MIT License · Logo: `src/main/resources/botany_oritech.png`. Use the summary and description above for the project page; set dependencies on each file separately.
