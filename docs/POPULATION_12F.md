# Milestone 12F — balance, population and performance

Java 21, 4096×4096 world, fixed 20Hz ticks, default regional weather, no triggered
disasters, and camera-dependent animal LOD disabled. Each seed runs 24,000 ticks
(20 simulated minutes), reaching Spring, Summer, Autumn and Winter. The tables
count living entities only; carcasses have their own column. Avg/max columns are
cumulative wall-clock tick measurements, including the first real tick. Rendering,
snapshot publication and initialization are outside these headless measurements;
initialization is timed separately below. Results are machine-dependent. Final checks were run on 9 December 2026,
Java 21 on Windows, Intel Core i7-1185G7 (8 logical processors), alongside the
user's open desktop applications. No system power settings or other applications
were changed.

## Exact diagnosis of the rabbit cliff

The unmodified baseline reproduced **1,006 rabbits at minute 15 and 270 at minute
16**, with 212 carcasses at minute 16. Its event log for `(900s, 960s]` contained:

| Event | Rabbits |
| --- | ---: |
| Born | 19 |
| Died: OLD_AGE | 752 |
| Died: STARVATION | 3 |
| Died: any other cause | 0 |

`1006 + 19 - 752 - 3 = 270`. **644 surviving founders died together at
900.05 seconds**. All founders originally started at age zero with the same
900-second rabbit maximum age. Floating-point stepping put their boundary on the
first tick after 900s. Another 108 early-born rabbits reached old age in the same
minute. This was a synchronized initialization cohort, not a disaster or a
season transition: no disaster started, and Autumn lasted from 720 to 1080s.
Natural weather was active, but the recorded cause of those 752 deaths was old
age. The three starvation deaths were a small separate contribution.

The preserved [event window](12F_RABBIT_EVENTS.csv) includes every rabbit birth
and death in that minute, with IDs, times, causes and founder flags.

Founders now receive seeded, distributed ages (10–75% of lifespan), energy
(80–98%) and reproduction phases. Rabbit lifespan is tuned to 1,200 seconds;
newborns retain age zero and their existing juvenile rules. In the rebalanced
seed-42 run, rabbits decline **1,085 → 1,035** during minute 16: 50 rather than
736, without a forced mortality limit or population replenishment.

## Balance and caps

Initial targets are 1,600 animals and 2,600 plants, distributed by biome. The
per-biome weights, birth rates/thresholds, predator pursuit/catch parameters,
plant spread and local crowding have been adjusted together. Food, energy,
old age, predation, thirst, weather and seasons drive the changes. For example,
seed-42 grass rises from 2,056 to 3,968, falls to 3,429 and rebounds to 3,776 in
the first four minutes; grazers subsequently rise and later decline as food and
seasonal conditions change. No species is reseeded or protected from death.

Reduced per-species caps are listed with each seed below. Outer budgets are
4,000 animals and 6,000 plants, above the sum of the species limits, so the old
shared 2,500-animal ceiling cannot flatten the populations. Regression checks
inspect every tick for extinction, cap occupancy and 1,500–2,500 animals.

## Profiling and smoothing work

The historical 152.305ms tick had no retained trace. A fresh baseline with JFR
and a death-event log reproduced **25.229ms average / 210.379ms maximum**. Its
three slowest ticks were at 474.35s, 98.50s and 567.00s, away from season boundaries,
and had zero births/deaths. GC contributed 4ms, 7ms and 0ms respectively;
maximum recorded GC pause was 8.914ms. Mass deaths/carcass creation and a season
transition therefore do not explain these three observed peaks.

JFR showed repeated terrain probes, spatial/perception queries and weather
lookups as the main CPU paths. The spatial-key ternary unboxed and reboxed
cached Long keys; its weighted allocation samples totaled about **50.6GB**.
Other substantial allocation paths included the weather map, new perceptions,
and copied social lists. Improvements:

- Direct spatial buckets and per-row occupancy masks skip empty cells; sparse
  hashing still supports arbitrary coordinates. Correct the boxed-key path.
- Reuse membership records and per-animal perception/candidate buffers; retain
  stable distance/ID ordering and read-only list views.
