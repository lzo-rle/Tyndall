# Architecture — Custom OpenGL Volumetric & Voxel Renderer

**Target:** Minecraft 1.20.1 Fabric client mod  
**License target:** MIT  
**Language:** Java 17 + GLSL  
**Required renderer:** Minecraft's existing OpenGL context  
**Baseline:** OpenGL 3.2 core-compatible code; higher versions are optional acceleration tiers

---

## 1. Project objectives and design principles

Build a self-contained rendering subsystem that can add screen-space volumetric scattering and a voxel-based lighting experiment to Minecraft without replacing the game's renderer.

The project must remain useful on older GPUs. A feature being available in OpenGL 4.3 or 4.4 must never become a hidden requirement for the entire mod.

### 1.1 Hard requirements

1. **No hard dependency on Sodium or Iris.** Fabric API and Minecraft are the required runtime dependencies. Sodium and Iris are optional compatibility targets.
2. **Never request a stronger context.** Reuse Minecraft's current context. Do not call GLFW window-hint or context-creation functions, recreate the window, or assume the context version from the GPU model.
3. **Capability-driven paths.** Probe the active context once on the render thread, build an immutable capability profile, and select the best supported path per subsystem.
4. **Vanilla-first correctness.** The mod must disable an unsupported or unsafe pass rather than corrupting the main framebuffer or leaving OpenGL state changed.
5. **No per-frame world scans.** World data is ingested on chunk load/unload and narrowly scoped block-state update hooks. Per-frame work consumes already-built caches.
6. **No synchronous GPU-to-CPU image readback.** Do not use `glReadPixels`, `glGetTexImage`, or equivalent readback in the render path. GPU-to-GPU copies and asynchronously harvested timer-query results are allowed.
7. **Camera-relative precision.** Convert world-space doubles to camera-relative floats only after subtracting the camera position on the CPU. Keep world/chunk coordinates in integer or double precision on the CPU.
8. **Bounded work.** Chunk ingestion, uploads, active lights, ray steps, temporary buffers and history storage all have explicit budgets.
9. **Small, measurable changes.** Each implementation task has a test and a performance measurement. Do not optimize by intuition alone.
10. **No renderer takeover.** Do not replace `WorldRenderer`, `RenderSystem`, the window lifecycle or the complete terrain pipeline for this project.

### 1.2 Quality goals

- Low CPU driver overhead and minimal redundant state changes.
- Stable frame pacing, not merely a higher average FPS.
- Graceful degradation on integrated GPUs.
- Incremental world updates and bounded upload spikes.
- Reproducible tests across vanilla, Sodium and relevant Iris states.
- Clear separation between world-data ingestion, GPU resource ownership and frame execution.

### 1.3 Explicit visual limitations

The first volumetric implementation is a **screen-space approximation**, not a full participating-media renderer. It cannot correctly represent off-screen occluders, hidden geometry, arbitrary refraction or physically correct colored transmission through every transparent surface.

The voxel pass is a **discrete block-grid approximation**. It initially represents selected block geometry and material properties, not every entity, model, fluid surface, animated model or custom renderer. Direct emissive contribution comes before multi-bounce global illumination.

Do not describe a feature as physically accurate or complete until its data model and test coverage justify that claim.

---

## 2. Runtime and OpenGL capability model

### 2.1 Context ownership

Minecraft owns the GLFW window and OpenGL context. The mod initializes GL resources only after the client context is current and only on Minecraft's render thread. All GL object creation, mutation, upload, draw and deletion must happen on that thread unless a documented API explicitly permits otherwise.

Use LWJGL already supplied by Minecraft. Do not shade another LWJGL copy, initialize another context, or introduce JNI/native code.

### 2.2 Capability tiers

Probe `GL.getCapabilities()` once after context initialization. Store the results in an immutable `GLCapabilitiesProfile`. Check both core-version support and extension/function availability; do not infer support from a GPU name or driver string.

