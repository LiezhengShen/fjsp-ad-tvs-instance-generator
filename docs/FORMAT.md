# Instance format

Each UTF-8 JSON file contains the input for one scheduling instance. Array order
and identifiers are part of the format.

## Top-level fields

| Field | Meaning |
|---|---|
| `instance` | Path relative to the input directory |
| `jobCount` | Number of input jobs |
| `operationCount` | Total number of operations |
| `machineCount` | Machine count declared in the `.fjs` header |
| `agvCount` | `ceil(machineCount / 3)` |
| `operations` | Operations in ascending global ID order |
| `transportationTasks` | Candidate material-transfer requirements |
| `transportMatrix` | Full 19 × 19 directed base transportation-time matrix |
| `magnifyRatio` | Multiplier of the base transportation-time matrix |
| `machineSpeeds`, `agvSpeeds` | Processing and transportation speed ratios, both `[1,2,3,4,5]` |
| `machineStandbyPower` | One value per declared machine, all equal to 1 |
| `machineGamma`, `agvGamma` | Speed–power exponents, both equal to 2 |
| `fixedEmptyPower` | Fixed empty-travel power, equal to 1 |
| `rounding`, `alpha` | Descriptions of duration rounding and the transportation factor |

Machine, AGV, job, product, operation, and task IDs start at 1. Location 0 is the
loading/unloading station (L/U). The indices `jobOperationIndex` and `optionIndex`
start at 0.

`transportMatrix[a][b]` gives the base travel time from location `a` to location
`b`. An instance uses locations 0 through `machineCount`. The machine count in
the `.fjs` header includes machines absent from the eligible-machine lists.

## Operations

| Field | Meaning |
|---|---|
| `id` | Global operation ID, assigned by input job order and then operation order |
| `name` | `O<product>,<job within product>,<operation within job>`, all starting at 1 |
| `jobId` | Global input-file job ID |
| `productId` | Product ID |
| `jobOperationIndex` | Position within the job, starting at 0 |
| `transportFactor` | Transportation factor of this operation's own job |
| `predecessors` | IDs of all direct technological predecessor operations |
| `machineOptions` | Eligible machine options, in their original input order |

Each option contains `optionIndex`, `machineId`, and `standardProcessingTime`.
`optionIndex` is the position in the eligible-machine list for that operation.

## Product grouping and precedence

The generator accepts `.fjs` inputs with 10, 15, or 20 jobs and up to 18 machines.
The input root contains `Brandimarte`, `Barnes`, and `Dauzere` directories. Jobs
1–10 form product 1, jobs 11–15 form product 2, and jobs 16–20 form product 3,
where present. The edges below use global job IDs from supplier to receiver.

```text
Product 1: 2→1, 3→1, 4→2, 5→2, 5→3, 6→3, 7→4, 8→4, 9→4, 10→5
Product 2: 12→11, 13→11, 14→12, 15→12, 15→13
Product 3: 17→16, 18→16, 19→17, 20→17, 20→18
```

Each edge connects the last operation of the supplying job to the first operation
of the receiving job. Within a job, each operation precedes the next.

## Transportation tasks and factors

Each task has `id`, `receiverOperationId`, and `supplierOperationId`. The generator
creates one candidate task per direct predecessor of a receiving operation. An
operation without a predecessor receives one task from L/U with a null supplier
ID. Task IDs follow the order of receiving operations and their predecessors.
If both operations use the same machine, the material becomes available on that
machine when the supplying operation finishes.

| Global input job IDs | Transportation factor |
|---|---:|
| 1 | 6 |
| 2 | 4 |
| 4, 11, 16 | 3 |
| 3, 12, 17 | 2 |
| All other existing jobs | 1 |

`operations[].transportFactor` is the factor of the operation's job. For loaded
travel, take it from the supplying operation, or from the receiving operation
for an initial task from L/U.

## Durations and energy

`meanTime(o)` is the mean standard processing time of operation `o` across its
eligible machines.

```text
magnifyRatio = ceil(sum_o meanTime(o) / (5 * operationCount))
standardTransportTime(a,b) = transportMatrix[a][b] * magnifyRatio
```

Use `v` for the selected processing speed ratio and `s` for the selected
transportation speed ratio.

```text
processingDuration = ceil(standardProcessingTime / v)
loadedDuration = ceil(standardTransportTime(pickup,destination) * supplierFactor / s)
emptyDuration = ceil(standardTransportTime(previousVehicleLocation,pickup) / s)
processingPower = machineStandbyPower[machineId - 1] * v^machineGamma
loadedPower = fixedEmptyPower * s^agvGamma
emptyPower = fixedEmptyPower
```

Each duration is rounded up after speed conversion. Energy is the product of
power and duration. Total schedule energy also includes machine standby energy.