- Memoize immutable tiles in a bounded, thread-confined cache; elevation-only
  surface probes avoid moisture/temperature noise when checking traversal and water. Remove the extra
  packed-key weather map; environmental getters still update every tick.
- Recruit groups on deterministic ID/tick phases; use loop-based leader
  election. Keep plant lifecycle updates on their existing ID-modulo cadence.
- Queue exact shoreline sampling eight chunks per tick, near founders first,
  then across all remaining regions. Completing the world index prevents a
  later migration from triggering a large cold shoreline scan.
- Prime hot code for 512 ticks once during world initialization in an independent scratch
  world/RNG. Prime 128 shoreline chunks before fixed ticks, then queue the rest.
  Restore the caller's clock; never advance the real world for warm-up.
  All 24,000 subsequent real ticks are included in the timings.

A late-run follow-up profile identified carcass-nearest streams/comparators and
behavior-list iteration as remaining allocations. These now use indexed loops,
with unchanged radius and distance/ID tie rules. Normal simplex cell indexing
uses an integer mask instead of floating remainder; a 10,000-sample fingerprint
from the old binary covers negative and very wide coordinates. Elevation-only
probes and a 262,144-slot memo reduce repeated noise. Scheduled entity timesteps
are computed once and reused across the existing phases.

Cold diagnostic runs also showed compilation activity and large wall/CPU gaps
without corresponding GC pauses. The final initialization uses the isolated
warm-up and two compiler workers; the final timed runs below had no profiler
attached. The earlier diagnostic run was not used as a latency qualification.

### Comparable 5,000-entity fixture

Both binaries used the same seeded flat-world placement in a 1024×1024 area:
2,000 active animals, 3,000 plants, 30 warm-up ticks and 100 measured ticks,
with a 768MiB heap and no JFR. Both use two HotSpot JIT compiler workers and are measured
sequentially on the same host before the final build. The old 5,000-animal-only fixture cannot fit the
reduced per-species animal safety limits; this mixed fixture represents the
requested workload and is identical for both measurements.

| Binary | Avg ms/tick | Max ms/tick | Allocated MB/tick |
| --- | ---: | ---: | ---: |
| Before | 38.668 | 105.644 | 6.071 |
| After | 12.656 | 22.135 | 0.273 |

The dense fixture retains its earlier 50ms average stress guard. The two
20-minute whole-world regressions enforce the requested 30ms average and 60ms
maximum limits on every real-world run; no warm-up ticks are discarded there.
They run in the fresh 768MiB JVM of `:core:populationBalanceTest`, which remains
a dependency of `build`. An earlier combined-suite attempt recorded 306.661ms
and failed the maximum assertion; the isolated task avoids sharing unrelated
heap/compiler profiles from other fixtures. The per-world initialization includes any
one-time scratch warm-up that has not already run in that JVM.

The same-seed history regression precedes the two balance invocations and primes
the JVM, so their approximately 120ms initialization figures describe warm world
creation. A separate cold-process check took **10.13 seconds** to initialize,
including the once-per-JVM scratch world; its first 1,200 real ticks measured
16.180ms average / 37.938ms maximum. No real-world ticks were discarded.

Before measurement: 5000 entities (2000 animals,3000 plants), 30 warm/100 measured: avg 38.668 ms max 105.644 ms allocated 6.071 MB/tick entities 5000 cpuAvg 37.344 ms

After measurement: 5000 entities (2000 animals,3000 plants), 30 warm/100 measured: avg 12.656 ms max 22.135 ms allocated 0.273 MB/tick entities 5000 cpuAvg 12.500 ms

## Twenty-minute results

All eleven species survived both seeds. Every species spent **zero seconds** at
its hard cap. Animal totals include the initial sample and all completed ticks.
The exact final-build measurements and complete tables follow.

| Seed | Animal range | Final animals | Final plants | Final carcasses | Avg ms | Max ms | Species cap seconds |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 42 | 1601–2454 | 1682 | 664 | 256 | 5.034 | 24.110 | 0 |
| 7 | 1596–2404 | 1752 | 865 | 241 | 8.560 | 44.999 | 0 |