| Tier | Minimum capability | Use |
|---|---|---|
| A — baseline | OpenGL 3.2 core | GLSL 1.50 shaders, buffer objects, instanced draw calls, integer/3D textures and texture-buffer based instance/material lookup where supported by the active core/extension set |
| B — convenience | OpenGL 3.3 or `ARB_instanced_arrays` | Per-instance vertex attributes and attribute divisors; optional simpler instance uploads |
| C — 4.2 | OpenGL 4.2 / relevant ARB extensions | Immutable texture storage, image load/store, base-instance drawing where useful |
| D — compute | OpenGL 4.3 or `ARB_compute_shader` plus required image-load/store functionality | Compute shaders, SSBO-based work queues and compute voxel passes |
| E — persistent upload | OpenGL 4.4 or `ARB_buffer_storage` | Persistent mapped ring-buffer uploads with explicit segment ownership and fences |
| Diagnostics | `KHR_debug` or supported debug-output extension | Labels, debug groups and GL error diagnostics in development builds |

**Important:** `ARB_base_instance` is an optimization, not a requirement for the instanced renderer. `ARB_buffer_storage` is not the same feature as compute shaders. Persistent mapping must not be enabled merely because a driver exposes an unrelated 4.x capability.

### 2.3 Baseline shader design

- Baseline shaders target GLSL 1.50 (`#version 150`) unless a tested 3.2-compatible shader path proves otherwise.
- Avoid assuming GLSL 4.x layout qualifiers, SSBOs, compute stages or image load/store in baseline shaders.
- Compile and validate every shader variant during development. Report the exact shader name and compiler log on failure.
- Keep common mathematical code and constants shared where practical, but maintain separate fragment and compute entry points when their interfaces differ.
- A shader compilation failure disables only the affected feature and leaves vanilla rendering operational.

### 2.4 Capability profile contract

`GLCapabilitiesProfile` is created once and exposes named capabilities, not raw extension-string checks throughout the project. Example fields:

- `supportsInstancedArrays`
- `supportsTextureStorage`
- `supportsImageLoadStore`
- `supportsComputeShaders`
- `supportsShaderStorageBuffers`
- `supportsBufferStorage`
- `supportsPersistentMapping`
- `supportsDebugOutput`

Every advanced path must declare all capabilities it requires. If any required feature is missing, select the documented fallback. Log one concise capability summary at startup; do not spam logs every frame.

---

## 3. Repository and package boundaries

Use a small package tree. Do not introduce a framework or excessive abstraction layers.

```text
src/main/java/<package>/
  <ProjectMod>.java                 # common mod entry point, if needed
  client/
    ClientEntrypoint.java           # client registration only
    ClientConfig.java
    input/DebugKeybinds.java
    compat/
      SodiumCompat.java             # detection/compatibility policy; no hard dependency
      IrisCompat.java               # optional API bridge; no hard dependency
    mixin/
      ClientWorldMixin.java         # narrow client block-update notification only
    gl/
      GLCapabilitiesProfile.java
      GLResource.java
      GLResourceTracker.java
      ScopedGLState.java
      GLDebug.java
      shader/ShaderProgram.java
      shader/ShaderLoader.java
      buffer/StreamingBuffer.java
      buffer/PersistentRingBuffer.java
      framebuffer/RenderTarget.java
    world/
      WorldChangeTracker.java
      chunk/ChunkSnapshot.java
      chunk/ChunkIngestionQueue.java
      light/LightEmitter.java
      light/LightEmitterIndex.java
      voxel/VoxelGrid.java
      voxel/VoxelGridManager.java
      voxel/VoxelMaterialTable.java
    pipeline/
      WorldPassCoordinator.java
      RenderPass.java
      DebugCubePass.java
      VolumetricScatteringPass.java
      VoxelLightingPass.java
      BilateralUpsamplePass.java
    util/
      CameraRelative.java
      FrustumCulling.java
      Profiling.java

src/main/resources/
  fabric.mod.json
  <projectid>.mixins.json
  assets/<projectid>/shaders/
    debug/
    volumetric/
    voxel/
```

The exact package name and mod ID may be chosen later. Until then, use one clearly marked placeholder consistently. Do not invent a public project name, Maven group or package owner.

