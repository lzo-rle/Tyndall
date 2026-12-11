# Performance Plan and Results

This file separates benchmark methodology from measured results. Never write estimated or invented numbers into the results section.

## 1. Primary metrics

Track:

- average FPS as a secondary summary
- frame time p50, p95, p99 and maximum (milliseconds)
- CPU time spent in each mod pass and in update/ingestion queues
- GPU time per pass when asynchronous timer queries are available
- bytes uploaded per frame and per second
- number of pending chunk jobs and completed results
- active emitter count and rejected/capped emitters
- voxel DDA coarse and fine step counts (sampled/debug build only)
- GPU memory for textures, buffers, FBOs and temporal history
- fence pressure, deferred uploads and skipped optional work

Stable p99 frame time is more important than a small average-FPS gain.

## 2. Repeatable test conditions

Every result must include:

- Minecraft version and exact Fabric Loader/Fabric API versions
- Java version and JVM arguments
- operating system and display resolution
- GPU model, driver and OpenGL version/profile
- active capability tier
- vanilla/Sodium/Iris/Fabulous state and exact tested versions
- render distance, simulation distance, graphics settings and target resolution
- world/seed or a reproducible test location, camera position and movement pattern
- mod settings, quality preset, emitter count and voxel resolution
- warm-up duration, capture duration and number of runs

Compare the same scene and settings with the feature disabled and enabled. Change one variable at a time where practical.

## 3. Performance rules

1. Never use average FPS alone to claim an optimization.
2. Separate CPU submission overhead from GPU shader cost where possible.
3. Do not synchronously wait for GPU timer-query results.
4. Do not add readback of rendered textures for diagnostics.
5. Establish a no-op pass baseline before adding expensive work.
6. Keep a low-end fallback and verify that quality reduction actually reduces work.
7. Record regressions honestly, including cases where a feature is slower.

## 4. Initial budgets to validate

These are starting constraints, not performance claims:

- Debug cubes: 1,000 instances, one instanced draw.
- Volumetrics: half-resolution target initially; fixed sample count; bounded local-light count per tile.
- Voxel grid: 128³ `R32UI` main texture (8 MiB), plus separately accounted occupancy/material/history resources.
- Voxel traversal: fixed maximum ray distance and step budget; tune from CPU-reference/GPU comparison and timing.
- World ingestion: bounded worker pool and bounded per-frame upload bytes/time.
- Persistent ring: begin with 2–3 segments and grow only if fence pressure measurements justify it.

## 5. Results log

No benchmark has been performed as part of the architecture draft.

| Date | Build/commit | Hardware + driver | Scene/settings | Feature | p50 | p95 | p99 | Max | Notes |
|---|---|---|---|---|---:|---:|---:|---:|---|
| — | — | — | — | — | — | — | — | — | No measurements recorded yet. |
| 2026-12-10 | 0.1.0-stage1 | build host only, no GPU/display | — | debug cubes (1,000 instances) | not measured | not measured | not measured | not measured | Build and unit tests only; no client ran. |

Stage 1 predicts but does not measure roughly 32 KB of instance data per frame (1,000 x 32 B) and one draw call. Treat that as a design note, not a result.

## 6. Regression interpretation

- A GPU pass can be cheap while CPU chunk ingestion causes spikes; record both.
- A persistent buffer can lower upload overhead while increasing fence pressure; measure both.
- A lower-resolution pass can still be bottlenecked by light count or ray steps; record work counts.
- Temporal accumulation can reduce sample count but increase memory bandwidth and ghosting; evaluate image stability as well as time.
