# How to run a playtest with several racers

This guide shows how to start a local Voyager server for a playtest with N racers, what each racer sees while the cup
waits, starts, is cancelled and finishes, and what to do when a countdown does not start. It assumes the world data is
already in place and passes `validateCatalog`. See [configuration check](../reference/config-check.md) for the checks
the server runs before it starts.

## Choose the minimum number of racers

A cup starts only when enough racers are online. The minimum comes from `VOYAGER_MIN_PLAYERS`:

| Run | Minimum when not set | How to set it |
|---|---|---|
| Production-like (`runServer`) | 2 | `./gradlew :voyager:server:runServer -PminPlayers=<N>` |
| Dev (`runServerDev`, `voyager.dev` set) | 1 | `./gradlew :voyager:server:runServerDev -PminPlayers=<N>` |

An explicit value wins in both modes. A value that is not a whole number, or is below 1, refuses the start and names
`VOYAGER_MIN_PLAYERS` in the log.

## Set the lobby and the maximum

Waiting racers stand in a lobby world, which the server loads at boot. Two settings name it, and both are needed
together:

| Setting | What it sets |
|---|---|
| `VOYAGER_LOBBY_WORLD` | The lobby's world directory name, under the worlds directory. |
| `VOYAGER_LOBBY_SPAWN` | The spot a waiting racer stands on, as `x,y,z` in block coordinates. |
| `VOYAGER_MAX_PLAYERS` | The maximum racer count, 16 when not set. It sets the join line and the full-lobby countdown, and it refuses no one. |

Without a lobby world the server warns once at boot and waiting racers stand at the first map's spawn. The boss bar is
then shown there too, until the start is committed. A lobby world must not be a map's world. The lobby is checked at
boot like a map's world, so a missing folder stops the start before anyone can join. The lobby world is never written.

The lobby world is operator data. It is not in the repository, so a playtest on a machine without it runs with the
fallback.

## Start the server

For a playtest with two racers on a development machine:

```bash
./gradlew :voyager:server:runServerDev -PminPlayers=2
```

The shipped data holds two cups, `alpha_cup` and `legacy_cup`, so name the one to play. Without a name the server
refuses to boot as ambiguous:

```bash
./gradlew :voyager:server:runServerDev -PminPlayers=2 -Pcup=legacy_cup
```

Dev mode also shortens the lobby to 10 seconds and the results screen to 5 seconds, and it registers `/race start` and
`/race skip`. For a run that behaves like production, use the packaged server instead:

```bash
./gradlew :voyager:server:runServer -PminPlayers=2
```

Wait for the line `Listening on <host>:<port>` in the log before connecting. Connect each racer with a 26.2 client to
the same address.

## What each racer sees

| Moment | What the racer sees |
|---|---|
| Anyone joins | Every racer online is told in chat: `<name> joined the game (<online>/<maximum>)`. |
| Joined, fewer racers online than the minimum | A boss bar that names the cup: `Cup <name> · waiting for racers: <online> of <needed> online`. The racer stands at the lobby spawn with no elytra and no rockets. |
| Waiting in the lobby | A sidebar titled with the cup's name, listing its maps in play order. Twelve maps at most; a longer cup ends the list with `+<n> more`. The sidebar is gone once the racer enters a map. |
| The lobby hologram is set (`VOYAGER_LOBBY_HOLOGRAM`) | A text display in the lobby world at that position shows the same cup name and maps as the sidebar. |
| The minimum is met | The lobby starts. The boss bar counts it down in whole seconds: `Cup <name> · starts in <n> s`, and its fill is the part of the lobby left. |
| The server reaches its maximum during the countdown | The countdown is shortened to 10 seconds from that moment. It is never lengthened, and a committed start is not shortened. |
| The last three seconds of the lobby | The digits 3, 2, 1 and `GO` are shown, and the racer is placed on the spawn facing the first ring with the elytra and the rockets in hand. |
| GO | The racer is released, not launched, still facing the first ring. The subtitle `Jump, then deploy your elytra.` appears with the title. The racer jumps and deploys the elytra; a rocket is refused until the racer is gliding, so the rocket comes after the deployment. |
| Racing | The racing line runs along the course, and each ring ahead with an effect has an outline within 120 blocks: flames for `BOOST`, snowflakes for `SLOW`, green glints for `CHECKPOINT`. Passed rings have none. |
| A racer leaves before the last three seconds | The lobby is cancelled and the room returns to waiting. The remaining racers are told `Start cancelled: <online> of <needed> racers online. Waiting for more.` A new countdown starts from its full length once the minimum is met again. |
| A racer leaves in the last three seconds | The start is committed. The first map starts for the racers still online, and they are released at GO. |
| A racer joins while a map is racing | The racer is told `A cup is running. You join at the next map.` and enters the next map when it starts. |
| The last racer leaves a running cup | The cup stops without a result, and the room waits for the minimum again. |
| A racer is still flying when a map's race time ends | That map is scored as DNF: ring points only. |
| The cup finishes | The results stay up for 10 seconds. Then every racer online is sent to the network hub through CloudNet's fallback. No racer is kicked on that path, and no countdown starts for the racers who were sent away. |
| A racer joins during those 10 seconds | The racer is sent to the hub with the others when the results end. |
| A racer joins after the hand-off | The room starts as it does for any join: a countdown begins once the minimum is met. |
| The cup finishes on a server without the CloudNet bridge (a local run) | Each racer is disconnected with `The cup is over, and this server cannot hand you on to the network hub. Reconnect to keep playing.` Nothing is retried. |

## Check the state from the console

