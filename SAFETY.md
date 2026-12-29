# Safety-first release gate — Gielinor IQ v0.4.2
Reviewed 2026-12-29

## Non-negotiable scope

The goal is compliance, not evading detection. No anti-detection, botting, scripted inputs,
automated actions, menu action shortcuts, world hopping, game scripts, packet manipulation,
in-client boss cues/countdowns, prayer switching indicators, PvP scouting, hidden content
revelation, content simulators, or other prohibited or reviewer-disputed functionality.
No account credentials, authentication tokens, player data export, other-player tracking,
own networking, paid external service, or mandatory sign-up.

Only use publicly exposed RuneLite APIs, a native plugin-owned sidebar, character-local
snapshots, and static planning rules. Any new client API, UI mutation outside the plugin
panel, network feature or combat-related feature requires a new documented review. If
there is uncertainty, omit it until the maintainers clarify the rules.

## Findings and changes
- **File IO (fixed):** earlier v0.1.0 used Java's unrestricted Files methods. RuneLite's current
  rejected-feature list directs plugins to Filepath. The new implementation obtains its
  directory from Plugin.getPluginDirectory with a fixed internalName, validates the filename
  and uses only rooted Filepath methods, with capped reads and atomic replacement where
  supported. No Filepath.Unchecked in production.
- **Standard enablement:** Following Plugin Hub bot feedback on PR #23433, the descriptor uses standard RuneLite enablement after explicit installation. No game input or OSRS login was used to test. Do not install the unapproved build.
- **API boundary:** production code calls only the eight Client getters identified by
  SafetyCheck. ClientThread.invoke schedules read-only code and local goal state processing,
  not game input. ItemManager is used to read item definitions and cached prices.
- **Privacy:** no separate network client or server; the only identifier stored in path names
  is a pseudonymous RuneLite account hash, not an authentication credential. Profile files
  are local and unencrypted. The sidebar only displays the current character's own data.
- **Progression:** four curated base-skill and manually confirmed prerequisite checklists; no scripts or quest completion inference.
  Missing/unknown levels never become satisfied prerequisites. Other requirements remain
  unverified, and manual confirmations are user assertions rather than verified gameplay state. Synthetic test account snapshots do not
  simulate game content, combat or game mechanics.
- **Equipment and economy:** static starter weapon shortlist and resource calculations, own worn
  gear and last bank only, fixed item IDs, existing RuneLite cached prices, and manually entered
  budget, batch and duration. No encounter-specific advice, DPS optimizers, timed cues, game
  menu changes, price fetching by this plugin or automated trades. Self-sufficient mode is
  a local display preference, not automatic account classification.
- **Personalized Focus view:** recombines existing character-local snapshots and user inputs
  with deterministic, explainable ranking. Unknown XP and ownership are not treated as zero
  or as confirmed opportunities; membership is manual. No new game API calls, additional
  data collection, persistence fields, external accounts, network calls or gameplay actions.
  The Focus view hides price/GP advice in self-sufficient mode and resets on account changes
  and logout. This is not dynamic encounter assistance or a content simulator.
- **Pre-submission hardening:** account views are cleared on disconnect, new-account loading,
  and unavailable snapshots; stale queued renders are dropped/coalesced. The world flag
  allowlist permits only normal free/members/skill-total worlds, pausing on unknown flags.
  Save requests are throttled and at most one regular write per account is in flight; final
  dirty snapshots are serialized on account exit. Pending/failed persistence is indicated.
  GP parsing and local profile validation reject malformed or excessively large values.
  Maven Local and the optional game-launcher task/dependency were removed. No new game API
  reads, gameplay functionality or data categories were added.
- **Release integrity:** Java 11 bytecode; no additional plugin runtime libraries, no build
  output in source archive, no obfuscation, no generated code loading. Third-party Gradle
  wrapper distributed with checksum and attribution.
- **Source guard:** SafetyCheck flags common restricted API patterns and changes to the eight
  allowed direct client getter call names. This is a narrow regression check, not an
  exhaustive security scanner and not official verification.

## Official references
- Jagex third-party client guidelines: https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1
- Jagex macro/client rules: https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted
- RuneLite rejected features (checked current wiki): https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features
- Review process: https://github.com/runelite/runelite/wiki/Plugin-Hub-Review
- Submission: https://github.com/runelite/plugin-hub
- Filepath API: https://static.runelite.net/runelite-client/apidocs/net/runelite/client/util/Filepath.html

For later public submission, follow the current Plugin Hub template submission guidance,
including AI-generation attribution in the pull request ("Generated-by: ChatGPT").
Disclose limitations and implement any reviewer-requested changes rather than attempting
to bypass rules. Public source repository exists; official PR #23433 is open and approval is pending.

## Gate checklist
- [x] Read published Jagex client rules and current RuneLite review and rejected-feature list.
- [x] Remove direct filesystem access from production, use rooted Filepath.
- [x] Compile against RuneLite 1.13.10 API and client libraries.
- [x] Pass core, sidebar, rooted storage and static source-regression checks.
- [ ] Perform full Gradle build and dependency validation.
- [ ] Independent source review and review of every future mechanic.
- [x] Publish public source repository (owner jarediswright864, BSD-2 license; maintainer attribution still subject to confirmation).
- [x] Submit to official Plugin Hub for review, including transparent AI attribution.
- [ ] Handle review and CI findings; do not distribute outside Hub.
- [ ] Only after official approval, consider manual, low-risk testing of the approved release.
- [ ] Review every future update before installation.

No in-game testing, official approval, or guarantee against account action has been obtained.
Even a Plugin Hub acceptance is not an unconditional guarantee; rules and enforcement may change.
