# Gielinor IQ — Usability and Navigation / 0.7.1

A local-first account intelligence plugin for Old School RuneScape on RuneLite.
This source is a **development update**; v0.7.0 was published through Plugin Hub. v0.7.1 requires separate review. It is not affiliated with Jagex or RuneLite.

## What works in this preview

**Account safety:** this unapproved build is intended for offline developer testing only. Do not sign in to RuneLite with this unapproved plugin loaded on any account. Use only the official Plugin Hub distribution if accepted and still compliant. Explicit installation from Plugin Hub is the opt-in; once installed, the plugin follows standard RuneLite enablement and can be disabled normally. See SAFETY.md.

- **Home**: task shortcuts for common workflows, account name, total base level, lifetime XP, session XP, last bank valuation and a curated set of next skill milestones ranked by levels remaining (not estimated completion time).
- **Bank**: captures the visible main bank's item container when opened or changed, omits placeholders and bank fillers, canonicalizes item IDs, values stacks using RuneLite's cached prices, counts unpriced stacks and shows the 10 highest-value stacks. Coins and platinum tokens use face value. It saves a timestamped account-specific snapshot.
- **Skills**: reads base level and XP for every supported skill, including Sailing on current RuneLite, and displays XP gains since the plugin began tracking the current login. Compact local saves preserve the latest skill snapshot.
- **Savings goal**: choose a target, allocated savings and estimated GP/hour, enter values such as `1.5b` or `800k`, and see remaining GP, progress and estimated hours. The optional **Use bank cash** button fills the input from the last bank snapshot; you must click Save goal to commit it.
- **Quests & unlocks**: quest journal status, counts, unfinished list and four curated quest checklists (Song of the Elves, Dragon Slayer II, Monkey Madness II, Sins of the Father), base-level and remaining-XP requirements, and automatic quest prerequisite checks and manually confirmed non-quest or unknown prerequisites saved per character. Unknown values remain unknown; the checklist does not guarantee eligibility.
- **Gear & supplies / Gear**: ten curated weapon choices across melee, ranged and magic. Shows observed main-hand and owned/not-seen/unknown status, listed level and membership gates, quest caveats and acquisition budget based on cached prices. Not a DPS model.
- **Gear & supplies / Resources**: batch calculator for unstrung maple/yew longbows and ruby bracelets. Shows last-bank resource counts, missing materials, cached input opportunity cost, output value, gross margin before tax and estimated GP/hour using your own duration.
- **Next steps**: personalized checklist combining the four quest targets, one upcoming milestone per skill, observed and budget-filtered weapon options, banked resource quantities and saved savings goal. Filter by topic; preferences come from Gear & supplies. Quest and skill rankings use remaining known XP, not estimated time or optimal routes. Unknown quest XP is placed after known values; completed or unknown quest targets are excluded from Next steps. Endgame shows XP to 99 and manual diary/combat/collection goals.
- **Economy**: bank estimate history (one observation per UTC day, up to 90 observed days), cash less allocated savings, goal progress, wishlist funding and individually affordable gear options. Existing resource recipes now estimate the cost of missing materials separately from the opportunity cost of all inputs.
- **Self-sufficient mode**: manual session-only selector hides market estimates in Gear & supplies, Next steps and Economy, prioritizing material quantities and observed ownership. Membership defaults to the observed world with a manual session override; this is not automatic Ironman detection.
- **Storage**: account-specific files confined to RuneLite's plugin directory via its restricted Filepath API; serialized background IO and atomic replacement when supported. Only ordinary worlds with no special flags, or MEMBERS/SKILL_TOTAL flags, are tracked; new/unknown and special world flags pause tracking. No external registration, subscription, own network requests, credentials, botting, game actions or input simulation.

## Offline development checks (Windows)

No OSRS login is needed. Do not install or launch the unapproved build for live gameplay.

1. Install a free JDK 17 or 21 (e.g. Eclipse Temurin).
2. Clone the public source repository or extract the developer-preview ZIP, open the `gielinor-iq` folder, and open PowerShell in that folder.
3. Run the tests:

   ```powershell
   java -version
   .\gradlew.bat clean check
   ```

   Gradle downloads its official distribution and RuneLite build dependencies on the first run. IntelliJ IDEA Community can import the Gradle project.
   macOS/Linux: use `./gradlew clean check`.

The tests use synthetic account snapshots and a headless Swing sidebar. They do not start the game, sign in, simulate game content or send game input. The development launcher and run task were removed in this preview to prevent accidental live testing. Official Plugin Hub review is the intended distribution route.

### Build reproducibility and troubleshooting

By default the project follows the Plugin Hub example's `latest.release`. To reproduce compilation against the version checked here:

