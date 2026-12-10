# Rules for AI Coding Agents

These rules are mandatory. Read this file, `ARCHITECTURE.md`, `ROADMAP.md` and `MEMORY.md` before editing code.

## 1. Work in stages

- Implement only the current roadmap stage.
- Do not start Stage 2 before Stage 1 passes its acceptance gate.
- Do not start Stage 3 before Stage 2's required data/render lifecycle is stable.
- If a prerequisite is missing, implement the prerequisite or report the blocker. Do not work around it with speculative architecture.

## 2. Create and maintain separate project files

The repository must contain and keep current:

- `ARCHITECTURE.md` — stable technical architecture and subsystem contracts.
- `ROADMAP.md` — ordered tasks and acceptance gates.
- `MEMORY.md` — compact, factual, current project state and locked constraints.
- `AI_RULES.md` — these implementation rules.
- `DECISIONS.md` — append-only architecture decision records.
- `PERFORMANCE.md` — benchmark methods and measured results.
- `COMPATIBILITY.md` — exact tested mod/game/driver matrix.
- `TESTING.md` — test plan and results.

Create stage-specific prompt or implementation notes under `prompts/` when a task is large enough to benefit from a dedicated specification. Never collapse all documentation into one generated file or put the whole renderer inside the client initializer.

After each task, update the applicable files in the same change. Do not claim tests or compatibility checks were run when they were not.

## 3. Plan before editing

For any task spanning multiple classes or subsystems:

1. State the intended behavior and files to change.
2. Identify thread ownership and render lifecycle implications.
3. Identify baseline and accelerated capability paths.
4. Identify failure/fallback behavior.
5. Implement the smallest coherent change.
6. Run the relevant tests/build and report exact results.

Do not ask for approval for ordinary implementation details that are already specified in the architecture. Do ask only when a genuinely user-owned decision is required, such as final project naming or a major scope change.

## 4. Keep code maintainable and small

- Prefer direct, clear Java over unnecessary frameworks, registries or abstraction layers.
- Do not create one class per trivial method.
- Do not place shaders, world scanning, buffer management or rendering logic inside `ClientEntrypoint`.
- Keep methods narrow and data ownership explicit.
- Avoid per-frame allocations and avoid capturing large Minecraft objects in asynchronous jobs.
- Reuse Minecraft's LWJGL and existing Fabric APIs; do not shade another GL binding.
- Do not add dependencies without explaining the specific need and cost.

## 5. OpenGL requirements

- Never create/recreate the Minecraft window or GL context.
- Probe the actual context once after it is current.
- The OpenGL 3.2-compatible path is mandatory.
- Every optional GL feature must have a capability check and a tested fallback or a safe disable policy.
- Do not require compute, SSBOs, base-instance drawing or persistent mapping for startup.
- Keep GL calls on the render thread.
- Do not call blocking GPU readback APIs.
- Do not wait unboundedly for fences.
- Use scoped pass-level state management; do not query every GL state for every draw.
- Always validate framebuffer completeness and resource dimensions before use.
- Restore all states the pass changes, even on exceptions or early returns.
- Do not assume framebuffer IDs/attachments are stable across vanilla, Fabulous, Sodium or Iris.

## 6. World and threading requirements

- Never scan the world in a render callback.
- Never access mutable world/chunk/block objects from worker threads.
- Snapshot compact immutable data on the client thread, process it off-thread, upload on the render thread.
- Use bounded queues and a bounded worker pool.
- Tag work with a world generation and chunk revision; reject stale results.
- Coalesce updates and enforce per-frame upload budgets.
- Handle chunk unload, world unload, dimension changes and teleports explicitly.

## 7. Shader and data-layout requirements

- Keep GLSL variants aligned with the capability tier they target.
- Log shader compile/link failures with the shader path and full info log.
- Add CPU unit tests for packed data formats and DDA math.
- Keep CPU and GLSL constants/layouts synchronized.
- When changing a data layout, update `MEMORY.md`, `DECISIONS.md`, tests and all shader readers in the same task.
- Never invent a maximum DDA step count as a correctness guarantee. Test ray lengths and miss behavior.

## 8. Compatibility discipline

- Vanilla is the baseline and must remain functional.
- Optional mod detection must not eagerly load absent-mod classes.
- Do not hard-link Sodium or Iris into core classes.
- When a shader pack is active, disable unsupported post-processing instead of binding unknown framebuffers.
- Record only combinations actually tested in `COMPATIBILITY.md`.

## 9. Performance discipline

- Measure before optimizing.
- Track p50, p95, p99 and maximum frame/pass time, not average FPS alone.
- Measure CPU submission and GPU work separately when possible.
- GPU timer results must be polled asynchronously; never block the current frame for a query result.
- Record scene, resolution, render distance, GPU, driver, capability tier, settings and sample count.
- Do not accept a complexity increase for an unmeasured or negligible gain.

## 10. Response format after each coding task

Report:

- **Implemented:** concrete classes/behavior changed.
- **Files:** files created/modified.
- **Verification:** commands/tests actually run and whether they passed.
- **Performance:** measurements or explicitly “not measured”.
- **Compatibility:** exact configurations tested or “not tested”.
- **Docs:** which of `ROADMAP.md`, `MEMORY.md`, `DECISIONS.md`, `PERFORMANCE.md` and `COMPATIBILITY.md` were updated.
- **Next task:** one task from the current roadmap, not an invented new phase.

Never fabricate output, benchmark numbers, build status, test coverage or compatibility claims.