### 3.1 Ownership rules

- `client/ClientEntrypoint`: registers events, keybinds and lifecycle callbacks. It must not contain shader code or rendering algorithms.
- `gl/`: owns GL resource wrappers, capability detection, shader compilation, buffer upload and scoped state management. It must not query Minecraft block states.
- `world/`: owns immutable CPU-side data and update queues. It must not issue GL calls from worker threads.
- `pipeline/`: coordinates render passes and consumes prepared world snapshots. It must not scan chunks or mutate Minecraft world state.
- `compat/`: optional compatibility checks and bridges. Compatibility code must be isolated so absent mods never cause class-loading errors.
- `mixin/`: narrowly targeted hooks that publish changes into the world cache. No rendering logic in mixins.

---

## 4. Frame lifecycle and render-pass placement

### 4.1 Main hook

Use `WorldRenderEvents.LAST` as the initial integration point for the complete post-world pass. In Fabric API 1.20.1, this event runs after framebuffer writes are complete and before world rendering is torn down. It is a more reliable starting point for a finished-scene effect than `AFTER_TRANSLUCENT`.

`AFTER_TRANSLUCENT` occurs before translucency composition in Fabulous mode. Use it only for a deliberate pass that targets the appropriate pre-composition target. Do not treat it as a universal final scene-color/depth hook.

### 4.2 Frame sequence

```text
Minecraft begins world rendering
  ├─ Fabric START / AFTER_SETUP
  ├─ opaque terrain and cutout layers
  ├─ entities and block entities
  ├─ translucent terrain, entities and particles
  ├─ translucency composition (Fabulous path)
  ├─ clouds / weather / remaining world framebuffer writes
  └─ Fabric LAST
       ├─ Check world, render target and compatibility policy
       ├─ Resolve/copy scene inputs GPU-to-GPU when supported
       ├─ Run optional low-resolution volumetric pass
       ├─ Run optional voxel-lighting pass
       ├─ Bilateral upsample / composite
       └─ Restore every GL state changed by the mod
  ├─ world renderer teardown
  ├─ hand / HUD / screen rendering
  └─ frame end
```

The exact source target and available depth attachment depend on the active renderer and framebuffer mode. Never assume that a particular framebuffer ID, attachment format or depth-texture binding is universal.

### 4.3 Scene input acquisition

Create a `SceneInputProvider` abstraction (or an equivalently small helper) that validates the active source color/depth inputs for the current frame.

- Prefer an existing sampleable texture attachment when the active target exposes one safely.
- Otherwise attempt a compatible GPU-to-GPU framebuffer blit/resolve into a mod-owned texture.
- Validate dimensions, sample counts, formats and framebuffer completeness.
- Do not synchronously read color/depth back to the CPU.
- If depth cannot be acquired safely, disable depth-dependent effects for that frame or session and report a useful reason once.
- Resize mod-owned targets using framebuffer pixel dimensions, not logical GUI dimensions.
- Recreate resources on framebuffer resize, world/device lifecycle changes and relevant render-target changes.

The pipeline must not bind an assumed main framebuffer by hard-coded ID. It must preserve the exact read/draw framebuffer bindings it changes.

### 4.4 Matrix and coordinate rules

- Use matrices and camera data supplied by the render context where possible.
- Confirm whether the chosen event supplies camera-relative or world-relative view transforms before applying another camera translation.
- Maintain one documented convention for view, projection, inverse projection and previous-frame view-projection matrices.
- Subtract the camera's double-precision world position before converting positions to float.
- Reset temporal history after dimension changes, world reloads, teleports, camera cuts, resolution changes or invalid matrices.

---

## 5. GL state and resource safety

### 5.1 Scoped state, not a full-state snapshot every draw

Do not query and restore every possible OpenGL state for every object or draw call. That creates unnecessary driver traffic and still risks missing state.

Implement a `ScopedGLState` (or equivalent pass-level guard) that owns a documented, minimal set of states changed by this renderer. At the start of a pass, capture only the state that cannot be known from the pass contract; set every state the pass relies on; restore changed state at the end.

