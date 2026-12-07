# AIVO Desktop Platform

## Implemented foundation
- Independent Windows WPF project targeting .NET 8.
- AIVO-branded desktop shell with visible microphone OFF state.
- Windows CI compiles the project in Release configuration.

## Verification
The project build is checked by the `AIVO Platform Foundation` GitHub Actions workflow. A successful compile verifies the desktop scaffold only; it does not mean the complete desktop agent, OS integrations, secure credential storage, or background lifecycle is implemented.

## Next integration rules
- Use Windows Credential Manager/DPAPI for secrets.
- Keep microphone OFF until explicit user action.
- Implement and test OS integrations behind explicit permission and consent boundaries.