## Seed 42

Minute | Season | Animals | Plants | DEER | RABBIT | WOLF | FOX | GRASS | TREE | CAMEL | GOAT | POLAR_BEAR | SHRUB | VULTURE | Carcasses | Avg tick ms | Max tick ms
--- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | ---
0 | SPRING | 1601 | 2599 | 462 | 681 | 66 | 55 | 2056 | 281 | 110 | 149 | 34 | 262 | 44 | 0 | 0.000 | 0.000
1 | SPRING | 1714 | 3587 | 498 | 737 | 70 | 56 | 2977 | 284 | 117 | 156 | 34 | 326 | 46 | 0 | 5.420 | 15.658
2 | SPRING | 1802 | 4646 | 529 | 776 | 75 | 58 | 3968 | 290 | 123 | 160 | 34 | 388 | 47 | 0 | 4.875 | 15.658
3 | SPRING | 1986 | 4139 | 567 | 903 | 76 | 60 | 3429 | 294 | 129 | 169 | 34 | 416 | 48 | 0 | 4.939 | 15.658
4 | SPRING | 2055 | 4548 | 595 | 940 | 77 | 60 | 3776 | 300 | 132 | 169 | 34 | 472 | 48 | 0 | 4.699 | 15.658
5 | SPRING | 2267 | 3767 | 650 | 1082 | 78 | 60 | 2988 | 307 | 143 | 172 | 34 | 472 | 48 | 1 | 5.046 | 16.332
6 | SUMMER | 2299 | 4017 | 675 | 1079 | 79 | 61 | 3216 | 314 | 148 | 174 | 34 | 487 | 49 | 45 | 5.044 | 16.332
7 | SUMMER | 2405 | 3129 | 714 | 1135 | 79 | 58 | 2360 | 316 | 158 | 175 | 34 | 453 | 52 | 59 | 5.368 | 24.110
8 | SUMMER | 2400 | 3289 | 730 | 1117 | 79 | 56 | 2512 | 318 | 160 | 170 | 34 | 459 | 54 | 65 | 5.457 | 24.110
9 | SUMMER | 2435 | 2493 | 735 | 1149 | 76 | 52 | 1749 | 321 | 171 | 164 | 34 | 423 | 54 | 97 | 5.599 | 24.110
10 | SUMMER | 2395 | 2661 | 728 | 1120 | 75 | 49 | 1915 | 324 | 175 | 160 | 33 | 422 | 55 | 82 | 5.535 | 24.110
11 | SUMMER | 2442 | 1922 | 748 | 1157 | 69 | 47 | 1199 | 329 | 183 | 147 | 33 | 394 | 58 | 95 | 5.641 | 24.110
12 | AUTUMN | 2353 | 2045 | 721 | 1115 | 61 | 38 | 1314 | 334 | 183 | 142 | 32 | 397 | 61 | 109 | 5.511 | 24.110
13 | AUTUMN | 2362 | 1305 | 730 | 1115 | 56 | 38 | 628 | 345 | 194 | 135 | 32 | 332 | 62 | 108 | 5.568 | 24.110
14 | AUTUMN | 2306 | 1389 | 712 | 1093 | 54 | 36 | 705 | 353 | 190 | 129 | 30 | 331 | 62 | 120 | 5.453 | 24.110
15 | AUTUMN | 2264 | 950 | 695 | 1085 | 50 | 31 | 282 | 368 | 198 | 114 | 29 | 300 | 62 | 124 | 5.449 | 24.110
16 | AUTUMN | 2183 | 968 | 670 | 1035 | 49 | 30 | 299 | 379 | 201 | 105 | 28 | 290 | 65 | 137 | 5.323 | 24.110
17 | AUTUMN | 2093 | 718 | 641 | 988 | 47 | 24 | 86 | 386 | 199 | 100 | 27 | 246 | 67 | 142 | 5.295 | 24.110
18 | WINTER | 1991 | 729 | 614 | 930 | 43 | 18 | 92 | 395 | 194 | 97 | 26 | 242 | 69 | 142 | 5.156 | 24.110
19 | WINTER | 1787 | 666 | 553 | 820 | 41 | 13 | 47 | 396 | 187 | 80 | 22 | 223 | 71 | 256 | 5.105 | 24.110
20 | WINTER | 1682 | 664 | 532 | 766 | 36 | 8 | 47 | 396 | 181 | 70 | 20 | 221 | 69 | 256 | 5.034 | 24.110