`/race` with no argument prints the cup's state and one room line, for example:

```text
room: 1 of 2 racer(s) online, waiting
```

The room line says how many racers are online against the minimum, and whether the room is waiting, counting down,
committed to the start, or racing.

## Operator commands in dev mode

| Command | Effect |
|---|---|
| `/race start` | Starts the cup from its first map at once, with the lobby skipped, whatever the number of racers online. It bypasses the minimum. |
| `/race skip` | Ends the map being raced now, as if every racer had finished. A skip asked for between maps is refused. |

These commands are not registered on a production run.

## When a countdown does not start

1. Run `/race` and read the room line. If it shows fewer racers online than the minimum, the minimum has not been met.
   Check that every racer is connected to this server and not to another instance.
2. Check the minimum: `-PminPlayers` sets it for the Gradle run tasks. Without it, production needs 2 and dev needs 1.
3. Read the start-up log. A refused `VOYAGER_MIN_PLAYERS` stops the server before it listens, with the key named.
4. If the cup is not waiting but racing, a map is in progress. A countdown starts only after the cup has finished or
   was aborted. Use `/race start` in dev mode to start a cup at once, or `/race skip` to end the map being raced.
5. If the server reports a problem with a world, run `./gradlew :voyager:server:validateCatalog` and fix what it lists.

## Check the course resets

These steps check the checkpoint resets of the `alpha_cup` map `elytraraceblueandred`. Its rings 8, 16, 24 and 32 (indices 7,
15, 23 and 31) are `CHECKPOINT` rings. The reset rules are in [course reset](../reference/course-reset.md). Run the steps
with one racer on a development server:

```bash
./gradlew :voyager:server:runServerDev -PminPlayers=1 -Pcup=alpha_cup
```

Fly the course in order. A reset is a landing (you glide, then touch the ground, with at least one second in the air) or
a fall out of the world.

### Reset to a checkpoint

1. Fly through ring 8 and keep gliding for at least one second.
2. Land on the ground. Expected: the title `Landed` and the subtitle `back to checkpoint 8`, with one low sound.
3. Check that you are placed just behind ring 8, facing along the ring, and that you are still gliding without jumping.
   Glide through ring 8 again and check that it scores its points again.
4. Record whether the glide held after the reset. If you fell instead of gliding, record it, and stop. The owner chooses
   the fallback.

### Reset to the spawn

1. Start the course, and land before you pass ring 8. Land after at least one second in the air.
2. Expected: the title `Landed` and the subtitle `back to the start`. You stand on the spawn, facing the first ring, with
   no glide, as at the start.
3. Check that you take off by jumping and deploying the elytra, as at GO, and that a rocket is refused until you glide.
4. Record whether the take-off worked as at GO.

### Count the resets of one run

1. Fly one full run on `elytraraceblueandred` without skipping any ring. Note each reset: its title and its subtitle.
2. Note each touch of the ground that did not reset you. A touch within the first second after a takeoff, or within two
   seconds after a reset, is one of these.
3. Record the number of resets, the number of touches that did not reset you, and whether two resets came one after the
   other within two seconds. That chain is the one the rules are meant to prevent.

## Playtest with computer racers

Computer racers ("COM n") fill the grid with bodies the server moves, so one human can race a full field. They are
off by default. Turn them on with the environment, because the Gradle run tasks have no flag for them:

```bash
VOYAGER_COM_COUNT=5 VOYAGER_COM_DIFFICULTY=MEDIUM \
  ./gradlew :voyager:server:runServerDev -PminPlayers=1 -Pcup=alpha_cup
```

| Setting | What to set |
|---|---|
| `VOYAGER_COM_COUNT` | The grid size, humans included, from `0` to `15`. `0`, the default, switches them off. |
| `VOYAGER_COM_DIFFICULTY` | `EASY`, `MEDIUM` (the default) or `HARD`. |

When the count is above zero, the log holds the line `computer racers: 5 at MEDIUM`. A value outside the range, or an
unknown difficulty, stops the server before it listens, with the key named. See
[computer racers](../reference/com-racers.md) for the full rules.

Check these on a client:

| Moment | What to look for |
|---|---|
| Cup start | The grid is full: the computer racers stand on the grid with the humans, not in the lobby world. The join line still counts humans only. |
| Each racer | A name `COM n` above its head, from `COM 1` in seat order. |
| Tab list | One entry per computer racer. The entries are gone after the cup ends. |
| Racing line | The racers follow the line the humans see. Check the tight turns: they should not look like rails. |
| Finish | One chat line per computer racer finish, in your language, with its time. No line per ring. |
| Results | The table lists `COM n` by time, with no points, no placement bonus and no medal. |
| Cup end | The computer racers are removed, and the tab list is clean. |

The owner playtest items that the server cannot check by itself:

1. **Body visibility (S2).** Does your client show a player-type body with no connection? If the body is hidden, tell
   the owner: the body switches to an armour stand before the change ships.
2. **Difficulty feel.** Does `EASY` feel slow and wandering, `MEDIUM` a fair race, and `HARD` a reference racer? Tell
   the owner which level feels wrong, and how.

## Related

- [Configuration check](../reference/config-check.md) for the settings the server validates.
- [Computer racers](../reference/com-racers.md) for the settings, the difficulty table and the known limits.
- [ADR-0029](../decisions/0029-dedicated-lobby-world-for-waiting-racers.md) for why waiting racers stand in a lobby world.
- [ADR-0022](../decisions/0022-waiting-lobby-in-first-map.md), superseded by ADR-0029, for the earlier placement.
