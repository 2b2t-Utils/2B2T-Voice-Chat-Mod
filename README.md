# 2B2T-Voice-Chat-Mod
A standalone open-source voice chat mod default pointed at existing hosted API for 2b2t

API for self hosting:
https://github.com/2b2t-Utils/2B2T-Voice-Chat-API

Brought to you by dynamica!

![HUD states](docs/hud-preview.png)

*The mod's own HUD at GUI scale 3.*

A Fabric mod with **proximity voice chat on 2b2t**. It connects to the community relay `wss://2b2tvc.fun` by itself,
so you need neither Simple Voice Chat nor anything else, and you hear the players near you on the same server.

## Download

Get the jar for your Minecraft version from
[Releases](https://github.com/2b2t-Utils/2B2T-Voice-Chat-Mod/releases/latest).

| Jar | Minecraft | Java | Fabric API |
|---|---|---|---|
| `vcmod-0.2.1-mc1.21.1.jar` | 1.21.1 | 21 | 0.116.19 or newer |
| `vcmod-0.2.1-mc1.21.4.jar` | 1.21.4 | 21 | 0.119.4 or newer |
| `vcmod-0.2.1-mc1.21.11.jar` | 1.21.11 | 21 | 0.141.7 or newer |
| `vcmod-0.2.1-mc26.2-26.4.jar` | 26.2, 26.3 and 26.4 | 25 | 0.161.2 / 0.169.4 / 0.169.4 or newer |

Plus Fabric Loader and a microphone. Don't install Simple Voice Chat, the Voice Chat Bridge or another 2b2tVC client
next to it: Fabric refuses to load them together, since two clients logged into the relay as you kick each other.

## Setup

1. Install [Fabric Loader](https://fabricmc.net/use/) for your Minecraft version, and
   [Fabric API](https://modrinth.com/mod/fabric-api).
2. Put the VC Mod jar for your version in `.minecraft/mods/`.
3. Join 2b2t. Once you're on the main server (not the queue), chat shows `connected to voice relay 2b2tvc.fun` and
   you hear the players near you.

Voice is end-to-end encrypted: the relay forwards audio it can't decode. This uses your account's Minecraft chat key, so
if chat is turned off for your account (Microsoft account settings), nobody can hear you. The chat key only signs your
voice identity, inside your game: all that's sent is its public half, the same one Minecraft already gives every server
you join. If No Chat Reports is installed, the mod says so in chat: remove it, or allow chat signing for 2b2t in its
settings. `/vc debug` shows why voice works or doesn't, for you and for each player near you. Everyone needs a 2b2tVC
client from after end-to-end voice (VC Mod 0.2.0, the Voice Chat Bridge 0.2.0, the Meteor addon 0.2.0 or the Rusher
plugin 1.1.0); older ones can't connect to the relay any more.

## Using it

| Key | Default | |
|---|---|---|
| Push to talk | `V` | |
| Whisper | `B` | hold to talk at whisper range (24 blocks) |
| Mute microphone | `M` | releases the microphone device completely |
| Disable voice chat | `N` | you hear nobody and nobody hears you |

`/vc` shows the status. Settings: `/vc mode ptt|voice`, `/vc threshold <dB>`, `/vc micgain <%>`, `/vc volume <%>`,
`/vc mics`, `/vc mic <n>|default`, `/vc speakers`, `/vc speaker <n>|default`, `/vc directional on|off`,
`/vc hud on|off|top_left|top_right|bottom_left|bottom_right`, `/vc font arial|vanilla`, `/vc reconnect`, `/vc debug`.
Per player: `/vc mute <player>`, `/vc unmute <player>`, `/vc playervolume <player> <0-200>`.

Anything that makes your mic pick up more (open mic, a lower threshold, more mic gain, another microphone) first
shows a 6-digit code in your own chat and only takes effect after `/vc confirm <code>`. A server can make you run a
command by clicking a chat line, but it can't know the code.

Audio is mono by default: voices get quieter with distance but aren't panned. `/vc directional on` turns panning on.
Everything is saved in `config/vcmod.properties`.

## Self-hosting

The mod uses the hosted relay out of the box. To run your own, see the
[2B2T-Voice-Chat-API](https://github.com/2b2t-Utils/2B2T-Voice-Chat-API), then point the mod at it: set `relay_url`
in `config/vcmod.properties`, or change `core/src/main/resources/vcrelay-default-relay.txt` and rebuild.

## Build guide

You need a JDK 25 (it also compiles the Java 21 jars). The first build downloads Gradle, six Minecraft versions and
their mappings, so give it a few minutes.

```bash
./gradlew build        # -> build/libs/vcmod-0.2.1-mc<minecraft>.jar, four jars
```

On Windows: `.\gradlew.bat build`.

## How it's put together

```
core/                   everything that doesn't touch Minecraft: relay session, UDP voice, mic, Opus, mixer,
                        config, HUD layout, Arial/icon atlases, /vc commands
versions/<mc>/          per-version glue (a few small classes): events, keys, HUD canvas, textures, chat
versions/26.2-26.4/     ships the 26.2, 26.3 and 26.4 glue in one jar and starts the one matching the game
protocol/               the relay protocol (codec + client core), copied from the API repo
gradle/version.gradle   shared build logic
```

`protocol/` is a copy of the API's `codec/` and its Minecraft-free client core (`RelayLink`, `E2e`,
`ProfileKeys`, `ShimConfig`, `ServerMatcher`, `SafeText`). When the API's protocol changes, copy those files over again.

Opus is [Concentus](https://github.com/jaredmdobson/concentus) (pure Java), bundled in the jar. Audio goes through
`javax.sound`, independent of the game's sound engine.

## The look

The HUD matches Dynamica: dark translucent panels, white hairline borders, rounded corners, pastel accents. Text is
Arial from your system's font folder (nothing is bundled), with the vanilla font as the fallback.

## Security

Everything the API's client core does against a hostile relay applies: validated, rate-limited relay messages; voice
secrets only when asked for and only pointing at the relay; rationed Mojang logins bound to the relay's name (your
access token never leaves your PC); proximity sent as bands, never coordinates; cleaned chat text; and end-to-end
encrypted voice, so the relay only forwards audio it can't decode, your key goes only to the players your client sees
in range, and every key is tied to a Mojang-signed account. On top of that:

- voice lives and dies with the logged-in relay link: if the link drops, the UDP session and the microphone close on
  the next tick;
- a fatal relay error keeps voice off until you rejoin the server;
- the voice address must be the relay's own host and may not be a private or loopback address;
- a microphone that disconnects is reopened, and push-to-talk counts as released if the game freezes;
- output goes through a soft limiter that never exceeds -6 dBFS, and any player can be muted or turned down;
- at most 64 voices, capped inbound UDP, and only proximity audio from players your client has loaded;
- the mod registers no voice channels on the game connection, so the Minecraft server can't inject voice.

## Credits

- **dynamica**: VC Mod.
- **[2B2T-Voice-Chat-API](https://github.com/2b2t-Utils/2B2T-Voice-Chat-API)**: the relay and protocol this mod
  talks to.
- **[Concentus](https://github.com/jaredmdobson/concentus)**: the pure-Java Opus codec.
- **[Fabric](https://fabricmc.net/)**: the mod loader and API.

## License

MIT, see [LICENSE](LICENSE).
