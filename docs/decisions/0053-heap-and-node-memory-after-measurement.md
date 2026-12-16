# ADR-0053: The task heap is set after measuring heap and RSS on the node

## Status

Accepted

The owner accepted this record on 2026-12-16. Level C.

## Date

2026-12-16

## Decision makers

- TheMeinerLP (project owner). On 2026-12-16 the owner decided this and took the recommendation of the first daily report.

## Context and problem statement

The live CloudNet task `ElytraRace` sets a maximum heap of 512 MB. The file [`docs/deployment/cloudnet-task.json`](../deployment/cloudnet-task.json)
sets `maxHeapMemorySize` to 512 and the JVM options `-Xms256M` and `-Xmx512M`. ADR-0034 measured a peak live heap of 549 to 552 MB at boot on a development machine, which is
above 512 MB. The owner reports that the node has no spare memory headroom. The 512 MB value has not been measured on the node.

[ADR-0034](0034-world-lighting.md) records a peak live heap after GC of 549 MB without the change and 552 MB with it. Those
numbers come from a configuration check on a lobby copy. The check stops at the lobby, so they do not describe a boot that serves
players. The smoke boot in the same record reports 585 MB used and 800 MB committed, at the ready point.

## Decision drivers

- The task must boot with a heap that the server really needs, without exceeding the memory the node has.
- A heap value must come from a measurement on the node, not from an estimate.
- The change to the task file is a configuration change, and it needs the measurement first.

## Considered options

- **(a) Keep 512 MB.** Rejected for now: ADR-0034 measured a boot heap above it, and the value is not measured on the node.
- **(b) Raise the heap now, from the reported 549 to 552 MB.** Rejected: the reported figure is not measured on the node, and the
  node has no headroom to spare.
- **(c) Measure heap and RSS on the node first, then set the heap (chosen).** The measurement is a level A task. The 512 MB value
  stays until the measurement is in.

## Decision outcome

Chosen option: **(c)**, because the heap is set from a measurement on the node.

1. Measure heap and RSS on the node. This is a level A task.
2. Set the value in `docs/deployment/cloudnet-task.json` after the measurement, not before.
3. Until then the task keeps 512 MB.

The peak live heap of 549 to 552 MB comes from [ADR-0034](0034-world-lighting.md), measured on a development machine at boot,
not on the node. That is why the node needs its own measurement.

### Consequences

- Good, because the heap value follows a measurement on the node.
- Good, because the node's memory is not raised on a guess.
- Bad, because the live task may run with a heap below its boot figure until the measurement is in.
- Bad, because the measurement needs access to the node.

### Confirmation

- The measurement records heap and RSS on the node, with the date and the boot configuration, and it is linked from the
  change that sets the new value.
- A change to `maxHeapMemorySize` or to `-Xmx` in the task file names the measurement it is based on.

## Pros and cons of the options

### (a) Keep 512 MB

- Good, because nothing changes.
- Bad, because the value is not measured.

### (b) Raise now

- Good, because the boot figure fits.
- Bad, because it is a guess, and the node has no headroom.

### (c) Measure, then set (chosen)

- Good, because the value follows evidence.
- Bad, because it waits for the measurement.

## More information

- [ADR-0034](0034-world-lighting.md): the configuration check figures, with their caveat.
- [How to deploy on CloudNet](../guides/how-to-deploy-on-cloudnet.md).
