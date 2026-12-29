<img src="images/banner.png" alt="Player Waypoints: mark places and find them again">

# Player Waypoints

Waypoints for Minecraft Java 26.3. Mark a place, then follow its beam and label back to it.

There are two parts, and each works without the other:

| | Who it's for | What it does |
|---|---|---|
| **Mod** | Players using Fabric | Makes waypoints and shows them |
| **Plugin** | Servers running Paper | Adds server waypoints, team waypoints and graves, and lets players send each other waypoints |

Players need the mod to see beams and labels. Without it, `/waypoint` still lists the server's and your team's waypoints with their coordinates.

<img src="images/world.png" alt="Three waypoints in the world, each with a beam, a letter and its distance">

This is a drawn preview, so it may look slightly different in the game.

## What it does

- Press a key to mark where you're standing, with a name and colour
- A beam and a label with the distance, which you can see from anywhere
- The beam fades as you get close, so it isn't in your way
- Look towards a waypoint to see its name
- Marks where you last died, and takes it away once you've got back there
- Works out the matching spot in the Nether or the Overworld
- Each server and world has its own waypoints
- Turn any of them on or off without deleting them

## With Player Map

With the [Player Map](https://github.com/xCh4rL0ttEx/Player-Map) mod 0.9.0 or newer, waypoints show on your minimap too, as a coloured square with a letter. Ones too far away sit on the edge of the map, pointing the right way.

Player Map shows your homes from [Player Homes](https://github.com/xCh4rL0ttEx/Player-Homes) as well. Turn on Homes in the waypoints list to see those in the world too.

## Installing the mod

You need Minecraft Java 26.3 and Java 25.

1. Install [Fabric](https://fabricmc.net/use/installer/) and put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder
2. Download `Player-Waypoints-Mod` from [Releases](https://github.com/xCh4rL0ttEx/Player-Waypoints/releases)
3. Put it in your `mods` folder and start the game

## Keys

You can change these in Options, Controls, Key Binds, under Player Waypoints.

| Key | What it does |
|---|---|
| `Y` | New waypoint where you're standing |
| `Z` | Your waypoints |

In the list, click a name to change it, or use the buttons beside it to turn it off, share it or delete it. The buttons at the bottom turn markers, beams and homes on or off.

Everything is saved in `config/player-waypoints.json`. A waypoint's `colour` in there takes any hex colour, like `"#8a5bc0"`. Set `deaths` to `false` if you don't want your last death marked. Restart the game after editing it.

## The server plugin

For servers running Paper 26.3 and Java 25. Download `Player-Waypoints-Plugin` from [Releases](https://github.com/xCh4rL0ttEx/Player-Waypoints/releases), put it in your `plugins` folder and restart.

| Command | What it does | Who can use it |
|---|---|---|
| `/waypoint` | Lists the ones you can see | Everyone |
| `/waypoint team <name> [colour]` | Shares where you are with your team | Everyone |
| `/waypoint unteam <name>` | Stops sharing it | Everyone |
| `/waypoint give <player> <name> [colour]` | Sends someone where you are | Everyone |
| `/waypoint set <name> [colour]` | Sets one everyone can see | Operators |
| `/waypoint delete <name>` | Deletes one of those | Operators |
| `/waypoint reload` | Reloads the config | Operators |

`/wp` works too. The Share button in the mod uses these commands for you.

- **Teams** need [Player Teams](https://github.com/xCh4rL0ttEx/Player-Teams). If you leave the team, it stops seeing yours and you stop seeing theirs.
- **Graves** need [Player Graves](https://github.com/xCh4rL0ttEx/Player-Graves) 0.2.0 or newer. Only you see your own, and they take the place of the last death marker.
- **Sent waypoints** are only added if the other player clicks Add.

| Permission | What it's for | Who has it |
|---|---|---|
| `waypoints.use` | `/waypoint` | Everyone |
| `waypoints.share` | Sharing with your team or a player | Everyone |
| `waypoints.admin` | Server waypoints and reloading | Operators |

In `config.yml` you can turn off markers in the world or death markers, for the whole server or just some worlds. Someone could change the mod to ignore that, so don't rely on it to stop cheaters.

## Building it

Both parts are written in Kotlin and Java. Kotlin is packed inside the mod, and the server downloads it for the plugin.

You need Java 25.

```
./gradlew build
```

The `.jar` files will be in `plugin/build/libs` and `mod/build/libs`.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
