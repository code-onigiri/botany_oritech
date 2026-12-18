# Botany Oritech

Upgrade Oritech machines with Botania materials. Power your factory with mana, or turn surplus FE back into mana.

[Download the mod](https://github.com/code-onigiri/botany_oritech/releases) · [日本語](#日本語) · [MIT License](LICENSE)

![Oritech Speed Addon on the left, followed by Botany Addons I through IV](docs/addons.png)

## Installation

Download **one `.jar`** matching your Minecraft version and loader. Install it on both the client and server, along with the two mods in the matching row and their dependencies. Back up your world before trying a beta.

| Minecraft | Loader / Java | Tested mod pair | Source |
| --- | --- | --- | --- |
| 1.20.1 | Forge 47.4.28 / Java 17 | [Botania 456](https://www.curseforge.com/minecraft/mc-mods/botania/files/8901969) + [Oritech Backported 1.2.13.6](https://www.curseforge.com/minecraft/mc-mods/oritech-backported/files/10210002) | [1.20.1-forge](https://github.com/code-onigiri/botany_oritech/tree/1.20.1-forge) |
| 1.21.1 | NeoForge 21.1.264 / Java 21 | [Botania Revived 3.0.8](https://www.curseforge.com/minecraft/mc-mods/botania-revived/files/10398469) + [Oritech 1.2.14](https://www.curseforge.com/minecraft/mc-mods/oritech/files/9872030) | [1.21.1-neoforge](https://github.com/code-onigiri/botany_oritech/tree/1.21.1-neoforge) |

[JEI](https://www.curseforge.com/minecraft/mc-mods/jei) is optional. Search for `@botany_oritech` to see the recipes.

## Your first upgrade

1. Combine 1 Speed Addon, 2 Plastic Sheets, 2 Livingwood Logs, 2 Redstone Dust and 1 Mana Powder in any arrangement on a crafting table.
2. Drop the **Uninfused Botany Addon** into a Mana Pool with at least 5,000 mana to get tier I.
3. Attach it to an Oritech processing machine, or upgrade it at a Runic Altar for tiers II and III. Use a Terrestrial Agglomeration Plate for tier IV.

Mix up to 12 Botany Addons per machine alongside regular Oritech addons. Each tier adds **5% processing speed** and **1% power draw per tick**. For example, one tier IV and one tier II together give +30% speed for +6% FE/t.

## Mana and power

![Mana Converter on the left and Mana Infuser on the right](docs/machines.png)

| Machine | Default conversion | Setup |
| --- | --- | --- |
| Mana Converter | 1,000 mana → 20,000 FE | Put Sparks on the source Mana Pool and the Converter. Connect an energy cable to a horizontal side. |
| Mana Infuser | 20,000 FE → 800 mana | Connect power. Use Sparks to supply a distant Mana Pool, or select the side touching an adjacent pool. |

For wireless transfer, use two ordinary Sparks of the same color within 12 blocks of each other. The default round trip returns 80% of the original mana.

**Right-click the Infuser with an empty hand** to cycle through Spark → Down → Up → North → South → West → East. **Shift-right-click** to go backwards. The action bar shows the new output, stored mana and FE. Right-click the Converter to check its reserves.

Server owners can adjust conversion ratios, per-tick limits and buffers under `[conversion]` in `botany_oritech-server.toml`. Both machines stop converting if a round trip would break even or generate mana, or if the limits or buffers cannot accommodate one operation.

## 日本語

[リリース一覧](https://github.com/code-onigiri/botany_oritech/releases)から、上の対応表に合う **jarを1つ**選び、前提Modと一緒にクライアントとサーバーの両方に導入してください。1.20.1ではOritech側、1.21.1ではBotania側が非公式移植版です。

- **ボタニーアドオン**：未注入品をマナプールに投げ込むと、5,000マナでIになります。II・IIIはルーンの祭壇、IVはテラスチール生成装置で強化します。通常のアドオンと併用でき、機械1台につき最大12個まで。IVなら1個で処理速度が20%、毎tickの消費電力が4%上がります。
- **マナ変換器**：プールと変換器の上に同色の通常スパークを12ブロック以内で設置し、側面に電力ケーブルを接続します。初期設定では1,000マナを20,000 FEに変換します。
- **マナ注入器**：20,000 FEを800マナに変換します。空手で右クリックすると「スパーク → 下 → 上 → 北 → 南 → 西 → 東」の順に出力先が切り替わります。Shift＋右クリックで逆順です。方角を指定した場合は、その面にプールを隣接させてください。出力先と残量はアクションバーに表示されます。

## Build from source

Check out the branch and use the Java version listed above. Run `./gradlew build` to create the mod jar in `build/libs/`, `./gradlew runGameTestServer` for integration tests, or `./gradlew runClient` to play locally. On Nix, run `nix develop` first.

Botany Oritech is an independent addon, not an official release by the Botania or Oritech teams.