Typical state categories include:

- read/draw framebuffer binding
- viewport and scissor state
- current program and VAO
- active texture unit and texture/sampler bindings touched by the pass
- blend enable/equation/function
- depth-test enable/function/mask
- cull enable/mode/front-face
- color mask
- polygon mode only if the pass changes it

Avoid `glGet*` calls inside inner loops. Never assume that restoring a raw GL binding automatically updates Minecraft's internal state cache. Where a state is tracked by Minecraft's render abstraction, use the matching abstraction or a verified integration strategy. Do not patch private cache fields as a shortcut.

### 5.2 Pass contract

Each `RenderPass` declares:

- inputs required (color, depth, matrices, world cache)
- outputs written
- capabilities required
- GL states it changes
- target dimensions and format
- whether it supports Fabulous mode and optional renderers
- its own failure/disable policy

A pass must either complete and restore state or abort cleanly. A shader/resource error must never leave blending, depth testing or framebuffer bindings altered for vanilla.

### 5.3 Resource lifecycle

- Create resources lazily on the render thread.
- Give each GL resource one owner and one explicit deletion path.
- Delete resources on world/renderer lifecycle teardown where appropriate and on client shutdown.
- Defer deletion of resources still referenced by queued GPU work when persistent buffers or asynchronous uploads are used.
- Use fence-guarded retirement for resources whose lifetime overlaps GPU execution.
- Track allocated bytes in development builds.
- Never silently leak a new FBO, texture, shader or buffer on resize.

---

## 6. GPU streaming and memory architecture

### 6.1 Streaming tiers

**Baseline path:** use a small number of buffer objects with `glBufferData(..., NULL, GL_STREAM_DRAW)` orphaning and `glBufferSubData` (or an equivalent supported update method). Upload only the changed region and avoid rewriting immutable geometry.

**Persistent path:** when `ARB_buffer_storage` / OpenGL 4.4 is available, use a persistently mapped ring buffer. Divide it into segments with explicit ownership. A segment may not be overwritten until its fence signals completion.

### 6.2 Ring-buffer rules

- Use 2–3 segments initially; increase only from measured GPU-lag evidence.
- Insert a fence after the final GPU use of a segment.
- Before reusing a segment, poll its fence without an unbounded wait.
- If the segment is still in use, choose another free segment, defer optional uploads, or use a bounded growth policy. Do not stall the whole frame waiting for a fence.
- For non-coherent mappings, flush the exact written range before GPU use.
- For coherent mappings, still maintain strict segment ownership and fence rules.
- Align ranges to the queried implementation requirements where relevant.
- Record dropped/deferred upload bytes and fence pressure in profiling output.

Persistent mapping is an optimization tier, not a prerequisite for correctness.

### 6.3 Geometry and instance data

- Keep static unit geometry immutable and upload it once.
- Use `glDrawElementsInstanced` for the Stage 1 debug cubes.
- On the baseline path, per-instance records may be fetched from a texture buffer using `gl_InstanceID`; on GL 3.3+ use instanced attributes where it is simpler or faster.
- Do not require base-instance draws for the first implementation.
- Pack instance records explicitly and document byte offsets, alignment and shader interpretation.
- Avoid Java object allocation per instance per frame; write into reusable direct buffers or mapped segments.

Suggested Stage 1 instance record: two `vec4` values (camera-relative position + scale; RGBA color), 32 bytes per cube. Change only if a measured need justifies a larger format.

### 6.4 Upload batching

- Coalesce adjacent voxel updates into bounded upload batches.
- Use `glTexSubImage3D` for changed voxel regions; avoid full texture replacement for one block change.
- Keep upload sizes and per-frame upload time budgeted.
- If a chunk snapshot is not ready, keep the prior valid voxel data or mark the region unknown; never stall the render thread waiting on a worker.

---

## 7. CPU world-data ingestion

### 7.1 Thread ownership

Minecraft world/chunk objects are treated as client-thread-owned. Worker threads must not walk live `ClientWorld`, `WorldChunk`, block entities or mutable block states.