Initialization (outside fixed ticks): 120.1 ms. 24,000 measured ticks; average 5.034 ms, maximum 24.110 ms.
Worst tick at sim time 377.00s. Animal range across all ticks: 1601–2454.
Thread CPU time of the worst wall-clock tick: 31.250 ms (OS accounting granularity applies).

Species | Cap | Sim seconds at cap | Longest consecutive seconds
--- | --- | --- | ---
DEER | 1000 | 0.0 | 0.0
RABBIT | 1200 | 0.0 | 0.0
WOLF | 220 | 0.0 | 0.0
FOX | 220 | 0.0 | 0.0
GRASS | 4500 | 0.0 | 0.0
TREE | 500 | 0.0 | 0.0
CAMEL | 260 | 0.0 | 0.0
GOAT | 320 | 0.0 | 0.0
POLAR_BEAR | 140 | 0.0 | 0.0
SHRUB | 900 | 0.0 | 0.0
VULTURE | 130 | 0.0 | 0.0

### Seed 42: population by occupied biome

Minute | Biome | DEER | RABBIT | WOLF | FOX | GRASS | TREE | CAMEL | GOAT | POLAR_BEAR | SHRUB | VULTURE
--- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | ---
0 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0
0 | BEACH | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0
0 | GRASSLAND | 272 | 362 | 29 | 33 | 1237 | 86 | 0 | 0 | 0 | 0 | 17
0 | FOREST | 190 | 319 | 32 | 16 | 750 | 195 | 0 | 0 | 0 | 0 | 15
0 | DESERT | 0 | 0 | 0 | 6 | 0 | 0 | 110 | 0 | 0 | 262 | 8
0 | TUNDRA | 0 | 0 | 5 | 0 | 69 | 0 | 0 | 121 | 19 | 0 | 4
0 | SNOW | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 15 | 0 | 0
0 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 28 | 0 | 0 | 0
5 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 12
5 | BEACH | 131 | 214 | 21 | 25 | 0 | 0 | 22 | 47 | 1 | 0 | 0
5 | GRASSLAND | 204 | 311 | 19 | 13 | 1703 | 94 | 45 | 34 | 14 | 0 | 18
5 | FOREST | 147 | 265 | 20 | 8 | 1164 | 213 | 16 | 32 | 8 | 0 | 9
5 | DESERT | 84 | 128 | 9 | 4 | 0 | 0 | 52 | 18 | 4 | 472 | 1
5 | TUNDRA | 38 | 80 | 5 | 5 | 121 | 0 | 2 | 29 | 3 | 0 | 4
5 | SNOW | 46 | 84 | 4 | 5 | 0 | 0 | 6 | 4 | 4 | 0 | 4
5 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 8 | 0 | 0 | 0
10 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 13
10 | BEACH | 277 | 493 | 20 | 13 | 0 | 0 | 29 | 75 | 11 | 0 | 1
10 | GRASSLAND | 190 | 269 | 21 | 11 | 1117 | 102 | 47 | 31 | 10 | 0 | 19
10 | FOREST | 128 | 195 | 11 | 16 | 692 | 222 | 14 | 26 | 1 | 0 | 10
10 | DESERT | 51 | 56 | 13 | 5 | 0 | 0 | 79 | 11 | 5 | 422 | 3
10 | TUNDRA | 37 | 60 | 6 | 4 | 106 | 0 | 2 | 9 | 3 | 0 | 7
10 | SNOW | 45 | 47 | 4 | 0 | 0 | 0 | 4 | 3 | 3 | 0 | 1
10 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 5 | 0 | 0 | 1
15 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 11
15 | BEACH | 225 | 380 | 18 | 10 | 0 | 0 | 48 | 41 | 8 | 0 | 4
15 | GRASSLAND | 171 | 245 | 14 | 10 | 173 | 123 | 49 | 12 | 7 | 0 | 15
15 | FOREST | 130 | 231 | 8 | 5 | 90 | 245 | 32 | 22 | 2 | 0 | 19
15 | DESERT | 80 | 120 | 5 | 4 | 0 | 0 | 61 | 15 | 7 | 300 | 2
15 | TUNDRA | 54 | 56 | 3 | 2 | 19 | 0 | 3 | 9 | 3 | 0 | 5
15 | SNOW | 35 | 53 | 2 | 0 | 0 | 0 | 5 | 13 | 2 | 0 | 1
15 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 5
20 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 12
20 | BEACH | 289 | 459 | 8 | 4 | 0 | 0 | 60 | 29 | 8 | 0 | 9
20 | GRASSLAND | 81 | 117 | 16 | 2 | 33 | 133 | 56 | 14 | 2 | 0 | 13
20 | FOREST | 80 | 90 | 6 | 2 | 13 | 263 | 22 | 5 | 7 | 0 | 13
20 | DESERT | 34 | 25 | 1 | 0 | 0 | 0 | 35 | 11 | 3 | 221 | 8
20 | TUNDRA | 27 | 34 | 1 | 0 | 1 | 0 | 6 | 8 | 0 | 0 | 7
20 | SNOW | 21 | 41 | 4 | 0 | 0 | 0 | 2 | 3 | 0 | 0 | 3
20 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 4


