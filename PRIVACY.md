# NeroTrees privacy notice

NeroTrees follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroTrees stores

Nothing about any player. This version adds no saved data, sends nothing between server and client, and writes no
UUID, player name, position or free text to the log.

## Crash reports (telemetry)

This version sends no crash reports, because no reporting address is built in. When a later version has one, it
follows these rules: anonymous reports about NeroTrees's own errors go to Sentry (EU servers).

- Reporting is on by default and you can turn it off: set `telemetryEnabled=false` in `config/nerotrees.properties`
  (takes effect on restart). This setting is yours; a server cannot change it.
- A report holds the stack trace, the NeroTrees, Minecraft, loader, operating system and Java versions, and
  the ids and versions of your other installed mods.
- It never holds your IP address, username, UUID, position, world data or chat. File paths are scrubbed of your
  account name. Only errors from NeroTrees code are sent, at most ten per session.
- NeroTrees reports through its own Sentry client, separate from every other mod's, so no other mod can
  silence it or receive its reports.

## Contact

Questions or requests: <info@neroland.co.za>, or open an issue at <https://github.com/Neroland/nerotrees/issues>.
