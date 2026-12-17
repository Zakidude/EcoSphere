# Milestone 12D: seed-42 ten-minute balance report

Default regional weather, fixed 20Hz, animal LOD off. No species became extinct or exceeded its cap.

Minute | Deer | Rabbit | Wolf | Fox | Grass | Tree | Camel | Goat | PolarBear | Shrub
--- | --- | --- | --- | --- | --- | --- | --- | --- | --- | ---
0 | 825 | 715 | 88 | 86 | 4553 | 457 | 103 | 133 | 44 | 583
1 | 825 | 826 | 88 | 86 | 5996 | 457 | 103 | 133 | 44 | 752
2 | 936 | 826 | 101 | 99 | 6000 | 457 | 115 | 148 | 44 | 1248
3 | 951 | 952 | 101 | 99 | 6000 | 457 | 115 | 148 | 47 | 1496
4 | 1036 | 954 | 101 | 99 | 6000 | 457 | 115 | 148 | 47 | 1500
5 | 1037 | 953 | 101 | 99 | 5996 | 506 | 115 | 148 | 47 | 1498
6 | 1036 | 952 | 101 | 99 | 5999 | 506 | 117 | 148 | 47 | 1495
7 | 1043 | 956 | 101 | 88 | 5994 | 506 | 117 | 148 | 47 | 1500
8 | 1044 | 959 | 97 | 88 | 5994 | 506 | 117 | 148 | 47 | 1500
9 | 1042 | 966 | 92 | 88 | 5990 | 511 | 117 | 148 | 47 | 1499
10 | 1043 | 971 | 88 | 88 | 5998 | 511 | 117 | 148 | 45 | 1491

## Animal states at minute 10

State | Animals
--- | ---
WANDERING | 2243
FLEEING | 53
HUNTING | 121
EATING | 1
RESTING | 0
DRINKING | 21
SLEEPING | 61
DEAD | 0

## Timing

12D full-world ticks: avg 17.470 ms, max 122.709 ms, final 10500 entities

5000 active animals, 1024x1024 area, 30 warmup + 100 measured ticks: 47.660 ms/tick; 50 ms budget

Measured in the headless survival test over 12,000 ticks; includes update/reproduction and test observer assertions, excludes rendering/publication and report sampling. Maximum includes JVM/GC/host effects. The dense 5,000-animal movement workload explicitly disables sleep.

Build: {'tests': 155, 'failures': 0, 'errors': 0, 'skipped': 0}
