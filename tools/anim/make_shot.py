import sys
# Dev animation check: writes run/kimetsu_animshot.txt for AnimAutoShot.
# usage: python tools/anim/make_shot.py run/kimetsu_animshot.txt clip:len[:n] ...
#   special specs: base:<clip>  read  e2e:<form>
# then: gradlew runClient --args="--quickPlaySingleplayer KANIM"  (the marker only runs in the KANIM save)
# shots land in run/screenshots/anim_*.png; tools/anim/contact_sheet.ps1 makes a grid.
out = sys.argv[1]
L = []
a = L.append
a("/gamerule doDaylightCycle false")
a("/time set noon")
a("/weather clear")
a("/gamerule doMobSpawning false")
a("/kill @e[type=!player]")
a("/tp @s ~ 150 ~ 0 12")  # fixed height: relative climbs each run into the clouds
a("wait 5")
a("/fill ~-8 ~-1 ~-4 ~8 ~-1 ~12 minecraft:smooth_stone")
a("/fill ~-12 ~ ~-8 ~12 ~24 ~16 air")  # wide open sky box: old runs leave stone shells around
a("/effect give @s minecraft:night_vision infinite 0 true")  # even light whatever the sky does
a("wait 10")
a("/summon minecraft:mannequin ~-1.3 ~ ~3.6 {Rotation:[180f,0f]}")
a("/summon minecraft:mannequin ~1.3 ~ ~3.6 {Rotation:[90f,0f]}")
a("wait 10")
a("/item replace entity @e[type=minecraft:mannequin] weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("/item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("/tp @s ~ ~ ~ 0 12")
a("view first")
a("hidegui")
a("/gamerule sendCommandFeedback false")
a("wait 30")
a("shot idle")
for spec in sys.argv[2:]:
    p = spec.split(":")
    if p[0] == "base":
        clip = p[1]
        a(f"kanim base {clip}")
        for i in range(4):
            a("wait 5")
            a(f"shot {clip}_{i}")
        a("kanim base auto")
        a("wait 10")
    elif p[0] == "readnear":
        # close-up of the held book: step up to the mannequins, look down a little
        a("/tp @s ~-1.3 ~ ~2.0 0 25")
        a("kanim read on")
        a("wait 30"); a("shot near_read_a")
        a("wait 8"); a("shot near_read_b")
        # over the front mannequin's shoulder: what the reader sees
        a("/tp @s ~ ~0.9 ~2.4 180 50")
        a("wait 3"); a("shot near_read_over")
        a("wait 10"); a("shot near_read_over2")
        a("kanim read off")
        a("/tp @s ~1.3 ~-0.9 ~-4.4 0 12")
        a("wait 20")
    elif p[0] == "near":
        # close-up of the side mannequin's sword hand: near:<clip>:<sec>[:frames]
        clip, length = p[1], float(p[2])
        n = int(p[3]) if len(p) > 3 else 4
        ticks = max(1, round(length * 20))
        a("/tp @s ~0.5 ~ ~1.7 0 18")  # no y change: the player drops back and drifts
        a("wait 10")
        a(f"kanim play {clip}")
        done = 0
        for i in range(n):
            target = round(ticks * (i + 0.5) / n) if n > 1 else ticks // 2
            a(f"wait {max(1, target - done)}")
            done = target
            a(f"shot near_{clip}_{i}")
        a(f"wait {ticks - done + 8}")
        a("/tp @s ~-0.5 ~ ~-1.7 0 12")
        a("wait 10")
    elif p[0] == "read":
        a("kanim read on")
        a("wait 12"); a("shot read_open")
        a("wait 6"); a("shot read_flip_a")
        a("wait 4"); a("shot read_flip_b")
        a("wait 20"); a("shot read_loop")
        a("kanim read off")
        a("wait 4"); a("shot read_close")
        a("wait 20")
    elif p[0] == "combo":
        # real left-click combo on yourself, third person from the front
        a("view front")
        a("wait 10")
        for step in range(3):
            a("swing")
            for i, w in enumerate((2, 2, 3)):
                a(f"wait {w}"); a(f"shot combo_{step + 1}_{i}")
            a("wait 5")
        a("wait 20"); a("shot combo_end")
        a("view first")
        a("wait 10")
    elif p[0] == "e2e":
        a("view front")
        a("wait 10")
        a(f"/kimetsu form {p[1]}")
        for i, w in enumerate((2, 4, 6, 8)):
            a(f"wait {w}"); a(f"shot e2e_{p[1]}_{i}")
        a("view first")
        a("wait 30")
    else:
        clip, length = p[0], float(p[1])
        n = int(p[2]) if len(p) > 2 else 4
        ticks = max(1, round(length * 20))
        a(f"kanim play {clip}")
        done = 0
        for i in range(n):
            target = round(ticks * (i + 0.5) / n) if n > 1 else ticks // 2
            a(f"wait {max(1, target - done)}")
            done = target
            a(f"shot {clip}_{i}")
        a(f"wait {ticks - done + 8}")
a("wait 5")
a("quit")
open(out, "w").write("\n".join(L) + "\n")
print(len(L), "lines")