```powershell
.\gradlew.bat -PruneLiteVersion=1.13.10 clean check
```

If RuneLite updates, use the default latest version and rerun tests. The source targets Java 11 bytecode following the example-plugin build; Maven Local is not used. GitHub Actions checks both the pinned API and the current release. Do not attempt a live login with an obsolete game client. If you encounter dependency errors, make sure the JDK is available, the network can reach Gradle and RuneLite's Maven repository, and that your Gradle JVM is set correctly.

## Privacy and local data

Stored per character using the RuneLite account hash as a hexadecimal filename (a pseudonymous identifier, **not** a password or token):

`%USERPROFILE%\.runelite\plugin-data\gielinor-iq\*.properties`

Files may contain item IDs/names, quantities, cached prices, level/XP values, timestamps, and the user's goal amounts and label, and manually confirmed quest prerequisites. Schema 4 reads existing schemas 1–3, keeps the bank, goal, skills, confirmations and wishlist, and seeds history from the actual saved bank snapshot when present. The new history stores up to 90 observed UTC days (timestamp, bank total, cash, item and unpriced counts). Older versions should not overwrite schema 4; do not downgrade to preserve history. Advice settings are session-only; worn gear, separate advice prices and live quest observations are not persisted. These are ordinary local, unencrypted files. Do not share them if you wish to keep those details private. No credentials or character names are written by the plugin.

To reset the plugin's data, close RuneLite and remove only the `gielinor-iq` directory under `plugin-data`. Back it up first if you want to restore it. A malformed or unsupported profile file is not overwritten automatically.

Snapshot values are estimates, not guaranteed GE sale prices; untradable/unpriced items, carried gear, potion storage, group storage and other external containers are not counted. Goal amount and hourly rate are user estimates, not a live economy recommendation. Session XP restarts upon character login/logout or plugin restart. During connection pauses the sidebar clears sensitive account values; unsubmitted goal edits and the bank-derived advice budget reset. Background writes are throttled and the status shows pending or failed persistence. Skill snapshots represent the latest captured values only, not a historical XP ledger. Skill milestones are a starter rule set; quest, membership, task, gear, diary, location and other requirements may apply.

## Architecture

| Component | Responsibility |
| --- | --- |
| `GielinorIqPlugin` | RuneLite lifecycle, event handling, identity, orchestration; client-thread capture and EDT updates |
| `RuneLiteSnapshotReader` | RuneLite API adapter for skills, bank, observed worn equipment and cached item prices; world-mode checks |
| `BankAssembler` | Independent filtering, canonical quantity aggregation and valuation |
| `AccountData` | Immutable snapshots shared with the UI and modules |
| `Planner` | Pure, testable milestones, goal math, GP parsing and formatting |
| `AccountStore` | Schema-versioned profile persistence with validated reads and atomic replacement |
| `ProfileRepository` | Ordered background reads/writes on RuneLite's executor |
| `GielinorIqPanel` | Native Swing PluginPanel with a task menu and eight pages, status and input |

The PersonalAdvisor domain module and FocusPanel consume existing immutable snapshots; the storage schema is 4 for bank history. No new game API reads or runtime dependencies. The domain model deliberately does not require RuneLite API classes. Progression, EquipmentAdvisor and EconomyAdvisor are pure domain calculations; AdvisorPanel is the native Swing advice view; RuneLiteProfileStorage handles only confined profile files, and SafetyCheck tests the production source API perimeter. Future modules can take immutable snapshots and produce UI-ready recommendations without adding gameplay actions. API capture stays on the game thread, file access stays off it, and UI changes are queued on Swing's EDT.

## Remaining roadmap

1. Expand curated skill/prerequisite requirements and optional goal preferences; actual diary, combat achievement and collection completion are not yet tracked.
2. Expand equipment coverage and restriction data; this release has only curated weapons, not entire loadouts or DPS modeling.
3. Expand resource recipes and multiple savings targets after review.
4. Extend self-sufficient planning with banked XP and resource goals; no automatic Ironman detection or acquisition guidance that interacts with gameplay.

These expansions are not implemented. Advice uses only last-observed bank and worn gear (not carried inventory or external storage); prices can be stale and estimates omit GE taxes and other costs. Manual eligibility confirmations can become stale. Self-sufficient mode hides market values in Advice, Focus and Economy, not existing global bank or savings features.

## Testing

`gradlew check` runs `coreCheck`, `panelCheck`, `storageCheck`, `safetyCheck` and `economyCheck`. The tests compile and run without a game account. See TESTING.md for the actual results of this delivery and the live manual regression checklist.

## Plugin Hub path

