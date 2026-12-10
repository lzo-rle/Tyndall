# Roadmap

This roadmap is the execution order. Do not skip acceptance gates. A task is not complete because code compiles; its observable behavior and fallback path must also pass.

## Status legend

- `[ ]` Not started
- `[-]` In progress
- `[x]` Implemented and acceptance-tested
- `[!]` Blocked or needs redesign

## Stage 0 — Repository and build foundation

- [ ] Create Fabric 1.20.1 client project with Java 17 and pinned dependency versions.
- [ ] Add MIT license and project metadata placeholders without inventing an owner/name.
- [ ] Create package skeleton from `ARCHITECTURE.md`.
- [ ] Add CI for Gradle build and CPU-side unit tests.
- [ ] Verify client entrypoint loads and exits in a clean vanilla instance.
- [ ] Record exact build/runtime versions in `COMPATIBILITY.md`.

**Gate:** clean build, client starts, no GL objects or render hooks created prematurely.

## Stage 1 — Core OpenGL engine and debug cubes

### 1A. Context and capabilities
- [ ] Initialize capability detection only after Minecraft's GL context is current.
- [ ] Implement immutable `GLCapabilitiesProfile` and startup summary.
- [ ] Verify baseline shader language/profile and optional capability flags.
- [ ] Add development-only GL debug output when supported.

### 1B. Resource and state safety
- [ ] Implement shader loading/compilation with complete error logs.
- [ ] Implement GL resource ownership/tracking and teardown.
- [ ] Implement pass-level scoped state handling for only the states the pass changes.
- [ ] Add framebuffer/viewport validation helpers.

### 1C. Streaming and geometry
- [ ] Implement baseline orphaning upload buffer.
- [ ] Implement persistent ring buffer only when `ARB_buffer_storage` is available.
- [ ] Add immutable unit cube mesh.
- [ ] Add packed 32-byte instance record and CPU packing tests.
- [ ] Implement instanced draw using one `glDrawElementsInstanced` call.
- [ ] Use texture-buffer lookup on the baseline path or instanced attributes on a supported path.

### 1D. Render integration
- [ ] Register the debug pass at `WorldRenderEvents.LAST`.
- [ ] Add F8 toggle, disabled by default.
- [ ] Validate camera-relative transforms and depth occlusion.
- [ ] Validate state restoration with HUD, hand, resize, Fabulous and world transitions.

**Stage 1 acceptance gate:** 1,000 debug cubes, one instanced draw call, no known GL errors/state corruption/resource leaks on the baseline path. Do not begin Stage 2 until this passes.

## Stage 2 — Emitter cache and volumetric scattering

### 2A. CPU-side emitter data
- [ ] Add world-generation and chunk-revision identifiers.
- [ ] Add chunk load/unload ingestion.
- [ ] Add narrow client block-update hook with version-verified Mixin target.
- [ ] Add immutable chunk/section snapshots and bounded worker queue.
- [ ] Add palette-aware section filtering and emitter extraction.
- [ ] Add spatial hash/chunk-section emitter index.
- [ ] Add frustum/distance culling and deterministic active-light budget.
- [ ] Test block edits, chunk unload, reconnect and dimension change.

### 2B. Scene inputs and pass
- [ ] Implement `SceneInputProvider` for active color/depth source validation.
- [ ] Validate the vanilla normal and Fabulous paths separately.
- [ ] Add mod-owned low-resolution color target and resize lifecycle.
- [ ] Implement depth reconstruction with documented matrix convention.
- [ ] Implement first bounded screen-space scattering pass (start with a fixed low sample count).
- [ ] Implement depth-aware bilateral upsample/composite.
- [ ] Add quality settings and graceful disable behavior.

### 2C. Quality and compatibility
- [ ] Add a light-tile or equivalent bounded emitter selection mechanism.
- [ ] Add optional temporal accumulation only after reprojection/rejection exists.
- [ ] Test vanilla and a pinned Sodium version.
- [ ] When Iris shader packs are active, pause unless a separately tested bridge exists.
- [ ] Record visual/performance measurements and limitations.

**Stage 2 acceptance gate:** cached emitters update correctly without per-frame scans; valid depth is used only when verified; unsupported targets safely disable the pass; low/medium quality remains bounded and benchmarked.

## Stage 3 — Voxel data and acceleration

### 3A. CPU voxel representation
- [ ] Define immutable 32-bit voxel packing and CPU pack/unpack tests.
- [ ] Add material IDs and material table representation.
- [ ] Add chunk-aligned 128³ toroidal grid origin and world-coordinate mapping.
- [ ] Add chunk/section snapshot ingestion and stale-job rejection.
- [ ] Add chunk unload clearing and incremental block updates.
- [ ] Add 8³ coarse occupancy grid and synchronization rules.
- [ ] Add debug visualization of clipmap bounds, cell occupancy and material IDs.

### 3B. Ray traversal correctness
- [ ] Implement CPU reference 3D DDA.
- [ ] Test all ray octants, axis-aligned rays, zero components, negative coordinates and boundary cases.
- [ ] Implement coarse-grid empty-space skipping.
- [ ] Establish and benchmark maximum distance/step budgets.
- [ ] Compare GPU results against CPU reference test scenes.

### 3C. GPU voxel lighting
- [ ] Implement GLSL 1.50 fragment fallback for opaque occupancy and hit testing.
- [ ] Add emissive material contribution.
- [ ] Add limited colored transmission for selected transparent materials.
- [ ] Add compute variant only when all required capabilities/formats are supported.
- [ ] Add low-resolution output and depth-aware compositing.
- [ ] Add temporal history only with disocclusion rejection.
- [ ] Evaluate optional one-bounce contribution as a separate quality tier.

**Stage 3 acceptance gate:** coherent clipmap under player movement/teleports; CPU/GPU DDA agreement for defined fixtures; baseline fragment path works; compute path is optional; memory and frame budgets are measured.

## Stage 4 — Optimization and release hardening

- [ ] Profile CPU submission, GPU pass time, upload time and p99 frame time.
- [ ] Tune budgets using repeatable scenes rather than a single FPS screenshot.
- [ ] Add conservative defaults for integrated GPUs.
- [ ] Run full compatibility matrix and publish only tested combinations.
- [ ] Add configuration documentation, known limitations and troubleshooting.
- [ ] Verify MIT license and all bundled resource licenses.
- [ ] Build release artifact and test a clean installation.

## Current focus

**Only Stage 0 and Stage 1 are in scope until the Stage 1 gate passes.** The AI must not pre-implement voxel structures or volumetric shaders while the GL lifecycle and state handling are still unverified.
