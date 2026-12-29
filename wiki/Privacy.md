# Privacy

The full text is the [privacy notice](https://github.com/Neroland/nerotrees/blob/main/PRIVACY.md). In short:

## What is stored

**Who owns a Grovekeeper's Stone**, and the day that player was last online. That is all, and nothing is stored about a player
who places no stone.

- It is your player id, not your name, and the list does not say where a stone stands.
- It goes when the stone is broken, when you ask for it, or after a year without you (`groveRetentionDays`).
- A player who is refused only learns that the grove belongs to somebody else, never to whom.

Neroland Core's player data export and erasure cover it. After an erasure your stones stay and belong to nobody.

A tree remembers what happened to it, never who did it.

## Crash reports

When NeroTrees itself fails, it sends an anonymous report to Sentry, on servers in the EU. It has the error, the versions of
Minecraft, Java and the loader, and the list of your mods. It has no name, no player id, no address, no place and no chat.

Turn it off with `telemetryEnabled=false` in `config/nerotrees.properties` and restart.