Read [Plugin Hub instructions](https://github.com/runelite/plugin-hub), [review policy](https://github.com/runelite/runelite/wiki/Plugin-Hub-Review), [example plugin build](https://github.com/runelite/example-plugin), and [Jagex client restrictions](https://legal.jagex.com/docs/rules/macro-and-client-features-not-permitted).
The project contains the plugin metadata and a standard-build declaration, using only RuneLite and its transitive dependencies at runtime. The project is maintained in the public source repository under `jarediswright864`; contributor attribution and BSD-2 license are included. After offline checks and independent source review, create a fork of Plugin Hub, add a manifest in the plugins directory containing the repository URL and full commit hash, open a pull request and respond to reviewer/CI requests. Perform live testing only with an officially accepted build and current rules permitting it. Approval is not guaranteed. The source repository is [jarediswright864/gielinor-iq](https://github.com/jarediswright864/gielinor-iq). The initial Plugin Hub submission is [PR #23433](https://github.com/runelite/plugin-hub/pull/23433); the initial submission and v0.4.3 update are merged; v0.5.0 requires separate Plugin Hub review. See SUBMISSION.md for the review checklist, manifest template, transparent draft PR description and unresolved gates. Do not perform live testing on an unapproved build; ask maintainers about acceptable alternatives.

## v0.5.0 Account Intelligence

Home now shows observed 99s, quest entries, diary tiers, combat achievement points and collection log counts, with a local shortlist of next priorities. Focus > Endgame shows per-region diary tier states and combat task counts by tier. Diary priorities select a known incomplete region with the most completed tiers; skill priorities use XP gaps, not time. Combat and collection goals remain journal-review suggestions, not combat instructions or task eligibility estimates. No composite completion percentage is invented. These new counters are session-only, sampled every 50 valid game ticks after a short settling period, and are paused outside normal members worlds. Client-reported counters may be stale or unavailable until the game populates them; open the relevant journal normally if necessary. Existing account files and schema remain unchanged.

## v0.6.0 Equipment Intelligence
Advice → Gear: select a combat style and equipment slot, view current equipment,
curated examples, listed skill/quest requirements, observed ownership and optional
per-item acquisition budget. Advice → Wishlist: add/remove curated items, saved locally
for the active character. Self-sufficient mode hides market prices and ignores the budget filter.
The previous Focus weapon shortlist and Resource planner remain available. This is a
reference, not a best-in-slot calculator or combat assistant. Some slots have no examples;
banked and worn variants may not match the curated base IDs. No inventory or other storage
is checked. Membership and self-sufficient controls remain manually selected.


## v0.7.0 Economy Intelligence

- **Overview:** last cached bank estimate and cash, conservative cash remaining after the
  manually allocated savings amount, and progress toward the existing saved goal.
- **History:** 7, 30 or 90 observed days (not fixed calendar windows); one latest captured
  observation per UTC date. No backfill, extrapolation, or assumption that changes equal profit.
- **Funding:** observed-owned wishlist items are excluded from the known market subtotal.
  Missing prices and unknown ownership are explicitly flagged; non-market items need their own
  acquisition route. The available cash estimate is not a reservation of actual funds.
  Individually affordable examples require known bank and worn snapshots, current world membership,
  listed skill and quest checks and a cached quote. Sorted by cost, not claimed upgrades or DPS.
- **Advice → Resources:** missing-material purchase cost based on last bank quantities; full
  opportunity cost still accounts for all inputs. Existing recipes only, no trade recommendations,
  tax or guaranteed profit.
- Prices are read through RuneLite's existing ItemManager cache; there are no new game reads,
  external price requests, networks, data sharing or dependencies. Self-sufficient mode hides
  Economy market estimates; legacy Bank/Goal values remain visible by design.
- This version is not yet submitted or approved. Offline CI must pass before updating Plugin Hub.

## v0.7.1 — Usability and navigation

- Start at Home: choose a task (next goal, quest, bank/spending, savings goal, gear or supplies).
  Use the full-width tool selector to switch to the remaining account views. The previous main
  tabs are now descriptive pages in this selector; the gear and economy sections use compact single-row selectors.
- Economy Overview links directly to the savings form and supplies planner; Funding links
  to the wishlist; the wishlist links back to Funding. History links to the saved bank view.
  To collect or refresh bank information, open your main bank normally in the game.
- The quest and resource forms label the required inputs, the wishlist button describes
  whether the selected item is being added or removed, and Next steps opens the corresponding tool.
- Membership planning defaults to the currently observed world, unless the player chooses
  a manual override for their session. Self-sufficient mode remains manually selected.
- No new client getters, network access, dependencies, profile fields or game interactions.
