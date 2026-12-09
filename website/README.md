# AIVO Official Website

This static public information site is deliberately separate from the authenticated AIVO Web Platform in `web/`.

## Local validation

Run:

```bash
node website/scripts/validate-site.mjs
```

## GitHub Pages deployment

The workflow `.github/workflows/website-pages.yml` validates the static pages and deploys the `website/` directory using GitHub Pages. In repository Settings → Pages, select **GitHub Actions** as the build/deployment source if it is not already enabled.

The site uses relative links and is designed for a GitHub project site under the repository path. It does not assume a custom domain.

## Content accuracy

Keep all feature claims aligned with `docs/PHASE_STATUS.md`. Do not describe unsigned CI artifacts as public releases. Do not claim live AI inference, production account sign-in, PC pairing, full video editing/export, or a complete Web Platform until those are implemented and verified.
