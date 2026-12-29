# Commands and Settings

## For operators

| Command | What it does |
|---------|--------------|
| `/nerotrees plant <species> <stage>` | Puts a tree of that age where you look |
| `/nerotrees grow <stage>` | Brings the tree you look at to that age |
| `/nerotrees info` | Tells about the tree you look at |

## On your own computer

| Command | What it does |
|---------|--------------|
| `/nerotrees-client reduced-motion on` or `off` | Leaves hang still |
| `/nerotrees-client faces on` or `off` | Whether the faces of elders are drawn |
| `/nerotrees-client distance <percent>` | How far away leaves still move: 0, 50, 75, 100, 150 or 200 |
| `/nerotrees-client timing` | What the moving leaves cost |

They are kept in `config/nerotrees-client.properties` and never sent to a server.

## Settings of a server

`config/nerotrees.properties`:

| Setting | Default | What it does |
|---------|---------|--------------|
| `telemetryEnabled` | `true` | Allows anonymous crash reports about NeroTrees's own errors. They go to Sentry's servers in the EU and hold no name, id or place. Set it to `false` to send none |
| `growthSpeedPercent` | `100` | How fast living trees grow |
| `growthBlocksPerTick` | `40` | The most blocks all living trees together change in one tick; lower it on a slow server |
| `catchUpDays` | `7` | How many days a tree makes up for when its part of the world was not loaded |
| `linkModuleEnabled` | `true` | Whether the companion app may show players their own groves |
| `elderCropBoostPercent` | `50` | How much faster crops near an elder grow, 0 to 300. 0 turns it off |
| `emberpalmEnergyPerTick` | `8` | Energy an Emberpalm by a fire gives a tick; an elder gives twice as much. 0 turns it off |
| `airbloomScrubs` | `3` | With NeroTech: how much pollution an Airbloom takes away each time. 0 turns it off |
| `airbloomTerraforms` | `true` | With Nerospace: whether an Airbloom changes the ground of an airless world |
