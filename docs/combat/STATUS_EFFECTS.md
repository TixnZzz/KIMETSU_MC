# Status Effects (P1, catalog only)

None built yet. Catalog ids: `bleed, poison, burn, frost_slow, stun, root, blind, weaken, mark, guard_break, knockback`.

Every status defines (see [templates/STATUS_EFFECT_TEMPLATE.md](../../templates/STATUS_EFFECT_TEMPLATE.md)): duration ticks, stack policy (`refresh|stack|strongest|replace`), max stacks, damage per tick, cleanse/immunity, PvP vs PvE, diminishing returns, visual/audio cue.
CC rule (PROPOSED): same CC on same target within 10 s → 50% then 25% then immune 5 s. Hard CC never longer than 40 ticks in PvP.
Severed arm (D-016a/b) is a status-like state owned by the model plan, not this catalog.
