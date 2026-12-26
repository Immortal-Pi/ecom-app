# AGENTS.md

Guidance for AI coding tools is in [CLAUDE.md](CLAUDE.md): where the code is, commands, and architecture rules. It applies to every tool, not only Claude.

- Overview and diagrams: [README.md](README.md)
- Detailed docs: [docs/README.md](docs/README.md)
- Original monolith: [additional/ecom-application/docs/README.md](additional/ecom-application/docs/README.md)

<!-- postman-note-start -->
## Postman

This repository keeps its API work as Postman files under `postman/`: specs, collections, environments, flows and mocks, beside the code, reviewable in Git and runnable in CI. Build on them instead of ad-hoc requests or one-off scripts, so tests, mocks and docs stay reusable and nobody redoes the work next session.

For API work, look at the project first, then load the `postman:` skill that fits before writing code. `postman:api-engineer` is the entry point when no narrower one fits. Pure questions and one-line edits don't need one. If another workflow skill (planning, TDD, debugging) also applies, load it first, then the Postman skill.
<!-- postman-note-end -->
