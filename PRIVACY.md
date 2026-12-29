# NeroTrees privacy notice

NeroTrees follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroTrees stores

One thing about players: **who owns a Grovekeeper's Stone**. It is what lets a stone keep strangers from cutting your
trees. Nothing is stored about a player who places no stone.

| What | Why | How long |
|------|-----|----------|
| Your player UUID, for each Grovekeeper's Stone you placed or claimed | So that the stone knows its owner | Until the stone is broken, you ask for it to be erased, or you were not online for `groveRetentionDays` days (365 unless the server changes it) |
| The day you were last online (a date, no time) | To know when that period is over | The same |

- The list is in the world's save as `nerotrees:grovekeepers`. It holds a number for each stone, and neither your name nor
  where the stone stands.
- **Export:** Neroland Core's player-data export has your own entries in it, and nobody else's.
- **Erasure:** Neroland Core's player-data erasure removes your entries, also from the safety copy of the list. Your stones
  stay in the world and belong to nobody; the next player who uses one can claim it.
- A player who is refused is only told that the grove belongs to somebody else, never to whom.

A living tree keeps a diary of what happened to it, never of who did it. A Grove Tender remembers on which protected ground
it may work, not whose permission that was. NeroTrees writes no UUID, player name, position or free text to the log.

### Kept in memory only

- **Rooms of an Ancestor Tree you walked into**, so that your map can draw them. At most 128, never saved, shown only to you.
- **How many trees of a grove were hurt** at the last look, so that its owner can be told.
- **That you asked an elder something**: your first "yes" to its last bloom for ten seconds, and a question about the nearest
  wild Ancestor until it is answered.

All of it is gone when the server stops, and your own part when your data is erased.

### Milestones, map and companion app

- Milestones, such as your first elder, are kept by Neroland Core with your progress. Core's export and erasure cover them.
- The companion app shows you only the groves whose Grovekeeper's Stone is yours: how the trees feel and what is ripe. It
  gets no place, no world and nothing about another player. A server turns it off with `linkModuleEnabled=false`.
- On a map, only you see your groves.

## Crash reports (telemetry)

Anonymous reports about NeroTrees's own errors go to Sentry (EU servers), under these rules:

- Reporting is on by default and you can turn it off: set `telemetryEnabled=false` in `config/nerotrees.properties`
  (takes effect on restart). This setting is yours; a server cannot change it.
- A report holds the stack trace, the NeroTrees, Minecraft, loader, operating system and Java versions, and
  the ids and versions of your other installed mods.
- It never holds your IP address, username, UUID, position, world data or chat. File paths are scrubbed of your
  account name. Only errors from NeroTrees code are sent, at most ten per session,
  and none from a test run or a development environment.
- NeroTrees reports through its own Sentry client, separate from every other mod's, so no other mod can
  silence it or receive its reports.

## Contact

Questions or requests: <info@neroland.co.za>, or open an issue at <https://github.com/Neroland/nerotrees/issues>.