The safe data flow is:

```text
Client thread
  ├─ observe chunk load / unload / block-state update
  ├─ capture a bounded immutable snapshot or compact update record
  └─ enqueue work with world-generation + chunk revision IDs
       ↓
Worker thread(s)
  ├─ build emitter arrays / voxel payloads from immutable snapshots
  ├─ reject stale generations and superseded chunk revisions
  └─ publish completed CPU-side result
       ↓
Render thread
  ├─ drain a bounded number/byte budget of completed results
  ├─ coalesce updates
  └─ upload to GPU resources
```

Use a small bounded worker pool. Do not create a thread per chunk. Jobs must be cancellable or rejectable by world-generation and revision IDs.

### 7.2 Chunk and block updates

Use `ClientChunkEvents.CHUNK_LOAD` and `CHUNK_UNLOAD` for chunk lifecycle. For individual block changes, use a narrowly scoped, version-verified client-side hook (or an available Fabric event with the exact required coverage). Do not assume Fabric provides a universal block-change event if it does not.

- On chunk load, queue section ingestion; do not scan the chunk from the render callback.
- On chunk unload, invalidate the chunk cache and clear its voxels/emitters from the active region.
- On block update, update the affected cache entry or mark only its section/chunk dirty for a bounded rescan.
- Avoid repeatedly scanning every section when only one block changed.
- Do not let a long initial chunk scan monopolize the client tick. Spread snapshot/processing work across bounded jobs.
- If data access requires the client thread, copy the necessary compact data there first, then process the immutable copy off-thread.

### 7.3 World-generation safety

Maintain a monotonically increasing world-generation token. Increment it on disconnect, dimension/world replacement and full cache reset. Each job carries the token and a per-chunk revision. Results from stale generations or old revisions are discarded before upload.

---

## 8. Stage 1 — Core renderer and debug geometry

### Goal

Prove that the mod can initialize safely, select a capability path, render a known quantity of geometry in one instanced draw, and leave Minecraft's renderer untouched afterward.

### Components

- `GLCapabilitiesProfile`
- `ShaderLoader` / `ShaderProgram`
- `GLResourceTracker`
- `ScopedGLState`
- `StreamingBuffer` and optional `PersistentRingBuffer`
- `WorldPassCoordinator`
- `DebugCubePass`
- F8 debug toggle

### Debug pass

- Draw 1,000 cubes using one `glDrawElementsInstanced` call.
- Use a single immutable cube mesh.
- Use camera-relative positions and packed instance data.
- Use depth testing so cubes are properly occluded by the world.
- Use a predictable debug color palette; no lighting or voxel logic yet.
- Render at `WorldRenderEvents.LAST` initially.
- The pass must be disabled by default or behind the F8 toggle.

### Acceptance gate

1. Starts and exits without GL errors on the baseline path.
2. F8 enables/disables the debug pass without requiring a world reload.
3. 1,000 cubes are issued in one instanced draw call.
4. No HUD, hand, Fabulous-mode or subsequent-frame state corruption.
5. Window resize, world join/leave and dimension switch do not leak resources.
6. Missing optional extensions select a valid fallback rather than crashing.
7. A failed shader compilation reports a useful log and disables the pass safely.

---

## 9. Stage 2 — Screen-space volumetric scattering

### Goal

Add a low-cost lighting/scattering effect that works without shadow maps and can be disabled or reduced on slower GPUs.

### 9.1 Correct model

Do not model the entire effect as a set of camera-facing cones. Cones may be useful debug visualizations or optional localized beam geometry, but they do not provide general scene occlusion or depth-aware volumetric scattering.

Use a low-resolution screen-space pass driven by:

- a validated scene depth input
- camera matrices and position
- a bounded list of nearby light emitters
- a simple participating-media approximation (scattering, extinction and phase term)

### 9.2 Light emitter cache

`LightEmitterIndex` stores only relevant active emitters within a configured influence distance.

Each emitter record should contain at minimum:

- integer world/block position or precise CPU world position
- emission color and intensity
- influence radius
- emitter type/flags
- chunk key and revision for invalidation

