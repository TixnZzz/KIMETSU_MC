import sys
# Dev dash check: writes a marker for AnimAutoShot (same harness as make_shot.py).
# usage: python tools/anim/make_dash_shot.py run/kimetsu_animshot.txt [poses] [e2e] [rules]
# then:  gradlew runClient --args="--quickPlaySingleplayer KANIM_SWORD"
# Shots: run/screenshots/anim_d_*.png; grid with tools/anim/contact_sheet.ps1.
#   poses: the 8 dash clips on two mannequins (front + side), sword then bare hands
#   e2e:   real dashes on yourself (/kdash <forward> <strafe>), behind + first person
#   rules: Q through the real key path (dash, nothing dropped), raw packet spam,
#          i-frames against a hit, a hit after the window; counters in the log
out = sys.argv[1]
want = set(sys.argv[2:]) or {"poses", "e2e", "rules"}
L = []
a = L.append
a("/gamerule doDaylightCycle false")
a("/time set noon")
a("/weather clear")
a("/gamerule doMobSpawning false")
a("/kill @e[type=!player]")
a("/tp @s ~ 150 ~ 0 12")
a("wait 5")
a("/fill ~-10 ~-1 ~-10 ~10 ~-1 ~14 minecraft:grass_block")
a("/fill ~-12 ~ ~-12 ~12 ~24 ~16 air")
a("/effect give @s minecraft:night_vision infinite 0 true")
a("wait 10")
a("/item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("/gamerule sendCommandFeedback false")

DIRS = ("forward", "back", "left", "right")

if "poses" in want:
    a("/summon minecraft:mannequin ~-1.4 ~ ~3.8 {Rotation:[180f,0f]}")
    a("/summon minecraft:mannequin ~1.4 ~ ~3.8 {Rotation:[90f,0f]}")
    a("wait 10")
    a("/item replace entity @e[type=minecraft:mannequin] weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
    a("/tp @s ~ ~ ~ 0 12")
    a("view first")
    a("wait 30")
    for kind in ("sword", "fist"):
        if kind == "fist":
            a("/item replace entity @e[type=minecraft:mannequin] weapon.mainhand with minecraft:air")
            a("wait 5")
        for d in DIRS:
            name = f"move.dash_{d}" + ("" if kind == "sword" else "_fist")
            a(f"kanim play {name}")
            for i, w in enumerate((2, 1, 3)):  # 0.10 s (push), 0.15 s, 0.30 s
                a(f"wait {w}")
                a(f"shot d_{kind}_{d}_{i}")
            a("wait 12")
    a("/kill @e[type=minecraft:mannequin]")
    a("wait 5")

if "e2e" in want:
    for kind in ("sword", "fist"):
        if kind == "fist":
            a("/item replace entity @s weapon.mainhand with minecraft:air")
            a("wait 5")
        for view in ("back", "first"):
            a(f"view {view}")
            a("wait 10")
            for f, s, d in ((1, 0, "forward"), (0, 1, "left"), (-1, 0, "back"), (0, -1, "right")):
                a("/tp @s ~ ~ ~ 0 12")
                a("wait 5")
                a(f"/kdash {f} {s}")
                for i, w in enumerate((1, 2, 3)):
                    a(f"wait {w}")
                    a(f"shot d_e2e_{kind}_{view}_{d}_{i}")
                a("wait 40")  # charges refill (2 s each)
    a("/item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
    a("view back")
    a("wait 10")

if "rules" in want:
    a("/gamemode survival")
    a("/effect give @s minecraft:resistance infinite 4 true")
    a("/kdash stats")
    # Q through KeyboardHandler: must dash, must not drop the sword.
    a("wait 60")
    a("/kdash keyq")
    a("wait 3")
    a("shot d_rule_keyq")
    a("wait 20")
    a("/kdash stats")
    # Raw spam (hacked client): 5 packets in one tick -> server takes 1 at most.
    a("wait 60")
    a("/kdash raw")
    a("wait 10")
    a("/kdash stats")
    # I-frames: a hit 1 tick into a dash passes through; a hit 30 ticks later lands.
    a("wait 60")
    a("/summon minecraft:husk ~-1.6 ~ ~1.2 {NoAI:1b,Silent:1b,Tags:[\"katk\"]}")
    a("wait 10")
    a("/kdash 0 0")
    a("wait 1")
    a("/damage @s 4 minecraft:mob_attack by @e[tag=katk,limit=1]")
    a("wait 1")
    a("shot d_rule_dodge")
    a("wait 30")
    a("/damage @s 4 minecraft:mob_attack by @e[tag=katk,limit=1]")
    a("wait 5")
    a("/kdash stats")
    a("/gamemode creative")
a("wait 5")
a("quit")
open(out, "w").write("\n".join(L) + "\n")
print(len(L), "lines")
