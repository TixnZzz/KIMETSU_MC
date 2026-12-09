# Test Strategy

Today: **no tests** (`:test NO-SOURCE`, audit 2026-12-01). Manual checks only (runClient, DevAutoShot screenshots).

| Layer | What | Tool | First target |
|---|---|---|---|
| Unit | `StatBalance` math, XP curve, cooldown table, migration, damage pipeline | JUnit 5 in `src/test/java` (plain Java, no MC boot) | T-1, T-2 |
| Integration | ability use end-to-end, payload codecs, persistence | Fabric gametest API (version check before use — do not guess API) | after VS-1 |
| Dedicated server | boot without client classes | `gradlew runServer` smoke | T-3 |
| Multiplayer | 2 clients: visibility, duplicate packets, disconnect mid-cast | manual script | VS-1 |
| Regression | old `characters.json` loads after update | sample files in `src/test/resources/saves/` | T-2 |
| Performance | MSPT, packets, cubes | T-4 probe | before content batch |

Rules: report the exact command + date; never claim pass without running (AGENTS.md). Pure logic stays in classes with no MC types so it can be unit tested.
