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

## Future decision template

### ADR-NNN — Short title

**Status:** Proposed / Accepted / Superseded  
**Context:** What problem needs a decision?  
**Decision:** What was selected?  
**Alternatives:** What else was considered?  
**Reason:** Why is this the best trade-off?  
**Consequences:** What changes in implementation, testing or compatibility?
