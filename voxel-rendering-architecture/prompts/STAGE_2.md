# AI Implementation Prompt — Stage 2: Emitter Cache and Volumetrics

Do not begin until Stage 1's acceptance gate is marked complete. Read `AI_RULES.md`, `ARCHITECTURE.md`, `MEMORY.md`, `ROADMAP.md`, and the Stage 2 sections of `TESTING.md`.

## Goal

Build an event-driven cache of relevant block-light emitters and a low-resolution, depth-aware screen-space volumetric scattering pass. Do not implement the effect as a list of unoccluded light cones.

## Work order

1. Inspect exact Fabric API 1.20.1 events and Mixin targets. Do not assume a generic client block-change event exists; use a narrow, version-verified hook if needed.
2. Add chunk load/unload handling and client-thread snapshots. Never read live world/chunk objects from workers.
3. Add immutable snapshots, world-generation tokens, per-chunk revisions, bounded worker queues and stale-result rejection.
4. Add palette-aware section filtering, emitter extraction, spatial lookup, frustum/distance culling and deterministic light budgets.
5. Implement `SceneInputProvider`. Validate the active source color/depth target for normal vanilla and Fabulous modes. Do not hard-code framebuffer IDs or assume depth is sampleable.
6. Implement a half-resolution screen-space pass with a small fixed sample count, bounded local-light count, depth-based visibility approximation and a tested output format.
7. Implement depth-aware bilateral upsample and a single composite pass.
8. Add simple quality settings. Add temporal accumulation only after reprojection, depth/disocclusion rejection and history reset behavior are implemented.
9. Apply the compatibility policy: if Iris has an active shader pack and there is no tested bridge, pause the post-process. Do not bind an assumed Iris target.

## Constraints

- No per-frame world scans.
- No unbounded per-pixel light loops.
- No synchronous GPU readback.
- Do not claim complete shadows or physically accurate glass transmission.
- Preserve vanilla state and fail safely on unsupported framebuffer layouts.

## Acceptance and documentation

Follow the Stage 2 roadmap gate and testing matrix. Record real p50/p95/p99/max and per-pass timings, active-light counts and quality settings. Update `MEMORY.md`, `ROADMAP.md`, `PERFORMANCE.md`, `COMPATIBILITY.md` and `TESTING.md` honestly. Do not start Stage 3 in the same task.
