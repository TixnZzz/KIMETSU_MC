import sys
# Dev check of the real damage numbers in game (not only the unit tests).
# usage: python tools/anim/make_guard_damage_check.py run/kimetsu_animshot.txt
# then:  gradlew runClient --args="--quickPlaySingleplayer KANIM_SHOT"
# Read the result in the client log: lines "[CHAT] <case> health=<hp>".
# Each case: full health, then one /damage 6 from a husk in front (or behind).
out = sys.argv[1]
L = []
a = L.append
a("/gamerule doMobSpawning false")
a("/kill @e[type=!player]")
a("/tp @s ~ 150 ~ 0 0")
a("wait 5")
a("/fill ~-4 ~-1 ~-4 ~4 ~-1 ~4 minecraft:smooth_stone")
a("/fill ~-4 ~ ~-4 ~4 ~4 ~4 air")
a("/gamemode survival")
a("/effect clear @s")
a("/summon minecraft:husk ~ ~ ~2 {NoAI:1b,Silent:1b,Rotation:[180f,0f],Tags:[\"katk\"],attributes:[{id:\"minecraft:knockback_resistance\",base:1.0}]}")
a("/item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword")
a("wait 10")
HIT = "/damage @s 6 minecraft:mob_attack by @e[tag=katk,limit=1]"


def case(name, guard_wait, yaw=0):
    a("/effect give @s minecraft:instant_health 1 10 true")
    a(f"/tp @s ~ ~ ~ {yaw} 0")
    a("wait 30")
    if guard_wait is not None:
        a("/kguard down")
        a(f"wait {guard_wait}")
    a(HIT)
    a("wait 2")
    a(f"/execute store result score @s kg run data get entity @s Health 100")
    a(f'/tellraw @s ["{name} health=",{{"score":{{"name":"@s","objective":"kg"}}}}]')
    a("/kguard up")
    a("wait 30")


a("/scoreboard objectives add kg dummy")
case("sword_none", None)
case("sword_block", 12)
case("sword_perfect", 2)
case("sword_behind", 12, 180)
a("/item replace entity @s weapon.mainhand with minecraft:air")
a("wait 5")
case("fist_block", 12)
case("fist_perfect", 2)
a("/gamemode creative")
a("wait 5")
a("quit")
open(out, "w").write("\n".join(L) + "\n")
print(len(L), "lines")
