# Architecture Decision Records

Record important decisions here. Add new entries at the bottom; do not silently rewrite an old decision. If a decision changes, append a superseding record and explain the migration.

## ADR-001 — Reuse Minecraft's OpenGL context

**Status:** Accepted  
**Decision:** Reuse the context Minecraft created. Do not create a second context, alter GLFW hints, or recreate the game window.  
**Reason:** A second context complicates resource sharing and lifecycle management and risks breaking the game's renderer.  
**Consequences:** Capability detection happens after Minecraft initializes GL; all resource work follows Minecraft's render-thread lifecycle.

## ADR-002 — OpenGL 3.2-compatible baseline with optional fast paths

**Status:** Accepted  
**Decision:** Keep a 3.2 core-compatible baseline and add independently gated 3.3, 4.2, 4.3 and 4.4 paths.  
**Reason:** Compute shaders and persistent mapping are not universal and must not become requirements for older hardware.  
**Consequences:** Fragment-shader DDA and orphaning uploads are mandatory; compute and persistent mapping are optional.

## ADR-003 — Use `WorldRenderEvents.LAST` for the initial full-scene pass

**Status:** Accepted  
**Decision:** Start the post-process at `LAST`; reserve `AFTER_TRANSLUCENT` for deliberate pre-composition effects.  
**Reason:** In Fabric API 1.20.1, `AFTER_TRANSLUCENT` occurs before Fabulous translucency composition, whereas `LAST` runs after framebuffer writes are complete and before world-render teardown.  
**Consequences:** Scene color/depth still require active-target validation; the event name alone does not guarantee a sampleable depth attachment.

## ADR-004 — Use pass-level state isolation

**Status:** Accepted  
**Decision:** Capture/restore only the GL state changed by a pass; explicitly establish the state the pass needs.  
**Reason:** Full-state querying/restoring on every draw adds driver traffic and can still miss state.  
**Consequences:** Every pass must document its state contract and restore state on all exit paths.

## ADR-005 — Snapshot world data before worker processing

**Status:** Accepted  
**Decision:** Client thread captures immutable data; worker threads process the copy; render thread uploads it.  
**Reason:** Live world/chunk objects are mutable and are not safe to traverse from arbitrary workers.  
**Consequences:** Bounded snapshot queues, world-generation tokens and per-chunk revisions are required.

## ADR-006 — Screen-space volumetrics before cone-volume rendering

**Status:** Accepted  
**Decision:** The first volumetric effect uses low-resolution, depth-aware screen-space scattering. Cone geometry is optional debug/beam geometry, not the core lighting model.  
**Reason:** A set of cones alone does not provide general scene-depth occlusion or robust screen-space integration.  
**Consequences:** The effect has known off-screen/hidden-occluder limitations; scene depth must be validated.

## ADR-007 — Hierarchical voxel traversal

**Status:** Accepted  
**Decision:** Use coarse chunk occupancy to skip empty regions before fine voxel DDA.  
**Reason:** A fixed low fine-step cap can miss geometry in a 128³ grid; empty-space skipping improves sparse-scene traversal.  
**Consequences:** Coarse and fine occupancy must be updated consistently, and ray budgets require correctness tests.

## ADR-008 — Iris shader packs default to safe pause

**Status:** Accepted  
**Decision:** Pause custom post-processing while an Iris shader pack is active unless a specific integration path is tested. Never bind an assumed Iris framebuffer.  
**Reason:** Different render pipelines own their framebuffers and state; detection does not establish compatibility.  
**Consequences:** Iris support is optional, version-specific and separately tested.

## ADR-009 — Placeholder mod identity until a name is chosen

