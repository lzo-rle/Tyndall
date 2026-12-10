# AI Implementation Prompt — Stage 3: Voxel Grid and DDA Lighting

Do not begin until the required Stage 2 data and render lifecycle are stable. Read `AI_RULES.md`, `ARCHITECTURE.md`, `MEMORY.md`, `ROADMAP.md`, and the Stage 3 tests.

## Goal

Implement a camera-centered 128³, one-voxel-per-block clipmap, a compact material table, coarse chunk occupancy, and a tested hierarchical 3D DDA path. The mandatory GPU path is a GLSL 1.50 fragment shader; compute is optional.

## Work order

1. Define the 32-bit voxel word exactly: material ID bits 0–15, flags bits 16–23, auxiliary bits 24–31. Material ID 0 is empty. Document every flag and auxiliary value before use.
2. Implement CPU pack/unpack and tests before writing shader readers.
3. Implement a CPU reference DDA covering all octants, negative coordinates, axis-aligned rays, zero components and cell-boundary starts.
4. Implement a chunk-aligned toroidal clipmap and 8³ coarse occupancy grid aligned to 16³ chunk sections.
5. Add immutable chunk snapshots, bounded ingestion, revision/generation checks, partial updates and chunk unload clearing.
6. Implement coarse empty-space skipping, then fine voxel traversal. Enforce a measured step/distance budget; do not assume 24–48 steps cover a 128³ grid.
7. Implement a GLSL 1.50 fragment fallback using integer 3D texture reads and baseline material lookup.
8. Add emissive contribution first. Add bounded colored transmission only after opaque traversal works.
9. Add a compute variant only when compute shader, image load/store and the required image formats are available.
10. Add temporal reuse only with motion reprojection, rejection, clamping and correct reset conditions.
11. Evaluate one-bounce GI separately; keep it optional until noise and cost are measured.

## Constraints

- No CPU reads of live world/chunk objects on workers.
- No full texture upload for a single block update.
- No unbounded DDA loop.
- No compute requirement for startup or baseline functionality.
- No GPU-to-CPU image readback.
- Do not claim full model/entity/fluid coverage unless it is actually voxelized and tested.

## Acceptance and documentation

Pass CPU/GPU fixture comparisons, chunk lifecycle tests, teleport tests and fragment fallback tests. Measure memory, upload pressure, step counts and frame/pass time. Update all relevant repository documentation. Do not move on to release optimization until the Stage 3 gate passes.
