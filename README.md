# Modular Chest

Put normal Minecraft chests next to each other and they become one big chest. Any shape works: long lines, walls, stairs, L shapes, whatever you want.

There is no new block. It uses the normal chest, so the chests you already have will work too.

Available for **Fabric** and **NeoForge**.

## How it works

- **Connect chests:** place a chest next to another chest. Up, down and all sides work.
- **Open it:** right-click any chest in the group. Everything is in one screen, and you can scroll with the mouse wheel or drag the scrollbar.
- **Keep chests separate:** hold Shift and place the chest against the ground or a wall. It won't connect to the chests beside it.
- **Join only one group:** hold Shift and click on a chest to place the new one. It only connects to the chest you clicked.
- **Shift-click items:** if the page you see is full, items go to free space on the other pages.

Trapped chests, copper chests and ender chests are not changed.

A single chest on top of a jukebox still opens the normal jukebox screen. If that chest is joined with other chests, you get the big chest screen, but the jukebox keeps playing discs from the chest above it.

If you keep two chests separate but later connect them another way around, they will still become one group.

## Sophisticated Storage

On NeoForge, chests from [Sophisticated Storage](https://www.curseforge.com/minecraft/mc-mods/sophisticated-storage) can join in any shape too. You don't have to install it, it's only an extra.

- **One big chest:** joined chests share one inventory. You get the normal Sophisticated Storage screen, and upgrades, sorting and settings work on the whole group. The number of upgrade slots stays the same as for one chest.
- **What joins:** chests of the same tier, wood and colors. Place a new chest next to the others, Shift works the same as above.
- **Old chests are safe:** chests that are already in your world stay as they are, until you place a new one next to them.
- **Both have upgrades:** two chests that both have upgrades don't join. Take the upgrades out of one of them first.
- **Tier upgrades:** they change the whole group at once, and use one item for each chest.
- **Breaking a chest:** its items move to free space in the group. If a lot of items would drop, you get a warning first. Hold Shift to break it anyway.
- **Not for groups:** you can't use packing tape on joined chests, or link them to another storage.

If you remove Modular Chest later, items that don't fit in a single chest drop on the ground where the chest is. Split big groups before you remove it.

## What happens when I break a chest?

Your items are safe. Items from the broken chest move into the other chests in the group. If there is no space left, the rest drops on the ground.

If you break a chest in the middle, the group splits into smaller groups. If someone has the chest open when the shape changes, the screen closes.

Locked chests, and loot chests nobody has opened yet, don't take part in this. They never receive items from a broken chest, and when you break one it works like vanilla.

## Config

The config file is `config/modularchest-common.json5`. It has one setting:

| Setting | Default | Range | What it does |
|---|---|---|---|
| `maxGroupSize` | 64 | 2 to 4096 | The most chests one group can have |

If a group gets bigger than this, all of its chests go back to being normal chests, and you see a message when you open one. No items are lost. Break some chests to get back under the limit and they join again.

Very big groups can make the server slower, mostly if you use hoppers and comparators.

Use the same value on the server and the client. If they are different, the chests may look wrong for that player.

## Install

You need Minecraft 26.4.1 and Java 25. Put the mod on both the client and the server.

- **Fabric:** Fabric Loader 0.20.1 or newer, and Fabric API
- **NeoForge:** 26.4.1.5-beta or newer

CoolerConfig is already inside the jar, so you don't need to download it.

## Before you update

Back up your world first.

Very old versions (before 26.1.2.1) had their own `modularchest:modular_chest` block, and it is gone now. If you still have some in your world, take your items out and break those chests **before** you update.

If your world already has normal chests next to each other, they may join together after you add this mod.

## Build it yourself

```sh
./gradlew build
```

The jars are in `fabric/build/libs` and `neoforge/build/libs`.

## License

[MIT](LICENSE). You can use this mod in any modpack.
