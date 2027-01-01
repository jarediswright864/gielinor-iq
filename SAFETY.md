# Safety-first release gate — Gielinor IQ v0.5.0
Reviewed 2026-12-29

## Non-negotiable scope

The goal is compliance, not evading detection. No anti-detection, botting, scripted inputs,
automated actions, menu action shortcuts, world hopping, direct game script calls, packet manipulation,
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
- **API boundary:** pre-v0.5.0 production code called only the eight Client getters identified by
  SafetyCheck. ClientThread.invoke schedules read-only code and local goal state processing,
  not game input. ItemManager is used to read item definitions and cached prices.
- **Privacy:** no separate network client or server; the only identifier stored in path names
  is a pseudonymous RuneLite account hash, not an authentication credential. Profile files
  are local and unencrypted. The sidebar only displays the current character's own data.
- **Progression:** four curated base-skill checklists, journal-confirmed quest prerequisites, manual fallback. See v0.4.3 API review below.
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
  or as confirmed opportunities; membership is manual. No new persistence fields, external accounts, network calls or gameplay actions.
  The Focus view hides price/GP advice in self-sufficient mode and resets on account changes
  and logout. This is not dynamic encounter assistance or a content simulator.
- **Pre-submission hardening:** account views are cleared on disconnect, new-account loading,
  and unavailable snapshots; stale queued renders are dropped/coalesced. The world flag
  allowlist permits only normal free/members/skill-total worlds, pausing on unknown flags.
  Save requests are throttled and at most one regular write per account is in flight; final
  dirty snapshots are serialized on account exit. Pending/failed persistence is indicated.
  GP parsing and local profile validation reject malformed or excessively large values.
  Maven Local and the optional game-launcher task/dependency were removed. No new direct Client calls, gameplay functionality or schema fields were added.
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

## v0.4.3 quest API review

- Verified RuneLite 1.13.10 and current source: [Quest.java](https://github.com/runelite/runelite/blob/runelite-parent-1.13.10/runelite-api/src/main/java/net/runelite/api/Quest.java) exposes `Quest.getState(Client)`. Its implementation uses the client-side `QUEST_STATUS_GET` query script and reads the result stack. This plugin does not call scripts directly or send input/packets. This new indirect call is explicitly disclosed for maintainer review.
- The journal is read on the client thread, at most eight entries per game tick, after three settling ticks. Once a full pass has been attempted the next pass waits 100 ticks. Exceptions produce unknown states; a partial pass is not published. The transient scan resets on disconnect, invalid observations, account change, restricted worlds, or shutdown. No new file or schema fields.
- At v0.4.3 the existing eight direct Client getters remained the only direct Client methods. The world allowlist is unchanged; LMS and all unreviewed world flags stay paused, with clearer reasons. No world switching.
- Endgame is static planning based on observed skill levels and XP. Diary, combat achievement and collection log suggestions are explicitly manual, not inferred progress.
- Official references: [Jagex third-party client guidelines](https://secure.runescape.com/m=news/third-party-client-guidelines?oldschool=1), [RuneLite rejected features](https://github.com/runelite/runelite/wiki/Rejected-or-Rolled-Back-Features), [Plugin Hub submission requirements](https://github.com/runelite/plugin-hub). Compliance by design is not a guarantee of approval or zero account risk. No live account testing; only approved versions should be used.

## v0.5.0 Account Intelligence API review

- New direct getters: Client.getVarbitValue and Client.getVarpValue, confined to RuneLiteSnapshotReader; no writes, scripts, game input, external requests, user-provided IDs, other players or encounter cues. Verified named constants in RuneLite 1.13.10 [VarbitID](https://github.com/runelite/runelite/blob/runelite-parent-1.13.10/runelite-api/src/main/java/net/runelite/api/gameval/VarbitID.java), [VarPlayerID](https://github.com/runelite/runelite/blob/runelite-parent-1.13.10/runelite-api/src/main/java/net/runelite/api/gameval/VarPlayerID.java), and legacy [Varbits](https://github.com/runelite/runelite/blob/runelite-parent-1.13.10/runelite-api/src/main/java/net/runelite/api/Varbits.java).
- Fixed 48 diary completion flags (Karamja legacy DONE flags included), six combat task counts by tier, CA_POINTS, COLLECTION_COUNT and COLLECTION_COUNT_MAX: 57 bounded local reads per refresh, every 50 valid game ticks after three settling ticks, normal members worlds only. Errors and invalid collection pairs are unknown, not zero. Client-reported values may be stale before opening the journals; no eligibility, task completion beyond these markers, or tier rewards are inferred.
- Same fail-closed world policy, no new persistence fields, all transient observations reset on disconnect or account switch. No game launch, login or paid service. Independent Plugin Hub review required.

## v0.6.0 review scope
Equipment intelligence uses the existing worn container, canonical item IDs, existing quest journal
snapshot and RuneLite's cached item prices. No additional Client getter names or game inputs.
All advice is static by style/slot, not encounter-specific or ranked by DPS. The optional wishlist
field is bounded to curated IDs, stored in the existing local profile and checked against the active
account and regular-world state on edit. Paused/logged-out views hide account data. Older versions
can read the schema but may drop the optional wishlist when resaving; do not downgrade to preserve it.
No separate network, credentials, live test, or paid service.


## v0.7.0 review scope

Economy Intelligence derives local planning estimates exclusively from the already captured bank,
worn gear, journal, skill and cached ItemManager price observations. It adds no game APIs, no
network calls or dependencies, no buying/selling, trade execution or game input. No real-time
market fetching or price guarantees. History is bounded to up to 90 observed UTC days and stored
in the existing per-account rooted profile (schema 4, backward-readable by this update).
Old schema 1–3 data is preserved; unsupported or corrupt schema 4 data blocks persistence.
History is cleared with the account state on disconnect and world/account transitions. Advice's
manual self-sufficient setting hides the new economy page, not legacy Bank/Goal. No client launched.
Independent review and official Hub acceptance are required; ban immunity is not guaranteed.

## v0.7.1 usability changes

The navigation buttons only switch cards in the existing Swing sidebar. The observed world flag
already available in the account snapshot initializes membership planning; users may override the
planning setting. No game input, fresh client getters, networking, dependencies, or persisted
schema changes. Existing offline and account-transition privacy protections are unchanged.
