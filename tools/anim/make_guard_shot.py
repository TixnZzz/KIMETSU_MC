import sys
# Dev guard check: writes a marker for AnimAutoShot (same harness as make_shot.py).
# usage: python tools/anim/make_guard_shot.py run/kimetsu_animshot.txt [poses] [e2e]
# then:  gradlew runClient --args="--quickPlaySingleplayer KANIM"
# HUD stays on: hidegui also hides the first-person hand.
# Shots land in run/screenshots/anim_g_*.png; tools/anim/contact_sheet.ps1 makes a grid.
#   poses: every guard clip on the two mannequins (sword, then bare hands)
#   e2e:   the real thing on yourself: /kguard down (= key R), a NoAI zombie hits you
#          with /damage ... by <zombie>, server decides block / perfect, VFX + pose + sound
out = sys.argv[1]
want = set(sys.argv[2:]) or {"poses", "e2e"}
L = []
a = L.append
a("/gamerule doDaylightCycle false")
a("/time set noon")
a("/weather clear")
a("/gamerule doMobSpawning false")
a("/kill @e[type=!player]")
a("/tp @s ~ 150 ~ 0 12")
a("wait 5")
a("/fill ~-8 ~-1 ~-4 ~8 ~-1 ~12 minecraft:smooth_stone")
a("/fill ~-12 ~ ~-8 ~12 ~24 ~16 air")
a("/effect give @s minecraft:night_vision infinite 0 true")
a("wait 10")
a("/summon minecraft:mannequin ~-1.3 ~ ~3.6 {Rotation:[180f,0f]}")
a("/summon minecraft:mannequin ~1.3 ~ ~3.6 {Rotation:[90f,0f]}")
a("wait 10")
a("/item replace entity @e[type=minecraft:mannequin] weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("/item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("/tp @s ~ ~ ~ 0 12")
a("view first")
a("/gamerule sendCommandFeedback false")
a("wait 30")


def clip(name, length, n):
    ticks = max(1, round(length * 20))
    a(f"kanim play {name}")
    done = 0
    for i in range(n):
        target = round(ticks * (i + 0.5) / n) if n > 1 else ticks // 2
        a(f"wait {max(1, target - done)}")
        done = target
        a(f"shot g_{name}_{i}")
    a(f"wait {ticks - done + 8}")


if "poses" in want:
    for kind in ("sword", "fist"):
        if kind == "fist":
            a("/item replace entity @e[type=minecraft:mannequin] weapon.mainhand with minecraft:air")
            a("wait 5")
        clip(f"guard.{kind}_in", 0.12, 2)
        clip(f"guard.{kind}_hold", 1.0, 1)
        clip(f"guard.{kind}_hit", 0.3, 3)
        clip(f"guard.{kind}_perfect", 0.45, 4)
    clip("guard.staggered", 0.6, 3)

if "e2e" in want:
    a("/kill @e[type=minecraft:mannequin]")
    a("/gamemode survival")
    a("/effect give @s minecraft:resistance infinite 4 true")
    a("/effect give @s minecraft:regeneration infinite 4 true")
    a("/summon minecraft:husk ~-1.6 ~ ~0.9 {NoAI:1b,Silent:1b,Rotation:[-119f,0f],Tags:[\"katk\"]}")
    a("wait 10")
    hit = "/damage @s 4 minecraft:mob_attack by @e[tag=katk,limit=1]"
    for kind in ("sword", "fist"):
        if kind == "fist":
            a("/item replace entity @s weapon.mainhand with minecraft:air")
            a("wait 5")
        for view in ("front", "first"):
            a(f"view {view}")
            a("wait 10")
            # Held guard, no hit.
            a("kguard_down")
            a("wait 14")
            a(f"shot g_e2e_{kind}_{view}_hold")
            a("kguard_up")
            a("wait 24")  # longer than perfect.rearm_ticks
            # Perfect: hit 2 ticks after the guard goes up.
            a("kguard_down")
            a("wait 2")
            a(hit)
            for i, w in enumerate((1, 1, 2, 3)):
                a(f"wait {w}")
                a(f"shot g_e2e_{kind}_{view}_perfect_{i}")
            a("wait 10")
            a("kguard_up")
            a("wait 24")
            # Normal block: hit 12 ticks in (window long closed).
            a("kguard_down")
            a("wait 12")
            a(hit)
            for i, w in enumerate((1, 2, 3)):
                a(f"wait {w}")
                a(f"shot g_e2e_{kind}_{view}_block_{i}")
            a("kguard_up")
            a("wait 8")
            a(f"shot g_e2e_{kind}_{view}_release")
            a("wait 24")
    a("/gamemode creative")
a("wait 5")
a("quit")
# AnimAutoShot sends unknown lines starting with "/" as commands; the client
# command /kguard is caught by Fabric before it reaches the server.
L = [x.replace("kguard_down", "/kguard down").replace("kguard_up", "/kguard up") for x in L]
open(out, "w").write("\n".join(L) + "\n")
print(len(L), "lines")
