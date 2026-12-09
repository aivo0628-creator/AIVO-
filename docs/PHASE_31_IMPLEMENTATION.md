# Phase 31 — Smart Automation and Workflows

## Implemented in shared Kotlin
- Account-scoped workflow definition with bounded identifiers, names, action count, and parameter sizes.
- Manual, scheduled, and event trigger contracts with required trigger metadata.
- Explicit action risk classification: READ_ONLY, REVERSIBLE, SENSITIVE.
- Start policy rejects disabled workflows and cross-account execution.
- Sensitive actions enter PENDING_APPROVAL; they cannot enter RUNNING until the caller supplies an explicit confirmation decision.
- Run status/progress contracts, monotonic timestamps, terminal-state transition validation, and bounded failure codes.
- Account-scoped workflow/history persistence interface for platform adapters.
- Eight JVM tests cover trigger validation, confirmation, account isolation, disabled workflows, progress, and terminal transitions.

## Remaining acceptance work
- Android, Windows, and Web workflow editor and run-history/status UI.
- Durable encrypted platform history-store implementations.
- Real scheduler/event subscriptions and lifecycle/reboot handling.
- Approved action registry and platform-specific execution adapters with least privilege.
- Runtime confirmation UI and end-to-end execution tests.
- Cross-platform verification and device acceptance.

No external action executor or background scheduler is claimed as implemented. No workflow runs automatically from this shared policy layer.