**Status:** Accepted (temporary)  
**Context:** The project has no approved public name, Maven group or package owner, but the build needs concrete identifiers.  
**Decision:** Use the placeholder mod id `voxelrender`, Maven group `com.example.voxelrender` and package `com.example.voxelrender` until the owner picks a name.  
**Alternatives:** Inventing a plausible project name; leaving the build broken.  
**Reason:** A clearly marked placeholder keeps the build working without claiming an owner.  
**Consequences:** A rename touches `fabric.mod.json`, `gradle.properties`, the package tree and the asset path `assets/voxelrender/`. Treat it as one mechanical change.

## ADR-010 — Stage 1 uses only the texture-buffer instance path

**Status:** Accepted  
**Context:** Stage 1 needs one instanced draw of 1,000 cubes that works on the 3.2 baseline.  
**Decision:** Fetch per-instance records from a `GL_RGBA32F` texture buffer indexed by `gl_InstanceID`. Do not add an instanced-attribute variant or a persistent ring buffer in this stage.  
**Alternatives:** Instanced vertex attributes (3.3+), persistent mapped ring upload with fences.  
**Reason:** One path covers every supported context, so there is one thing to test. The optional paths add risk without a measured gain at 32 KB per frame.  
**Consequences:** Uploads use orphaning plus `glBufferSubData`. The optional persistent-mapping tier stays a future task with its own acceptance test.

## ADR-011 — Take the view rotation from the LAST matrix stack

**Status:** Accepted  
**Context:** The pass needs a world-to-view rotation for camera-relative positions. Rebuilding it from camera yaw/pitch or the camera quaternion requires assuming an unverified sign convention.  
**Decision:** Copy the matrix stack at `WorldRenderEvents.LAST`, set its translation to zero, and multiply it with `WorldRenderContext.projectionMatrix()`.  
**Alternatives:** `new Matrix4f().rotation(camera.getRotation().conjugate())`; deriving rotation from yaw and pitch.  
**Reason:** Using the matrix Minecraft already rendered the world with avoids a convention guess and aligns the cubes with the rendered scene, including view bobbing.  
**Consequences:** This assumes the stack at LAST is the world model-view matrix. If a renderer or mod changes that, the debug pass must read a different source. Verify under vanilla, Fabulous, Sodium and Iris.

## ADR-012 — Restore cached GL state through `RenderSystem`

**Status:** Accepted  
**Context:** `GlStateManager` caches blend, depth-test, depth-mask, depth function and cull state; a raw `glEnable`/`glDisable` restore would leave that cache stale. It does not cache the program, VAO or array-buffer bindings.  
**Decision:** Restore the cached states with `RenderSystem` calls (guided by `glIsEnabled`/`glGet*` snapshots) and restore program, VAO and array-buffer bindings with direct GL calls.  
**Alternatives:** Raw GL restore for everything; full-state snapshot per draw.  
**Reason:** This keeps Minecraft's cache consistent without polling every state on every draw.  
**Consequences:** Any new pass must classify each state it changes as cached or uncached before restoring it.

## ADR-013 — Bind shader attribute indices before linking

**Status:** Accepted  
**Context:** GLSL 1.50 does not allow `layout(location = ...)` on vertex inputs. Without a binding, the linker may assign `aPosition` and `aNormal` to any index, so the fixed vertex-attribute setup could read the wrong data.  
**Decision:** `ShaderProgram.compile` takes the attribute names in order and calls `glBindAttribLocation` for indices 0, 1, ... before linking.  
**Alternatives:** Query locations with `glGetAttribLocation` after linking and build the VAO from the results.  
**Reason:** Binding before link keeps the vertex layout fixed and visible at the draw site.  
**Consequences:** The attribute order in the shader source and the VAO setup must stay in the same order. A shader with different inputs needs its own binding list.

## Future decision template

### ADR-NNN — Short title

**Status:** Proposed / Accepted / Superseded  
**Context:** What problem needs a decision?  
**Decision:** What was selected?  
**Alternatives:** What else was considered?  
**Reason:** Why is this the best trade-off?  
**Consequences:** What changes in implementation, testing or compatibility?
