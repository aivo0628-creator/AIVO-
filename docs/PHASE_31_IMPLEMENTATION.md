# Phase 31 — Smart Automation and Workflows

## Implemented in shared Kotlin
- Account-scoped workflow definition with bounded identifiers, names, action count, and parameter sizes.
- Manual, scheduled, and event trigger contracts with mutually exclusive, bounded trigger metadata.
- Explicit action risk classification: READ_ONLY, REVERSIBLE, SENSITIVE; duplicate action IDs are rejected.
- Start policy rejects disabled workflows and cross-account execution.
- Sensitive actions enter PENDING_APPROVAL; they cannot enter RUNNING until the caller supplies an explicit confirmation decision.
- Run contracts bind progress to the workflow action count; successful runs must complete every action, progress cannot exceed the workflow size, and timestamps/transitions are validated.
- Account-scoped workflow/history persistence interface for platform adapters.
- Twelve JVM tests cover trigger validation, duplicate actions, confirmation, account isolation, disabled workflows, bounded progress, and terminal transitions.

## Remaining acceptance work
- Android, Windows, and Web workflow editor and run-history/status UI.
- Durable encrypted platform history-store implementations.
- Real scheduler/event subscriptions and lifecycle/reboot handling.
- Approved action registry and platform-specific execution adapters with least privilege.
- Runtime confirmation UI and end-to-end execution tests.
- Cross-platform verification and device acceptance.

No external action executor or background scheduler is claimed as implemented. No workflow runs automatically from this shared policy layer.
