# v0.4.1 pre-submission security and compliance self-review

Scope: production Java, Gradle wrapper/build configuration, tests, and Plugin Hub metadata.
Reviewed against the official rules linked in SAFETY.md on 2026-12-29.
This is a self-review, not a third-party or official RuneLite/Jagex assessment.

| Finding | Severity / resolution |
| --- | --- |
| Old account values visible when connection paused or a new account began loading | Privacy: clear all panes, goal fields, bank-derived budget and pending UI renders; restore only the current account's accepted goal when fresh data arrives. |
| Per-tick UI submissions could accumulate while Swing was busy | Stability: latest-only bounded mailbox, generation-checked delivery. |
| Bank changes could queue disk writes continuously | Stability: mark dirty, throttle periodic writes, permit only one regular write in flight, flush final dirty snapshot on exit; show pending/failure status. |
| Newly introduced temporary world flags were not necessarily covered | Data integrity: allow only no flags, MEMBERS and SKILL_TOTAL; special and unknown flags fail closed. |
| GP parsing accepted malformed grouping and exponent notation | Stability: bound input length and accepted syntax; retain whole GP and k/m/b shorthand. |
| Corrupt profile could count duplicate stacks or silently discard a bank with missing timestamp | Data integrity: reject duplicate IDs, invalid timestamps and oversized/blank item names. |
| Local Maven resolution and optional live developer launcher | Supply chain/accidental live use: remove Maven Local and the run launcher/task/jshell dependency; no runtime dependencies added. |

No new game-client getter names, network I/O, input injection, core UI mutation,
combat assistance, hidden information, crowdsource features, credentials, or paid services.
No account data was published. The source is Java 11 compatible; actual CI results
are tracked in GitHub Actions. The static guard is deliberately narrow and is not
a security proof. Actual game-client lifecycle, performance, and full factual catalog
accuracy remain unverified; user explicitly prohibits live unapproved testing.

Release gate (updated for v0.4.2): standard enablement only after explicit installation, independent review and official Plugin Hub CI/acceptance pending. PR #23433 requested removing the disabled-by-default descriptor flag. No live install or login recommended.
