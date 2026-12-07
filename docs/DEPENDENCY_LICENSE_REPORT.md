# AIVO Initial Dependency and License Inventory

**Review date:** 2026-12-07  
**Scope:** Direct dependencies declared in the Phase 01 foundation.

| Area | Direct dependency | Version / source | License review status |
|---|---|---|---|
| Android | Android Gradle Plugin | 8.9.1 | Verify upstream license before release |
| Android | Kotlin Android / Compose plugins | 2.1.10 | Verify upstream license before release |
| Android | Compose BOM | 2025.02.00 | Verify resolved component licenses |
| Android | androidx.activity:activity-compose | 1.10.1 | Verify resolved component license |
| Android | androidx.compose.material3 / ui | BOM-managed | Verify resolved component licenses |
| Android tests | JUnit | 4.13.2 | EPL 1.0 / EPL 2.0; confirm resolved metadata |
| Backend | Node.js built-in modules | Node 22+ | Node.js license |
| Backend tests | Node test runner / fetch | Node 22+ built-ins | No third-party package dependency |
| Web | Browser platform APIs | Native browser | Browser/runtime terms |
| Windows | .NET 8 WPF SDK | Microsoft .NET SDK | MIT for .NET runtime/SDK components; verify exact runtime distribution |
| Windows | WPF framework | .NET 8 Windows Desktop | Microsoft .NET license terms |

## Verification status

- Backend and web currently declare no third-party npm runtime dependencies.
- Android dependencies are declared in Gradle; a full resolved dependency tree and transitive license inventory remain to be generated.
- Windows project uses the .NET 8 WPF SDK and no additional NuGet packages are declared.
- This is an initial direct-dependency inventory, not a complete SBOM or legal clearance.