Rules:

- Derive vanilla emitter candidates from block-state luminance or an explicit configured allow-list.
- Use chunk load/unload and block-update hooks; never search the entire world per frame.
- Use a spatial hash or chunk-section buckets for nearby-emitter queries.
- Cull by distance and camera frustum before upload.
- Cap active emitters and per-tile/per-pixel work. When over budget, keep the strongest/nearest candidates deterministically.
- Keep a separate source for directional sunlight/moonlight if supported; do not pretend a point-emitter cache represents the sun.

A chunk scan should first inspect section palette/state information to skip sections that cannot contain emitters, then enumerate only relevant sections. Snapshot data safely on the client thread and process compact copies on workers.

### 9.3 Screen-space pass

Initial quality target:

- half width and half height (one quarter of full-resolution pixels)
- depth-aware ray samples with a fixed, bounded sample count
- conservative local light cap per screen tile
- low-resolution `RGBA16F` target when supported and complete; otherwise choose a tested lower-precision format
- depth-aware bilateral upsample and composite

For each low-resolution pixel:

1. Read scene depth and reconstruct view/world position.
2. Determine the visible segment between camera and surface (or the bounded segment used by the selected scattering model).
3. Evaluate a small number of light contributions using radius/attenuation and a phase approximation.
4. Sample depth along the ray to estimate screen-space occlusion.
5. Accumulate scattering and write the low-resolution result.

Start with a small fixed sample count (for example 8) and a conservative light cap. Increase only after benchmark data supports it. A higher sample count is not automatically better on an integrated GPU.

### 9.4 Upsampling and compositing

- Use depth-aware bilateral upsampling to reduce halo leakage across silhouettes.
- Perform lighting math in a documented linear color space.
- Respect the source target's color format and sRGB behavior.
- Avoid clamping intermediate scattering prematurely when a floating-point target is available.
- Composite once; avoid multiple full-screen copies if a single pass can combine them safely.

### 9.5 Temporal stability (later Stage 2 task)

Temporal accumulation is not enabled until reprojection and rejection are implemented. Keep previous-frame matrices and history buffers; reject history after disocclusion, camera cuts, teleports, dimension changes, framebuffer changes or invalid depth. Clamp history to a local neighborhood to control ghosting.

### Limitations

Screen-space visibility cannot see all off-screen or hidden occluders. Glass transmission is not physically correct in this stage. Document these limitations in the config/help text.

### Acceptance gate

- No world scan in the render callback.
- Emitter cache correctly handles chunk load, unload and block changes.
- No invalid depth sampling on supported vanilla/Fabulous configurations.
- Feature gracefully disables when a valid depth source cannot be acquired.
- Quality can be reduced to a lower resolution/sample count/light cap.
- Performance and image-quality results are recorded in `PERFORMANCE.md`.

---

## 10. Stage 3 — Voxel grid and DDA lighting

### Goal

Introduce a camera-centered block voxel cache and a GPU ray traversal path for emissive visibility and selected colored-material effects.

### 10.1 Initial grid

Start with a **128 × 128 × 128** camera-centered grid at one voxel per block. A packed `R32UI` 3D texture occupies 8 MiB before auxiliary resources. This covers 64 blocks in each direction from the center on each axis; it is not a complete view of the loaded Minecraft world.

Use chunk-aligned origin movement and toroidal indexing. When the camera crosses a chunk boundary, update only the newly exposed slabs/chunks instead of shifting/rebuilding the entire texture. On teleports or dimension changes, invalidate the clipmap and rebuild incrementally.

Initial configurable alternatives (such as 64³ for low-memory mode) may be introduced only after the 128³ correctness path works.

### 10.2 Packed voxel format

Use one explicitly documented 32-bit integer per voxel initially:

| Bits | Meaning |
|---|---|
| 0–15 | Material ID; `0` means empty |
| 16–23 | Flags: occupied, opaque, cutout, transparent, emissive and reserved bits |
| 24–31 | Auxiliary byte for a small material/light parameter; document exact semantics before use |

