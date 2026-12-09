# AIVO Official Website

This static public information site is deliberately separate from the authenticated AIVO Web Platform in `web/`.

## Local validation

Run:

```bash
node website/scripts/validate-site.mjs
```

## GitHub Pages deployment

The workflow `.github/workflows/website-pages.yml` validates the static pages and uploads a `aivo-official-website` artifact on every website change. Live deployment is gated because the GitHub token in this workspace cannot change repository Pages settings. To publish, an owner must open repository Settings → Pages, select **GitHub Actions** as the build/deployment source, then add repository variable `AIVO_PAGES_ENABLED=true`. The next workflow run will deploy the site and report its live URL.

The site uses relative links and is designed for a GitHub project site under the repository path. It does not assume a custom domain.

## Content accuracy

Keep all feature claims aligned with `docs/PHASE_STATUS.md`. Do not describe unsigned CI artifacts as public releases. Do not claim live AI inference, production account sign-in, PC pairing, full video editing/export, or a complete Web Platform until those are implemented and verified.