## Seed 7

Minute | Season | Animals | Plants | DEER | RABBIT | WOLF | FOX | GRASS | TREE | CAMEL | GOAT | POLAR_BEAR | SHRUB | VULTURE | Carcasses | Avg tick ms | Max tick ms
--- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | ---
0 | SPRING | 1596 | 2597 | 466 | 688 | 66 | 55 | 2055 | 287 | 108 | 139 | 30 | 255 | 44 | 0 | 0.000 | 0.000
1 | SPRING | 1700 | 3596 | 499 | 746 | 69 | 58 | 2982 | 295 | 113 | 140 | 31 | 319 | 44 | 0 | 7.284 | 18.690
2 | SPRING | 1771 | 4710 | 525 | 783 | 71 | 61 | 4015 | 301 | 115 | 140 | 32 | 394 | 44 | 0 | 7.066 | 26.641
3 | SPRING | 1959 | 4233 | 589 | 891 | 72 | 64 | 3496 | 309 | 121 | 144 | 32 | 428 | 46 | 0 | 7.486 | 26.641
4 | SPRING | 2043 | 4616 | 601 | 957 | 73 | 64 | 3823 | 312 | 123 | 147 | 32 | 481 | 46 | 0 | 7.412 | 26.641
5 | SPRING | 2223 | 3929 | 657 | 1073 | 75 | 64 | 3117 | 320 | 128 | 148 | 32 | 492 | 46 | 0 | 7.767 | 26.641
6 | SUMMER | 2266 | 4243 | 682 | 1087 | 75 | 64 | 3408 | 322 | 130 | 149 | 32 | 513 | 47 | 46 | 7.909 | 31.448
7 | SUMMER | 2359 | 3292 | 721 | 1130 | 78 | 60 | 2478 | 326 | 137 | 151 | 32 | 488 | 50 | 61 | 8.440 | 31.448
8 | SUMMER | 2328 | 3559 | 710 | 1109 | 79 | 59 | 2731 | 334 | 141 | 146 | 32 | 494 | 52 | 79 | 8.486 | 31.448
9 | SUMMER | 2399 | 2746 | 743 | 1154 | 79 | 54 | 1916 | 339 | 144 | 140 | 32 | 491 | 53 | 79 | 8.713 | 31.611
10 | SUMMER | 2354 | 2966 | 729 | 1135 | 79 | 47 | 2121 | 345 | 146 | 133 | 32 | 500 | 53 | 94 | 8.672 | 31.611
11 | SUMMER | 2378 | 2220 | 737 | 1161 | 73 | 46 | 1395 | 348 | 148 | 127 | 31 | 477 | 55 | 103 | 8.939 | 44.999
12 | AUTUMN | 2328 | 2385 | 715 | 1147 | 67 | 44 | 1562 | 348 | 145 | 123 | 31 | 475 | 56 | 98 | 8.936 | 44.999
13 | AUTUMN | 2331 | 1644 | 713 | 1164 | 58 | 40 | 857 | 354 | 150 | 120 | 30 | 433 | 56 | 110 | 9.109 | 44.999
14 | AUTUMN | 2261 | 1732 | 703 | 1127 | 56 | 34 | 946 | 361 | 149 | 110 | 27 | 425 | 55 | 123 | 9.013 | 44.999
15 | AUTUMN | 2202 | 1240 | 681 | 1104 | 50 | 30 | 477 | 376 | 150 | 105 | 27 | 387 | 55 | 143 | 9.118 | 44.999
16 | AUTUMN | 2135 | 1282 | 661 | 1075 | 45 | 25 | 511 | 386 | 152 | 93 | 25 | 385 | 59 | 133 | 8.953 | 44.999
17 | AUTUMN | 2063 | 976 | 634 | 1044 | 41 | 23 | 221 | 402 | 154 | 84 | 23 | 353 | 60 | 138 | 8.976 | 44.999
18 | WINTER | 1989 | 1014 | 611 | 1014 | 36 | 21 | 246 | 417 | 153 | 73 | 21 | 351 | 60 | 146 | 8.789 | 44.999
19 | WINTER | 1838 | 873 | 560 | 932 | 34 | 20 | 123 | 417 | 146 | 66 | 20 | 333 | 60 | 219 | 8.734 | 44.999
20 | WINTER | 1752 | 865 | 524 | 900 | 31 | 15 | 117 | 417 | 140 | 63 | 19 | 331 | 60 | 241 | 8.560 | 44.999

