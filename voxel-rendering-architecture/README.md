# Minecraft 1.20.1 — Custom OpenGL Volumetric & Voxel Renderer

A client-side Fabric rendering project exploring lightweight screen-space volumetric scattering and voxel-based lighting without requiring Sodium, Iris, a shader pack, or hardware ray-tracing support.

> **Project status:** Architecture and staged implementation plan. This repository is not considered implemented until the milestones in `ROADMAP.md` have passed their acceptance tests.

## Target

- Minecraft 1.20.1, Fabric Loader, Fabric API
- Java 17
- MIT license
- Reuse Minecraft's existing OpenGL context; do not create or replace the game window/context
- OpenGL 3.2 core-compatible baseline, with optional 3.3 / 4.2 / 4.3 / 4.4 fast paths
- Vanilla rendering is the baseline. Sodium compatibility is tested separately. Iris shader-pack rendering is opt-in and must not be assumed compatible.

## Documentation map

| File | Purpose |
|---|---|
| `ARCHITECTURE.md` | Technical design, render lifecycle, GPU data, capability tiers and subsystem contracts |
| `ROADMAP.md` | Ordered stages, tasks, acceptance gates and current implementation status |
| `MEMORY.md` | Compact source of truth for the coding agent between sessions |
| `AI_RULES.md` | Mandatory rules for AI-assisted implementation and repository hygiene |
| `DECISIONS.md` | Architecture decision records and reasons for important choices |
| `PERFORMANCE.md` | Benchmark methodology, budgets and regression reporting |
| `COMPATIBILITY.md` | Tested game, loader, GPU, driver and mod combinations |
| `TESTING.md` | Functional, rendering, lifecycle and regression test matrix |
| `prompts/` | Small, stage-specific implementation prompts; use only after the prior gate passes |

## Non-goals

- Replacing Minecraft's renderer or requiring a shader-pack loader
- Requiring OpenGL 4.3 compute shaders or 4.4 persistent mapping
- Hardware ray tracing, CUDA, Vulkan, or a native/JNI rendering layer
- Scanning the entire loaded world every frame
- Reading rendered pixels or textures synchronously back to the CPU
- Claiming complete physical accuracy for a screen-space effect or a block-grid approximation

## First implementation task

Read `AI_RULES.md`, `ARCHITECTURE.md`, `ROADMAP.md`, and `prompts/STAGE_1.md`. Implement Stage 1 only. Do not begin Stage 2 or Stage 3 until their dependencies and acceptance gates are satisfied.
