# AI Implementation Prompt — Stage 1: Core OpenGL Engine

Read `AI_RULES.md`, `ARCHITECTURE.md`, `ROADMAP.md`, `MEMORY.md`, and `TESTING.md` before coding. Implement Stage 1 only.

## Goal

Create a safe, minimal OpenGL rendering foundation for Minecraft 1.20.1 Fabric and prove it by rendering 1,000 camera-relative debug cubes in one instanced draw call behind an F8 toggle.

## Required implementation

1. Inspect the existing project and confirm the exact Minecraft/Fabric/Loom/JDK versions. Do not replace working build configuration unnecessarily.
2. Add an immutable `GLCapabilitiesProfile`, initialized only after Minecraft's GL context is current on the render thread. Reuse the existing context; do not call GLFW context creation or hint APIs.
3. Implement baseline and optional capability reporting. Do not require compute, SSBOs, base-instance drawing or persistent mapping.
4. Implement shader loading/compile/link diagnostics and a resource owner/tracker.
5. Implement pass-level state isolation for the exact states the pass changes. Restore state on every exit path; avoid full-state polling per draw.
6. Implement baseline streaming with orphaning/subdata. Add persistent mapping only behind `ARB_buffer_storage`, with ring segments, fences and a non-blocking reuse policy.
7. Upload one immutable cube mesh. Implement an explicit 32-byte instance record containing position/scale and RGBA color.
8. Submit 1,000 instances through one `glDrawElementsInstanced` call. Use a baseline-compatible instance lookup path (such as a texture buffer indexed by `gl_InstanceID`) and a 3.3+ instanced-attribute path only where supported and verified.
9. Register the pass at `WorldRenderEvents.LAST` and add an F8 toggle, disabled by default.
10. Use camera-relative positions and depth testing. Do not add volumetric or voxel code.

## Constraints

- No hard Sodium/Iris dependency.
- No GL work from worker threads.
- No synchronous GPU-to-CPU readback.
- No per-frame allocations for instance records.
- No world scanning.
- Do not assume framebuffer IDs or GL state are stable across all modes.
- If the chosen scene target cannot be validated, fail closed and report why.

## Required verification

Run Gradle build and all available tests. Provide a runtime test checklist if you cannot run Minecraft. Do not claim the 1,000-cube draw test passed unless it was actually observed (for example with a debug counter or frame capture).

## Required documentation changes

Update `ROADMAP.md`, `MEMORY.md`, `DECISIONS.md` if a new decision was made, `PERFORMANCE.md` if measured, `COMPATIBILITY.md` only for configurations actually run, and `TESTING.md` with the real test result.

## Final report

List files changed, selected capability path, draw-call evidence, build/test output, known limitations and the single next roadmap task. Do not start Stage 2.