Keep material properties in a separate material table, not duplicated in every voxel. A material entry can contain base/albedo color, transmission tint, opacity, emissive color/intensity and feature flags. Use a texture buffer on the baseline path; use an SSBO only on the compute-capable path.

Never change the bit layout without updating `MEMORY.md`, `DECISIONS.md`, the CPU pack/unpack tests and all shader readers.

### 10.3 Coarse occupancy acceleration

Add a coarse occupancy grid aligned to Minecraft's 16³ chunk sections. For a 128³ clipmap this is initially 8³ coarse cells.

Traversal first steps through the coarse grid. Empty coarse cells are skipped. Only occupied coarse cells are traversed at voxel resolution. This two-level approach reduces work in sparse scenes and is more useful than blindly increasing a fixed fine-step count.

The occupancy value must be updated with the voxel data and must never mark a chunk empty while its voxel upload is pending. Use a conservative occupied state until the fine data is ready.

### 10.4 DDA traversal

Implement and test a numerically robust 3D DDA traversal:

- handle zero direction components without division-by-zero/NaN behavior
- handle rays starting on cell boundaries consistently
- handle negative directions and negative world coordinates
- use a fixed maximum ray distance and explicit step budget
- stop at the clipmap boundary
- use deterministic tie-breaking for equal `tMax` values
- avoid unbounded loops
- support a coarse-cell skip followed by fine-cell traversal

The initial quality target is bounded traversal with a conservative maximum step count. Do not blindly promise that 24–48 fine steps find all hits across a 128³ volume. Measure miss rates and choose the budget based on ray length and occupancy. A hierarchical traversal should do the work, not an arbitrary low step cap.

### 10.5 GPU execution paths

**Compatibility path:** full-screen fragment shader using GLSL 1.50, integer 3D texture reads and texture-buffer material lookup. Output to a mod-owned target. This is mandatory for the baseline.

**Compute path:** enable only when compute shader, image load/store and required formats are all supported. Dispatch 8×8 (or benchmarked) workgroups into a mod-owned lighting image. SSBOs may be used for compact work queues and material data.

Both paths must have equivalent feature semantics and documented quality differences. The compute path is an optimization, not a different visual feature set.

### 10.6 Material traversal

Implement in this order:

1. Empty/solid occupancy and opaque hit testing.
2. Emissive materials and direct colored contribution.
3. Cutout/material exceptions where the chosen voxel representation can express them.
4. Limited transparent crossings, multiplying per-channel transmittance and limiting the number of interfaces.
5. Optional single-bounce diffuse contribution as a separate quality tier.

Do not claim realistic refraction from a simple transmittance multiplier. Do not enable one-bounce GI by default until its extra rays, noise, temporal stability and frame cost have been measured.

### 10.7 Temporal reuse

Use ping-pong history targets only after motion reprojection is implemented. Reproject with previous view-projection state, reject disoccluded/depth-inconsistent samples, clamp history and reset after camera cuts, dimension/world changes, grid-origin jumps or major configuration changes.

Temporal accumulation is not permission to leave stale light leaking indefinitely.

### Acceptance gate

- CPU pack/unpack tests match the shader layout.
- DDA tests cover all octants, negative coordinates, axis-aligned rays and boundary cases.
- Chunk load/unload, block changes, camera movement and teleports keep the grid coherent.
- No worker thread accesses live Minecraft world objects.
- Fragment fallback works on the baseline context.
- Compute path is selected only with every required capability.
- Voxel upload and ray-step budgets are measurable and bounded.

---

## 11. Sodium and Iris compatibility policy

### Vanilla

Vanilla is the required reference renderer. All core acceptance gates must pass without Sodium or Iris.

### Sodium

Do not hard-link to Sodium internals. Start by using Fabric world-render events and the public target/context information available in the target version. Test the exact supported Sodium version. If framebuffer or state assumptions are invalidated, disable the affected pass and document the version-specific limitation.

### Iris

Do not blindly switch to or bind an assumed Iris framebuffer. Do not infer that a pass is shader-pack compatible just because `IrisApi` can report whether a pack is active.

