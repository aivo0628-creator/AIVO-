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
| Android | kotlinx-coroutines-android | 1.10.1 | Apache-2.0; verify resolved metadata |
| Android | Gson | 2.12.1 | Apache-2.0; verify resolved metadata |
| Android tests | JUnit | 4.13.2 | EPL 1.0 / EPL 2.0; confirm resolved metadata |
| Android instrumentation tests | androidx.test.ext:junit | 1.2.1 | Apache-2.0; verify resolved metadata |
| Android instrumentation tests | androidx.test:runner | 1.6.2 | Apache-2.0; verify resolved metadata |
| Android instrumentation tests | androidx.test:core | 1.6.1 | Apache-2.0; verify resolved metadata |
| Backend | Node.js built-in modules | Node 22+ | Node.js license |
| Backend tests | Node test runner / fetch | Node 22+ built-ins | No third-party package dependency |
| Web | Browser platform APIs | Native browser | Browser/runtime terms |
| Windows | .NET 8 WPF SDK | Microsoft .NET SDK | MIT for .NET runtime/SDK components; verify exact runtime distribution |
| Windows | WPF framework | .NET 8 Windows Desktop | Microsoft .NET license terms |
| Windows | System.Security.Cryptography.ProtectedData | 8.0.0 | MIT; verify package metadata |
| Windows tests | Microsoft.NET.Test.Sdk | 17.12.0 | MIT; verify package metadata |
| Windows tests | xunit | 2.9.2 | Apache-2.0; verify package metadata |
| Windows tests | xunit.runner.visualstudio | 2.8.2 | Apache-2.0; verify package metadata |

## Verification status

- Backend and web currently declare no third-party npm runtime dependencies.
- Android dependencies are declared in Gradle; a full resolved dependency tree and transitive license inventory remain to be generated.
- Windows project uses .NET 8 WPF plus the DPAPI package; a dedicated xUnit test project verifies DPAPI round-trip/delete and alias validation on Windows CI.
- This is an initial direct-dependency inventory, not a complete SBOM or legal clearance.
