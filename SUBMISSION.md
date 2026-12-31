# Gielinor IQ v0.4.1 — Plugin Hub submission preparation

Historical v0.4.1 preparation; **PR #23433 is now open, not approved**. v0.4.2 addresses automated enablement feedback; official review remains pending.
No live client was launched, no OSRS login was performed, and no player profile was used.
The user prioritizes account safety over speed of submission.

## Pre-submission review (self-review only)

| Area | Evidence / remaining risk |
| --- | --- |
| Java 11 compatibility | v0.4.0 full Gradle check passed; v0.4.1 CI runs standard build against pinned and latest release. Use actual run results. |
| Game inputs | No production game-side action calls; no scripted clicks, keyboard input, menus, packets, hopping or automation. |
| Plugin UI | Plugin-owned Swing sidebar using RuneLite's standard toolbar/panel API. No core UI changes or game overlays. |
| Planning | Static curated skill thresholds, manually confirmed prerequisites, fixed equipment and recipes; no fight predictions, world scouting, quest scripts or game-content simulation. |
| Client calls | Eight read-only client getter names; no new direct client calls in v0.4.1. Source guard is heuristic, not proof of compliance. |
| Data | Character-local snapshot and settings through rooted Filepath; no credential collection, third-party sharing/export, own network or paid services. Local profile is unencrypted. |
| Dependency provenance | RuneLite official client dependency and standard test dependencies; Maven Local removed; no development launch dependency; independent supply-chain review pending. |
| Tests | v0.4.0 passed 74 core checks; v0.4.1 contains additional regression checks. Client lifecycle behavior during real play and performance remain unverified. |
| Author | Public repository owner verified as jarediswright864; collective contributor attribution and BSD-2 license retained. Confirm final maintainer attribution/rights before Plugin Hub submission. |

## Open release gates

- Public-repository ownership verified as jarediswright864. Confirm final maintainer attribution before the Plugin Hub submission. Do not publish private data.
- Independent review of all production Java code, Gradle dependencies, catalog facts, and account isolation.
- Confirm both v0.4.1 GitHub Actions build jobs pass. No login needed.
- Ask RuneLite maintainers whether offline synthetic tests are acceptable for initial mod review, and resolve any reviewer concerns. Do not log into OSRS using an unapproved build for testing.
- Source repository: https://github.com/jarediswright864/gielinor-iq. Confirm successful initial commit and CI before submission.
- Fork official Plugin Hub; add plugins/gielinor-iq manifest with the real HTTPS repository URL and full commit hash, confirm name availability, then open the PR. Repository URL is known; use the actual reviewed commit hash, not a placeholder.
- Allow official CI and review; address requested changes. Install only an officially accepted release if still permitted by the current rules. No guarantees of account safety.

Official references checked 2026-12-29:
- https://github.com/runelite/plugin-hub
- https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features
- https://github.com/runelite/runelite/wiki/Plugin-Hub-Review
- https://github.com/runelite/plugin-hub-tooling/blob/master/templateplugin/AGENTS.md
- https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted

## Draft manifest (not valid until placeholders are replaced)

```properties
repository=https://github.com/jarediswright864/gielinor-iq.git
commit=<full 40-character commit hash>
```

## Historical draft PR description (initial PR now submitted)

Gielinor IQ is a free, local-first account companion. The opt-in native sidebar
combines bank and skill snapshots, a savings target, static quest checklists,
a curated equipment shortlist, and resource planning. Its Focus tab presents
explainable XP-based milestones and observed ownership/budget/material constraints.
Manual membership and self-sufficient preferences are available. No gameplay
automation, combat timing, game modifications, other-player tracking, external
sign-in or plugin-operated networking is used. Local persistence uses RuneLite's
rooted Filepath API. This project has been developed using AI assistance.

Offline checks: standard Gradle build against pinned RuneLite 1.13.10 and latest.release, targeting Java 11, synthetic core checks, headless Swing, rooted storage and heuristic source checks. Attach actual CI results before submission. Live client behavior remains unverified; no OSRS login was performed.

Generated-by: ChatGPT

## v0.6.0 intended update
Update the existing manifest only after the source repository's pinned and latest-release CI jobs pass.
Curated slot-based equipment options, read-only worn items, existing journal state, cached bank/price
data, and local character wishlist. No automation, combat timing, menu changes, external API,
additional Client getter names or live testing. Independent Plugin Hub review remains necessary.


## v0.7.0 intended update

Submit only after the pinned and latest release verification jobs pass for the exact source commit.
Adds passive local daily bank observations, cash/savings overview, known wishlist funding and
individual affordable examples based on current world and listed requirements, plus missing-material
cost estimates. Existing RuneLite cached prices only; no new client API calls, networking,
dependencies, gameplay actions or automation. Schema 4 migrates schema 1–3 profiles.
Generated-by: ChatGPT
