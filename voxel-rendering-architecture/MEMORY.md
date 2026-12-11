# Project Memory — Canonical State for AI Agents

This file is the compact source of truth between coding sessions. Keep it factual and current. Do not turn it into a transcript or a speculative idea dump.

## Project identity

- Project: Custom OpenGL Volumetric & Voxel Renderer (working title; final public name not selected).
- Target: Minecraft 1.20.1, Fabric client.
- Language: Java 17 and GLSL.
- License target: MIT.
- Required dependencies: Minecraft, Fabric Loader and Fabric API.
- Optional compatibility targets: Sodium and Iris; neither is a hard dependency.

## Current status

- Architecture and staged roadmap drafted.
- No implementation milestone should be marked complete until its acceptance gate passes.
- Current implementation focus: Stage 0, then Stage 1 only.
- **2026-12-10:** Gradle project created (Minecraft 1.20.1, Fabric Loader 0.15.11, Fabric API 0.92.2+1.20.1, Yarn 1.20.1+build.10, Loom 1.6.12, Gradle 8.8, Java 17).
- Stage 1 code exists: capability probe, shader loader, resource tracker, scoped state guard, orphaning streaming buffer, immutable cube mesh, 32-byte instance records, one instanced draw at `WorldRenderEvents.LAST`, F8 toggle (default off).
- `./gradlew build` passes and 4 CPU unit tests pass (instance record layout and palette).
- Stage 1 review (2026-12-10): shader attribute indices are bound before link; the pass fills its CPU instance buffer once; every GL object is released through one tracker; the state guard restores only the states the pass changes.
- **Not runtime-tested:** no Minecraft client has been launched (the build environment has no GPU or display). The Stage 1 acceptance gate is open.
- Placeholder identifiers: mod id `voxelrender`, package `com.example.voxelrender`, Maven group `com.example.voxelrender`. Renaming them is a user decision.
- Not implemented yet: persistent ring buffer, instanced-attribute path, GL debug output, any Stage 2/3 code.

## Locked technical constraints

1. Reuse Minecraft's existing OpenGL context. Never create a second context or change GLFW context hints.
2. Baseline implementation must run on an OpenGL 3.2 core-compatible path. Higher capabilities are optional tiers.
3. Use `WorldRenderEvents.LAST` as the initial complete-scene post-processing hook.
4. `AFTER_TRANSLUCENT` is before Fabulous translucency composition; do not treat it as the universal final scene hook.
5. No synchronous GPU-to-CPU pixel/texture readback.
6. No per-frame scanning of loaded chunks or blocks.
7. Do not access mutable Minecraft world/chunk state from worker threads. Snapshot on the client thread; process immutable copies off-thread.
8. All GL work and GPU resource lifecycle operations run on the render thread.
9. Baseline streaming uses orphaning/subdata. Persistent mapping is optional behind `ARB_buffer_storage` and fence ownership.
10. The first volumetric pass is screen-space and approximate; it is not a shadow-map replacement with complete world visibility.
11. Voxel grid initial target: 128³, one voxel per block, `R32UI` (8 MiB for the main grid), camera-centered and chunk-aligned.
12. Voxel traversal uses coarse occupancy skipping before fine DDA.
13. Fragment-shader voxel path is mandatory; compute is optional.
14. When Iris shader packs are active, pause the custom post-process unless a tested integration bridge exists. Never bind an assumed Iris framebuffer.
15. Keep packages separated into `gl/`, `world/`, `pipeline/`, `client/`, `compat/` and narrow `mixin/` hooks.

## Data layout decisions

### Stage 1 instance record

- 32 bytes: two `vec4` records.
- `vec4`: camera-relative position + scale.
- `vec4`: RGBA color.
- One immutable cube mesh; one instanced draw for 1,000 cubes.
- Baseline may fetch instance records by `gl_InstanceID` from a texture buffer; use instanced attributes when supported and appropriate.

### Stage 3 voxel record

- One unsigned 32-bit word per voxel.
- Bits 0–15: material ID (`0` = empty).
- Bits 16–23: material/occupancy flags.
- Bits 24–31: auxiliary value; semantics must be documented before implementation.
- Material properties live in a separate table.
- Coarse occupancy grid: initially 8³ cells for a 128³ grid aligned to 16³ chunk sections.

## Decisions that must not be silently reversed

- Do not replace `WorldRenderEvents.LAST` with `AFTER_TRANSLUCENT` for the complete post-process without a specific target/lifecycle reason and a new test.
- Do not turn `GLStateGuard` into a full-state query/restore on every draw.
- Do not add a Sodium or Iris hard dependency.
- Do not require compute shaders or persistent mapping.
- Do not add full-world scans to render callbacks.
- Do not enable one-bounce GI before the base voxel pass is validated and benchmarked.

## Known open questions

- Whether the matrix stack at `WorldRenderEvents.LAST` is the unmodified world model-view matrix under vanilla, Fabulous, Sodium and Iris. The debug pass assumes yes and strips its translation.
- Exact active scene color/depth attachment behavior under vanilla normal, vanilla Fabulous and each supported optional renderer version.
- Exact pinned Fabric Loader/Fabric API/Sodium/Iris versions for the first compatibility matrix.
- Final public mod name, package name and mod ID.
- Initial block-shape policy for partial blocks, fluids, cutout plants and custom block models.
- Final emitter budgets, ray budgets and quality defaults; these must be selected from benchmarks.

## Update protocol

After every implementation task:

1. Update **Current status** and any relevant constraints/layout details.
2. Add or amend a decision in `DECISIONS.md` if an architecture choice was made.
3. Update `ROADMAP.md` checkboxes only when tests pass.
4. Add measured results to `PERFORMANCE.md` for render-path changes.
5. Add tested versions/results to `COMPATIBILITY.md` only after actually running them.
6. Record unresolved questions; never turn an assumption into a fact.
