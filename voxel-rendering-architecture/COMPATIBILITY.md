# Compatibility Matrix

Only record combinations that were actually run. A successful Gradle build is not a runtime compatibility test.

## Support policy

- **Required reference:** Minecraft 1.20.1 + Fabric, vanilla renderer, no shader pack.
- **Optional target:** Sodium, tested by exact version.
- **Optional target:** Iris with no active shader pack; active shader-pack support is disabled by default until specifically integrated and tested.
- **Graphics baseline:** OpenGL 3.2 core-compatible implementation.
- **Fast paths:** capability-gated 3.3 / 4.2 / 4.3 / 4.4 features.

## Build matrix (pinned versions)

Recorded 2026-12-10. These are the exact versions the build resolves; they are not a runtime result.

| Component | Version |
|---|---|
| Minecraft | 1.20.1 |
| Fabric Loader | 0.15.11 |
| Fabric API | 0.92.2+1.20.1 |
| Yarn mappings | 1.20.1+build.10 (v2) |
| Fabric Loom | 1.6.12 |
| Gradle | 8.8 |
| Java | Temurin 17.0.21.1 (release 17) |
| Mod version | 0.1.0-stage1 |
| Shader target | GLSL 1.50 (`#version 150`) |

## Runtime matrix

| Minecraft | Loader | Fabric API | Renderer/mods | GPU | Driver / GL | Capability tier | Result | Notes |
|---|---|---|---|---|---|---|---|---|
| 1.20.1 | 0.15.11 | 0.92.2+1.20.1 | Vanilla, normal | — | — | — | Not tested | Build only; no client was launched. |
| 1.20.1 | TBD | TBD | Vanilla | TBD | TBD | TBD | Not tested | Baseline target; fill after runtime verification. |
| 1.20.1 | TBD | TBD | Sodium | TBD | TBD | TBD | Not tested | Optional target. |
| 1.20.1 | TBD | TBD | Iris, pack disabled | TBD | TBD | TBD | Not tested | Optional target. |
| 1.20.1 | TBD | TBD | Iris, pack enabled | TBD | TBD | TBD | Not tested / disabled by policy | Do not enable custom post-process without a tested bridge. |

## Test statuses

- `Pass`: full listed test set passed.
- `Partial`: some features disabled or tests incomplete; explain precisely.
- `Fail`: reproducible issue exists; link issue/log.
- `Not tested`: no runtime claim may be made.

## Known policy limits

- Never state “works with all Sodium versions” or “Iris compatible” based on mod detection alone.
- If a renderer's framebuffer/depth source cannot be validated, disable only the affected post-process and leave vanilla rendering operational.
- Record Fabulous and normal rendering as separate test modes.
