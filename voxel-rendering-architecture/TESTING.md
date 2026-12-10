# Testing Plan

## 1. Build and CPU tests

- [ ] Gradle build succeeds on the pinned JDK 17 toolchain.
- [ ] Shader resources are included in the built JAR.
- [ ] CPU tests validate instance packing and offsets.
- [ ] CPU tests validate voxel pack/unpack and material-ID boundaries.
- [ ] CPU DDA tests cover all octants, zero direction components, axis-aligned rays, negative coordinates, cell-boundary starts and clipmap exits.
- [ ] Chunk/revision generation tests reject stale asynchronous results.
- [ ] Queue tests validate bounded capacity and cancellation behavior.

## 2. Stage 1 rendering tests

- [ ] Client loads with no crash on a supported baseline context.
- [ ] Capability summary reports the actual selected path.
- [ ] Debug pass is off by default and toggles with F8.
- [ ] Exactly 1,000 cubes are submitted in one instanced draw call.
- [ ] World geometry correctly occludes debug cubes.
- [ ] HUD and hand render correctly after the pass.
- [ ] No leaked GL state after the pass.
- [ ] Shader compile/link failure disables the pass cleanly.
- [ ] Repeated resize does not leak FBOs/textures/buffers.
- [ ] Join/leave/dimension changes and client shutdown release resources.

## 3. Stage 2 world-cache tests

- [ ] Emitter appears after a relevant chunk loads.
- [ ] Emitter disappears after its chunk unloads.
- [ ] Block placement/removal or state change updates the cache.
- [ ] Reconnect/dimension switch invalidates old emitters.
- [ ] Worker results from old world generations are discarded.
- [ ] No per-frame chunk/block scan occurs.
- [ ] Active-light cap is deterministic and bounded.

## 4. Stage 2 render tests

- [ ] Normal vanilla target acquisition works.
- [ ] Fabulous target acquisition/compositing is tested independently.
- [ ] Depth reconstruction matches a known debug scene.
- [ ] Occluders suppress the expected screen-space contribution.
- [ ] Bilateral upsample does not cause severe silhouette bleeding.
- [ ] Missing/invalid depth disables the effect safely.
- [ ] Resize and resolution-scale changes recreate history/targets correctly.
- [ ] Iris active-pack policy pauses the pass unless an integration test says otherwise.

## 5. Stage 3 voxel tests

- [ ] Chunk-aligned clipmap origin mapping is correct for positive and negative coordinates.
- [ ] Toroidal wrap does not show stale voxels.
- [ ] Newly exposed slabs are populated after camera movement.
- [ ] Chunk unload clears voxel and occupancy data.
- [ ] Single-block edits update the expected cell and coarse occupancy.
- [ ] Unknown/pending regions are handled conservatively.
- [ ] GPU DDA results match CPU reference fixtures within documented precision.
- [ ] Transparent crossings are bounded and apply per-channel transmittance correctly.
- [ ] Fragment fallback works without compute support.
- [ ] Compute path is not selected if any required capability is absent.
- [ ] Temporal history resets on teleport, dimension change and camera cut.

## 6. Stability and performance tests

- [ ] Long session with frequent chunk load/unload.
- [ ] Rapid dimension switching and reconnecting.
- [ ] Teleport across large distances.
- [ ] Repeated window resize/minimize/restore.
- [ ] High emitter density and dense voxel scenes.
- [ ] Low-end quality settings and resource-allocation failure path.
- [ ] p50/p95/p99/max timing and upload/queue pressure recorded.
- [ ] No unbounded fence waits or synchronous GPU readback.

Record exact runtime versions and results in `COMPATIBILITY.md` and `PERFORMANCE.md`.
