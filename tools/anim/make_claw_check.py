import sys
# Dev check: Thread demon bare-handed. Left click = vanilla punch, right click = thread claw.
# usage: python tools/anim/make_claw_check.py run/kimetsu_animshot.txt
# then:  gradlew runClient --args="--quickPlaySingleplayer KANIM_CLAW"   (a copy of KANIM_THREAD)
# Read the client log: lines "[CHAT] <case> hp=<husk health x100>".
out = sys.argv[1]
L = []
a = L.append
a("/gamerule doMobSpawning false")
a("/kill @e[type=!player]")
a("/tp @s ~ 150 ~ 0 0")
a("wait 5")
a("/fill ~-5 ~-1 ~-5 ~5 ~-1 ~5 minecraft:smooth_stone")
a("/fill ~-5 ~ ~-5 ~5 ~4 ~5 air")
a("/gamemode survival")
a("/kimetsu create demon")  # dev runs get a new random player each time
a("wait 5")
a("/kimetsu art grant @s thread")
a("wait 5")
a("/kimetsu art")
a("/item replace entity @s weapon.mainhand with minecraft:air")
a("/scoreboard objectives add kc dummy")
a("wait 10")


def husk(dist):
    a("/kill @e[tag=kc]")
    a(f"/summon minecraft:husk ~ ~ ~{dist} {{NoAI:1b,Silent:1b,Rotation:[180f,0f],Tags:[\"kc\"],"
      "attributes:[{id:\"minecraft:knockback_resistance\",base:1.0},{id:\"minecraft:max_health\",base:500.0}],Health:500f}")
    a("/tp @s ~ ~ ~ 0 0")
    a("wait 25")


def report(name):
    a("wait 3")
    a("/execute store result score @s kc run data get entity @e[tag=kc,limit=1] Health 100")
    a(f'/tellraw @s ["{name} hp=",{{"score":{{"name":"@s","objective":"kc"}}}}]')


husk(2.2)
report("idle0")
a("wait 40")
report("start")
a("attack")
report("punch_left")
a("wait 25")
for i in range(1, 5):
    report(f"pre_{i}")
    a("use")
    report(f"claw_{i}")
    a("wait 12")
a("wait 30")
husk(4.0)
report("far_start")
a("use")
report("claw_far_4m")
a("wait 17")
report("pre_punch_far")
a("attack")
report("punch_far_4m")
a("wait 20")
a("/gamemode creative")
a("wait 5")
a("quit")
open(out, "w").write("\n".join(L) + "\n")
print(len(L), "lines")
