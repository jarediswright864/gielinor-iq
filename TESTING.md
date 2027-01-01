# Historical v0.4.0 offline validation — 2026-12-29

No game client startup or login, no real player profile, no gameplay automation.

Actual results using Eclipse Compiler for Java 3.39 target Java 11 and official RuneLite 1.13.10 client/API libraries:

| Check | Result |
| --- | --- |
| Production and test Java compilation | Pass |
| CoreCheck | 74 assertions passed (prior GP/bank/profile/XP checks plus schema migration, manual prerequisite isolation, XP gaps, eligibility, budget, ownership, unknown prices, resource shortfalls and gross-rate math; 14 Focus assertions on quest/skill ranking, membership, unknown values, ownership/budget, self mode, and resource capacity) |
| PanelCheck | Pass: 225x650 native Swing render across all seven primary tabs and Resources subtab, cash-to-goal action, submission callback, four quest choices, manual confirmation, self-sufficient mode, Focus filters and advice navigation, saved goal updates, escaped goal name, account isolation and disabled controls on logout |
| StorageCheck | Pass: actual RuneLite rooted storage in isolated temporary home; read/write, replacement, path traversal rejected |
| SafetyCheck | Pass: 15 production files scanned, eight direct Client getter names; no flagged restricted API patterns |

The Gradle wrapper was retried with the pinned dependency and offline flag; its still-missing distribution could not download because network access was unavailable. That local standard build was blocked; subsequent GitHub Actions verification succeeded on 2026-12-29 at https://github.com/jarediswright864/gielinor-iq/actions/runs/52602980815 (74 checks, all offline suites). The Focus view was also visually inspected at 225x650 using a synthetic profile. In-game behavior, performance, official Plugin Hub CI, independent review and official approval remain unverified. The storage test used actual RuneLite classes but no client launch.
RuneLite's SLF4J implementation was unavailable on the minimal offline test classpath, causing
a benign missing-logger warning; storage assertions passed.

## v0.4.1 pre-submission checks

Added regression checks for bounded GP parsing, invalid grouping/exponent notation,
corrupt bank profiles, fail-closed world eligibility, a bounded latest-snapshot mailbox,
and pause/account-switch privacy. GitHub Actions runs clean build with pinned RuneLite
1.13.10 and latest.release, with no launch task. See the Actions runs for actual results.
No real client startup or account was used. Checks are not official certification.

## Future manual checks — do not perform on an unapproved build with an OSRS account

After an official accepted build is available and the current rules support using it:
validate normal logout/login, switching accounts, bank opening, deposit/withdraw while playing
normally, known temporary worlds, XP gains, small client resolutions, profile corruption
recovery and save ordering. Do not use automated input or launch an unapproved build to
test a valued character. For preliminary review, use only synthetic account snapshots.

## v0.4.2 Plugin Hub feedback

Removed the disabled-by-default descriptor override requested by the RuneLite bot in PR #23433. Updated the source guard to reject that override while retaining the fixed storage scope and read-only API perimeter. No other production behavior was changed. Offline CI must pass for this revision before updating the manifest. No live client or OSRS login is used.

## v0.4.3 Intelligent Progression regression coverage

New synthetic checks cover journal-state precedence over old manual confirmations, manual fallback, completed/unknown target exclusion, bounded scan and reset, LMS pause reason, XP to 99 and completed-target/endgame sidebar rendering. The local Gradle wrapper cannot download its distribution in this environment; use GitHub Actions for compilation against actual pinned/current RuneLite libraries and all four offline suites. This is not live-game testing or official approval.

## v0.5.0 regression coverage

Synthetic account and proxy-client tests cover fixed journal reads, Karamja flags, unavailable reads, nonmember gating, partial counts, invalid collection totals, diary recommendations and dashboard privacy. Existing account storage, quest, advice, goal and sidebar regressions remain in the CI gate. Actual results are recorded by the pinned/current RuneLite GitHub Actions jobs. No live testing.

## v0.6.0 Equipment Intelligence
Synthetic checks cover curated ID uniqueness, official journal key existence, quest completion
versus unknown status, membership, bank/worn ownership, missing snapshot, budget filtering,
self-sufficient suppression of prices, untradeable items, wishlist isolation/persistence and UI
callback/disabled state. Actual pinned/current API CI results are required before Hub submission.
No OSRS login or game client startup.


## v0.7.0 Economy Intelligence

The new economyCheck suite covers same-day replacement, clock rollback, gaps, bounded history,
legacy schema 1–3 migration and round-trip preserving prior fields, corruption, account isolation,
savings allocation, known and unknown ownership/quotes, membership and quest gates, self mode,
wishlist cost, missing materials cost vs full opportunity cost, and UI text. PanelCheck exercises
the new tabs, self mode, pause and account-switch clearing. Local Gradle wrapper attempted but
the distribution download is blocked by network restrictions. The pinned and latest-release
GitHub Actions jobs are the actual build/test gate. No live client launch or OSRS login.

## v0.7.1 usability regression coverage

PanelCheck exercises the actual narrow Swing sidebar, task shortcuts, contextual Next steps
navigation, direct Economy/savings/wishlist/resources links, membership defaults and manual
override, account isolation and disabled editing while offline. Existing core, economy, storage
and safety suites remain mandatory. Local synthetic previews use the production panel code
without starting RuneLite. Full pinned/current RuneLite builds will run on GitHub Actions.