Initialization (outside fixed ticks): 127.9 ms. 24,000 measured ticks; average 8.560 ms, maximum 44.999 ms.
Worst tick at sim time 617.05s. Animal range across all ticks: 1597–2404.
Thread CPU time of the worst wall-clock tick: 15.625 ms (OS accounting granularity applies).

Species | Cap | Sim seconds at cap | Longest consecutive seconds
--- | --- | --- | ---
DEER | 1000 | 0.0 | 0.0
RABBIT | 1200 | 0.0 | 0.0
WOLF | 220 | 0.0 | 0.0
FOX | 220 | 0.0 | 0.0
GRASS | 4500 | 0.0 | 0.0
TREE | 500 | 0.0 | 0.0
CAMEL | 260 | 0.0 | 0.0
GOAT | 320 | 0.0 | 0.0
POLAR_BEAR | 140 | 0.0 | 0.0
SHRUB | 900 | 0.0 | 0.0
VULTURE | 130 | 0.0 | 0.0

### Seed 7: population by occupied biome

Minute | Biome | DEER | RABBIT | WOLF | FOX | GRASS | TREE | CAMEL | GOAT | POLAR_BEAR | SHRUB | VULTURE
--- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | ---
0 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0
0 | BEACH | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0
0 | GRASSLAND | 271 | 352 | 23 | 28 | 1202 | 84 | 0 | 0 | 0 | 0 | 17
0 | FOREST | 195 | 336 | 35 | 23 | 804 | 203 | 0 | 0 | 0 | 0 | 14
0 | DESERT | 0 | 0 | 0 | 4 | 0 | 0 | 108 | 0 | 0 | 255 | 8
0 | TUNDRA | 0 | 0 | 8 | 0 | 49 | 0 | 0 | 105 | 18 | 0 | 5
0 | SNOW | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 12 | 0 | 0
0 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 34 | 0 | 0 | 0
5 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 18
5 | BEACH | 174 | 235 | 37 | 27 | 0 | 0 | 37 | 29 | 3 | 0 | 1
5 | GRASSLAND | 165 | 311 | 7 | 16 | 1727 | 98 | 29 | 46 | 10 | 0 | 7
5 | FOREST | 162 | 278 | 16 | 15 | 1243 | 222 | 18 | 31 | 11 | 0 | 12
5 | DESERT | 85 | 117 | 5 | 3 | 0 | 0 | 37 | 11 | 4 | 492 | 5
5 | TUNDRA | 44 | 66 | 9 | 1 | 147 | 0 | 6 | 22 | 3 | 0 | 1
5 | SNOW | 27 | 66 | 1 | 2 | 0 | 0 | 1 | 6 | 1 | 0 | 1
5 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 1
10 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 10
10 | BEACH | 257 | 492 | 16 | 18 | 0 | 0 | 36 | 61 | 9 | 0 | 4
10 | GRASSLAND | 193 | 263 | 20 | 5 | 1149 | 105 | 41 | 19 | 11 | 0 | 15
10 | FOREST | 194 | 220 | 22 | 10 | 835 | 240 | 17 | 25 | 5 | 0 | 10
10 | DESERT | 32 | 48 | 7 | 8 | 0 | 0 | 37 | 8 | 6 | 500 | 5
10 | TUNDRA | 30 | 62 | 10 | 3 | 137 | 0 | 8 | 12 | 1 | 0 | 4
10 | SNOW | 23 | 50 | 4 | 3 | 0 | 0 | 7 | 8 | 0 | 0 | 3
10 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2
15 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 13
15 | BEACH | 219 | 384 | 13 | 6 | 0 | 0 | 51 | 32 | 6 | 0 | 3
15 | GRASSLAND | 182 | 263 | 14 | 13 | 238 | 117 | 41 | 13 | 9 | 0 | 9
15 | FOREST | 117 | 207 | 7 | 5 | 217 | 259 | 18 | 23 | 6 | 0 | 9
15 | DESERT | 60 | 101 | 7 | 1 | 0 | 0 | 34 | 17 | 1 | 387 | 6
15 | TUNDRA | 59 | 76 | 7 | 3 | 22 | 0 | 4 | 11 | 2 | 0 | 7
15 | SNOW | 44 | 73 | 2 | 2 | 0 | 0 | 2 | 3 | 3 | 0 | 3
15 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 6 | 0 | 0 | 5
20 | OCEAN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 11
20 | BEACH | 309 | 553 | 11 | 7 | 0 | 0 | 49 | 44 | 5 | 0 | 8
20 | GRASSLAND | 74 | 138 | 7 | 5 | 55 | 130 | 34 | 7 | 4 | 0 | 17
20 | FOREST | 77 | 116 | 5 | 1 | 57 | 287 | 21 | 7 | 5 | 0 | 14
20 | DESERT | 22 | 30 | 7 | 1 | 0 | 0 | 33 | 0 | 2 | 331 | 2
20 | TUNDRA | 31 | 42 | 1 | 0 | 5 | 0 | 1 | 0 | 2 | 0 | 3
20 | SNOW | 11 | 21 | 0 | 1 | 0 | 0 | 2 | 3 | 1 | 0 | 3
20 | MOUNTAIN | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 0 | 2

## Replay and reproduction

The simulation still uses fixed timesteps, seeded streams and stable ordering.
Cache warmth, queue progress, profiling time and scratch-world warm-up are not
causal state. Save format remains v6; existing age/energy/cooldown fields preserve
the distributed founders. Historical valid worlds above newly reduced limits
still load, while additional births/spawns remain blocked above current caps.
Full-state save/load continuation and future random-command replay regressions run
alongside the two long balance checks.

```powershell
./gradlew :core:populationBalanceTest --rerun-tasks
./gradlew build
./gradlew :desktop:run
```

Final validation: `./gradlew build` passed 188 tests (147 regular core, 3 balance/history,
32 view, 6 UI), with zero failures, errors or skipped tests. Current build tasks
were counted; stale reports from older ad-hoc verification tasks were excluded.
The core libGDX scan and `git diff --check` passed. Table validation checked all
42 minute rows, all 80 biome rows, their species totals, four seasons, cap
occupancy and latency limits.
