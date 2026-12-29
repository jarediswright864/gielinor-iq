# v0.4.0 offline validation — 2026-12-29

No game client startup or login, no real player profile, no gameplay automation.

Actual results using Eclipse Compiler for Java 3.39 target Java 11 and official RuneLite 1.13.10 client/API libraries:

| Check | Result |
| --- | --- |
| Production and test Java compilation | Pass |
| CoreCheck | 74 assertions passed (prior GP/bank/profile/XP checks plus schema migration, manual prerequisite isolation, XP gaps, eligibility, budget, ownership, unknown prices, resource shortfalls and gross-rate math; 14 Focus assertions on quest/skill ranking, membership, unknown values, ownership/budget, self mode, and resource capacity) |
| PanelCheck | Pass: 225x650 native Swing render across all seven primary tabs and Resources subtab, cash-to-goal action, submission callback, four quest choices, manual confirmation, self-sufficient mode, Focus filters and advice navigation, saved goal updates, escaped goal name, account isolation and disabled controls on logout |
| StorageCheck | Pass: actual RuneLite rooted storage in isolated temporary home; read/write, replacement, path traversal rejected |
| SafetyCheck | Pass: 15 production files scanned, eight direct Client getter names; no flagged restricted API patterns |

The Gradle wrapper was retried with the pinned dependency and offline flag; its still-missing distribution could not download because network access was unavailable. The standard build remains blocked. The Focus view was also visually inspected at 225x650 using a synthetic profile. Full Gradle build,
in-game behavior, performance, live Plugin Hub CI, independent review and official approval
remain unverified. The storage test used actual RuneLite classes but no client launch.
RuneLite's SLF4J implementation was unavailable on the minimal offline test classpath, causing
a benign missing-logger warning; storage assertions passed.

## Future manual checks — do not perform on an unapproved build with an OSRS account

After an official accepted build is available and the current rules support using it:
validate normal logout/login, switching accounts, bank opening, deposit/withdraw while playing
normally, known temporary worlds, XP gains, small client resolutions, profile corruption
recovery and save ordering. Do not use automated input or launch an unapproved build to
test a valued character. For preliminary review, use only synthetic account snapshots.