- Keep Iris integration in an optional compatibility layer with no mandatory class-loading dependency.
- When Iris is loaded and a shader pack is actively in use, default to disabling custom post-processing unless a tested integration path exists for that exact Iris version and pass.
- Provide a clear log/config status explaining why the effect is paused.
- Resume only after the normal compatibility checks pass.

### Compatibility matrix

The exact Minecraft, Fabric Loader, Fabric API, Sodium, Iris, GPU and driver versions must be recorded in `COMPATIBILITY.md`. “Works with Sodium/Iris” is not an acceptable claim without a tested matrix entry.

---

## 12. Configuration and failure behavior

Provide settings only when the underlying feature exists. Avoid exposing dozens of speculative controls.

Suggested settings:

- master enable
- debug geometry toggle
- volumetric enable and quality preset
- maximum active emitters
- voxel lighting enable and quality preset
- maximum ray distance / step budget (advanced)
- temporal accumulation toggle (only after implemented)
- compatibility override only when a tested override path exists

Invalid setting values are clamped or rejected. Resource allocation failure, shader compilation failure, incomplete framebuffer, unsupported format or unsafe compatibility state disables only the affected pass. Vanilla rendering continues.

---

## 13. Logging, diagnostics and profiling

- Use `KHR_debug` / supported debug output when available in development builds.
- Label GL objects and bracket passes with debug groups where supported.
- Keep shader compiler logs and framebuffer validation reasons.
- Do not log per-pixel, per-voxel or per-frame spam.
- Expose a small debug overlay with selected capability tier, active pass states, current resolution scale, active emitter count, voxel origin and queue/upload pressure.
- Collect CPU timings with a monotonic timer.
- Use GPU timer queries only if supported; poll results in later frames and never block on the current frame's result.
- Report average, p50, p95, p99 and maximum frame/pass time. Record test settings and scene conditions.

---

## 14. Build, dependency and licensing rules

- Target Minecraft 1.20.1 and Java 17.
- Use Fabric Loom and the matching Fabric API version pinned in Gradle properties/build files.
- Reuse Minecraft's LWJGL bindings. Do not bundle a second LWJGL.
- Avoid new dependencies unless they solve a demonstrated problem.
- Keep shader resources inside the mod and version them with the Java code that consumes them.
- Use MIT licensing consistently. Do not copy code/assets from incompatible licenses; record third-party asset/license provenance.
- CI must run formatting/lint checks selected by the project, unit tests for CPU algorithms, resource/shader packaging checks and a successful Gradle build.

---

## 15. Definition of done

A task is done only when:

1. The code follows package and thread-ownership boundaries.
2. The baseline path still works, or the task clearly states why it is not yet in scope.
3. Relevant fallback and failure paths are tested.
4. No GL state/resource leak is known.
5. Tests and build pass.
6. Performance impact is measured when the task affects the frame path.
7. `ROADMAP.md` and `MEMORY.md` are updated.
8. A meaningful design decision is recorded in `DECISIONS.md`.
9. Compatibility claims are updated only for configurations actually tested.

## 16. Reference documentation

- [Fabric API 0.80.0+1.20 `WorldRenderEvents` Javadoc](https://maven.fabricmc.net/docs/fabric-api-0.80.0+1.20/net/fabricmc/fabric/api/client/rendering/v1/WorldRenderEvents.html) — event ordering and the `AFTER_TRANSLUCENT`, `LAST` and `END` lifecycle contracts.
- [Iris `IrisApi` source](https://github.com/IrisShaders/Iris/blob/26.1/common/src/api/java/net/irisshaders/iris/api/v0/IrisApi.java) — optional shader-pack state detection; detection alone does not establish framebuffer compatibility.
- [GLFW FAQ](https://www.glfw.org/faq.html) — context/profile creation and framebuffer-pixel-size considerations. This project deliberately reuses Minecraft's context rather than creating one.

Always verify version-specific API behavior against the exact Fabric API / Iris version pinned by the build. These links are reference points, not permission to target a different Minecraft version.
