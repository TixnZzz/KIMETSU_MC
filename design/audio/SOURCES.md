# Audio sources

SFX ทั้งหมดใน `assets/kimetsu-eternal-night/sounds/sfx/` (88 event, 140 ไฟล์) สร้างโดย
[tools/audio/build_sfx.py](../../tools/audio/build_sfx.py): ตัด เลเยอร์ EQ และมิกซ์จากเสียงอัดจริง
ลิขสิทธิ์ **CC0 1.0 (public domain)** จาก Freesound เท่านั้น ไม่มีเสียงจากอนิเมะ เกม หรือสื่อเชิงพาณิชย์

- ต้นฉบับที่ใช้ (preview HQ ของ Freesound) อยู่ที่ `design/audio/raw/` พร้อม `meta.json`
- สร้างใหม่: `python tools/audio/build_sfx.py --raw design/audio/raw --out src/main/resources/assets/kimetsu-eternal-night`
  (ต้องมี numpy, scipy, ffmpeg ที่มี libvorbis)
- CC0 ไม่บังคับให้ให้เครดิต แต่เราใส่ไว้เพื่อตรวจย้อนได้
- เสียงปราณ 12 สาย (`tools/audio/breath/`) และวิชาอสูร 9 สาย (`tools/audio/bda/`) ใช้ต้นฉบับชุดเดียวกันผสมกับเสียงสังเคราะห์ แล้วติดตั้งด้วย `tools/audio/install_sfx.py`

| ไฟล์ต้นฉบับ | ชื่อบน Freesound | ผู้อัด | ลิงก์ | License |
|---|---|---|---|---|
| `bell__131348.ogg` | Bell at Daitokuji temple,kyoto.wav | nahmandub | [freesound 131348](https://freesound.org/people/nahmandub/sounds/131348/) | CC0 1.0 |
| `bell__148849.ogg` | 1ring | iluppai | [freesound 148849](https://freesound.org/people/iluppai/sounds/148849/) | CC0 1.0 |
| `body_fall__321810.ogg` | Blocking Arm With Hand | mmasonghi | [freesound 321810](https://freesound.org/people/mmasonghi/sounds/321810/) | CC0 1.0 |
| `body_fall__447922.ogg` | Thud / Falling on wooden floor / Snapping, breaking neck | Breviceps | [freesound 447922](https://freesound.org/people/Breviceps/sounds/447922/) | CC0 1.0 |
| `book__393844.ogg` | Book_open.mp3 | envirOmaniac2 | [freesound 393844](https://freesound.org/people/envirOmaniac2/sounds/393844/) | CC0 1.0 |
| `book__614081.ogg` | Opening a book | mateusboga | [freesound 614081](https://freesound.org/people/mateusboga/sounds/614081/) | CC0 1.0 |
| `boom__201571.ogg` | JM_FX_Boom 01a.wav | Julien_Matthey | [freesound 201571](https://freesound.org/people/Julien_Matthey/sounds/201571/) | CC0 1.0 |
| `bowl__202018.ogg` | singing bell hit 1.wav | ryancacophony | [freesound 202018](https://freesound.org/people/ryancacophony/sounds/202018/) | CC0 1.0 |
| `bowl__271370.ogg` | singing bowl strike sound | inoshirodesign | [freesound 271370](https://freesound.org/people/inoshirodesign/sounds/271370/) | CC0 1.0 |
| `bowl__82901.ogg` | Klangschale2.wav | oworm | [freesound 82901](https://freesound.org/people/oworm/sounds/82901/) | CC0 1.0 |
| `breath__146769.ogg` | Sigh1.wav | elle-trudgett | [freesound 146769](https://freesound.org/people/elle-trudgett/sounds/146769/) | CC0 1.0 |
| `breath__151919.ogg` | Inhale.aif | carroll27 | [freesound 151919](https://freesound.org/people/carroll27/sounds/151919/) | CC0 1.0 |
| `breath__65620.ogg` | Inhale_10115a.wav | otherthings | [freesound 65620](https://freesound.org/people/otherthings/sounds/65620/) | CC0 1.0 |
| `breath__65621.ogg` | Inhale_10115b.wav | otherthings | [freesound 65621](https://freesound.org/people/otherthings/sounds/65621/) | CC0 1.0 |
| `clash__275159.ogg` | Sword Clash.wav | Bird_man | [freesound 275159](https://freesound.org/people/Bird_man/sounds/275159/) | CC0 1.0 |
| `clash__326868.ogg` | Sword_Clash (7).wav | JohnBuhr | [freesound 326868](https://freesound.org/people/JohnBuhr/sounds/326868/) | CC0 1.0 |
| `clash__334169.ogg` | Sword Clash | loudernoises | [freesound 334169](https://freesound.org/people/loudernoises/sounds/334169/) | CC0 1.0 |
| `click__220200.ogg` | Basic Click Wooden | GameAudio | [freesound 220200](https://freesound.org/people/GameAudio/sounds/220200/) | CC0 1.0 |
| `click__321083.ogg` | Wooden Click | BenjaminNelan | [freesound 321083](https://freesound.org/people/BenjaminNelan/sounds/321083/) | CC0 1.0 |
| `click__676457.ogg` | Wooden Blocks | NearTheAtmoshphere | [freesound 676457](https://freesound.org/people/NearTheAtmoshphere/sounds/676457/) | CC0 1.0 |
| `click__692828.ogg` | Woodblock-soft.wav | hollandm | [freesound 692828](https://freesound.org/people/hollandm/sounds/692828/) | CC0 1.0 |
| `click__840321.ogg` | Wooden Short Click! | Robo9418 | [freesound 840321](https://freesound.org/people/Robo9418/sounds/840321/) | CC0 1.0 |
| `cloth__494797.ogg` | Jacket/Cloth Rustle 9 | brandondelehoy | [freesound 494797](https://freesound.org/people/brandondelehoy/sounds/494797/) | CC0 1.0 |
| `cloth__496188.ogg` | Whoosh (Clothing Drag) | JonasTisell | [freesound 496188](https://freesound.org/people/JonasTisell/sounds/496188/) | CC0 1.0 |
| `draw__320521.ogg` | Unsheathed blade | deleted_user_2906614 | [freesound 320521](https://freesound.org/people/deleted_user_2906614/sounds/320521/) | CC0 1.0 |
| `draw__423935.ogg` | Draw sword#1.wav | fielastro | [freesound 423935](https://freesound.org/people/fielastro/sounds/423935/) | CC0 1.0 |
| `drip__174718.ogg` | Single Water Drop | paespedro | [freesound 174718](https://freesound.org/people/paespedro/sounds/174718/) | CC0 1.0 |
| `drip__273870.ogg` | water drop 1.aif | beskhu | [freesound 273870](https://freesound.org/people/beskhu/sounds/273870/) | CC0 1.0 |
| `drip__396484.ogg` | Big rain drops (1).MP3 | macdaddyno1 | [freesound 396484](https://freesound.org/people/macdaddyno1/sounds/396484/) | CC0 1.0 |
| `explosion__47252.ogg` | bad explosion | deleted_user_364925 | [freesound 47252](https://freesound.org/people/deleted_user_364925/sounds/47252/) | CC0 1.0 |
| `fire_crackle__186374.ogg` | Bonfire Being Lit | samararaine | [freesound 186374](https://freesound.org/people/samararaine/sounds/186374/) | CC0 1.0 |
| `fire_crackle__462111.ogg` | Match Ignite.aif | DiArchangeli | [freesound 462111](https://freesound.org/people/DiArchangeli/sounds/462111/) | CC0 1.0 |
| `fire_whoosh__145729.ogg` | Dragon Roar | frasbr | [freesound 145729](https://freesound.org/people/frasbr/sounds/145729/) | CC0 1.0 |
| `fire_whoosh__171255.ogg` | Sliding Trailer Woosh | qubodup | [freesound 171255](https://freesound.org/people/qubodup/sounds/171255/) | CC0 1.0 |
| `fire_whoosh__242721.ogg` | burning air | sergeeo | [freesound 242721](https://freesound.org/people/sergeeo/sounds/242721/) | CC0 1.0 |
| `fire_whoosh__260554.ogg` | Basic Fire whoosh | LookIMadeAThing | [freesound 260554](https://freesound.org/people/LookIMadeAThing/sounds/260554/) | CC0 1.0 |
| `fire_whoosh__260555.ogg` | Basic Fire Whoosh 2 | LookIMadeAThing | [freesound 260555](https://freesound.org/people/LookIMadeAThing/sounds/260555/) | CC0 1.0 |
| `fireball__186932.ogg` | fire_explosion.wav | ReadeOnly | [freesound 186932](https://freesound.org/people/ReadeOnly/sounds/186932/) | CC0 1.0 |
| `fireball__267887.ogg` | Short-Fireball-Woosh.flac | wjl | [freesound 267887](https://freesound.org/people/wjl/sounds/267887/) | CC0 1.0 |
| `fireball__431174.ogg` | Fireball Explosion.wav | Blankened | [freesound 431174](https://freesound.org/people/Blankened/sounds/431174/) | CC0 1.0 |
| `fireball__539972.ogg` | Fire Burst Flash | Za-Games | [freesound 539972](https://freesound.org/people/Za-Games/sounds/539972/) | CC0 1.0 |
| `flesh__321810.ogg` | Blocking Arm With Hand | mmasonghi | [freesound 321810](https://freesound.org/people/mmasonghi/sounds/321810/) | CC0 1.0 |
| `footstep_dash__504204.ogg` | Sneaker Shoes Running Forest Footstep 1_1 | Joao_Janz | [freesound 504204](https://freesound.org/people/Joao_Janz/sounds/504204/) | CC0 1.0 |
| `page__346835.ogg` | PageTurn.wav | yatoimtop | [freesound 346835](https://freesound.org/people/yatoimtop/sounds/346835/) | CC0 1.0 |
| `page__397548.ogg` | Page Turn 01 | LilMati | [freesound 397548](https://freesound.org/people/LilMati/sounds/397548/) | CC0 1.0 |
| `page__457767.ogg` | turnPage.mp3 | partheeban | [freesound 457767](https://freesound.org/people/partheeban/sounds/457767/) | CC0 1.0 |
| `paper_scroll__185051.ogg` | Scroll.wav | justeluis | [freesound 185051](https://freesound.org/people/justeluis/sounds/185051/) | CC0 1.0 |
| `reverse__23127.ogg` | reverse cymbal.wav | John%20Rayson | [freesound 23127](https://freesound.org/people/John%20Rayson/sounds/23127/) | CC0 1.0 |
| `rope__540266.ogg` | cut rope.wav | zepurple | [freesound 540266](https://freesound.org/people/zepurple/sounds/540266/) | CC0 1.0 |
| `rope__552026.ogg` | Metal creaking | Patrick_Corra | [freesound 552026](https://freesound.org/people/Patrick_Corra/sounds/552026/) | CC0 1.0 |
| `rope__664929.ogg` | rope leathery creaking.wav | vestibule-door | [freesound 664929](https://freesound.org/people/vestibule-door/sounds/664929/) | CC0 1.0 |
| `rope__676988.ogg` | Stretch - Short | NearTheAtmoshphere | [freesound 676988](https://freesound.org/people/NearTheAtmoshphere/sounds/676988/) | CC0 1.0 |
| `rope__861827.ogg` | Creaking Metal Wire of Wooden Gate | qubodup | [freesound 861827](https://freesound.org/people/qubodup/sounds/861827/) | CC0 1.0 |
| `sheath__175957.ogg` | swordraw.wav | freefire66 | [freesound 175957](https://freesound.org/people/freefire66/sounds/175957/) | CC0 1.0 |
| `sheath__449552.ogg` | Sword from sheath.wav | Aleks41 | [freesound 449552](https://freesound.org/people/Aleks41/sounds/449552/) | CC0 1.0 |
| `splash__212143.ogg` | SPLASH (by blaukreuz) | qubodup | [freesound 212143](https://freesound.org/people/qubodup/sounds/212143/) | CC0 1.0 |
| `splash__398032.ogg` | Splash | swordofkings128 | [freesound 398032](https://freesound.org/people/swordofkings128/sounds/398032/) | CC0 1.0 |
| `splash__442773.ogg` | Big Water Splash | qubodup | [freesound 442773](https://freesound.org/people/qubodup/sounds/442773/) | CC0 1.0 |
| `splash__9508.ogg` | SPLASH.wav | petenice | [freesound 9508](https://freesound.org/people/petenice/sounds/9508/) | CC0 1.0 |
| `squish__159669.ogg` | Watermelon_Squelch4.wav | lolamadeus | [freesound 159669](https://freesound.org/people/lolamadeus/sounds/159669/) | CC0 1.0 |
| `squish__385966.ogg` | Large Swede Stab with Whoosh.wav | minituffy | [freesound 385966](https://freesound.org/people/minituffy/sounds/385966/) | CC0 1.0 |
| `squish__411671.ogg` | BloodSquish.wav | deoking | [freesound 411671](https://freesound.org/people/deoking/sounds/411671/) | CC0 1.0 |
| `squish__495118.ogg` | Wet Splat 1.mp3 | nebulasnails | [freesound 495118](https://freesound.org/people/nebulasnails/sounds/495118/) | CC0 1.0 |
| `stab__395373.ogg` | Sword stab 2 | ihitokage | [freesound 395373](https://freesound.org/people/ihitokage/sounds/395373/) | CC0 1.0 |
| `stab__649982.ogg` | Squelching SFX [6] | SoundDesignForYou | [freesound 649982](https://freesound.org/people/SoundDesignForYou/sounds/649982/) | CC0 1.0 |
| `stick__346373.ogg` | Throwing / Whip Effect | denao270 | [freesound 346373](https://freesound.org/people/denao270/sounds/346373/) | CC0 1.0 |
| `stick__352719.ogg` | Woosh (stick swung in the air) | Dalesome | [freesound 352719](https://freesound.org/people/Dalesome/sounds/352719/) | CC0 1.0 |
| `stick__59988.ogg` | SWOSH-01 44.1kHz | qubodup | [freesound 59988](https://freesound.org/people/qubodup/sounds/59988/) | CC0 1.0 |
| `stick__60013.ogg` | Whoosh | qubodup | [freesound 60013](https://freesound.org/people/qubodup/sounds/60013/) | CC0 1.0 |
| `stick__72189.ogg` | whip01.wav | snowflakes | [freesound 72189](https://freesound.org/people/snowflakes/sounds/72189/) | CC0 1.0 |
| `stick__72190.ogg` | whip02.wav | snowflakes | [freesound 72190](https://freesound.org/people/snowflakes/sounds/72190/) | CC0 1.0 |
| `stick__72191.ogg` | whip03.wav | snowflakes | [freesound 72191](https://freesound.org/people/snowflakes/sounds/72191/) | CC0 1.0 |
| `string__449267.ogg` | Tension String Plucks | foxraid | [freesound 449267](https://freesound.org/people/foxraid/sounds/449267/) | CC0 1.0 |
| `swing__507466.ogg` | Clean fast Swoosh.aiff | Danjocross | [freesound 507466](https://freesound.org/people/Danjocross/sounds/507466/) | CC0 1.0 |
| `swing__60024.ogg` | swosh swinging sword 37.flac | qubodup | [freesound 60024](https://freesound.org/people/qubodup/sounds/60024/) | CC0 1.0 |
| `taiko__486140.ogg` | taiko.wav | Anuj_Shrestha1 | [freesound 486140](https://freesound.org/people/Anuj_Shrestha1/sounds/486140/) | CC0 1.0 |
| `water_whoosh__699969.ogg` | monster water whirl lofi.wav | martian | [freesound 699969](https://freesound.org/people/martian/sounds/699969/) | CC0 1.0 |
| `waterfall__44880.ogg` | big_waterfall.wav | A.Deathy | [freesound 44880](https://freesound.org/people/A.Deathy/sounds/44880/) | CC0 1.0 |
| `waterfall__523022.ogg` | Rushing River Loop | ThanksForTheInspiration | [freesound 523022](https://freesound.org/people/ThanksForTheInspiration/sounds/523022/) | CC0 1.0 |
| `whoosh_heavy__234547.ogg` | Big Swoosh | Electroviolence | [freesound 234547](https://freesound.org/people/Electroviolence/sounds/234547/) | CC0 1.0 |
| `whoosh_heavy__475135.ogg` | FX - Swoosh - Low Pitch | bolkmar | [freesound 475135](https://freesound.org/people/bolkmar/sounds/475135/) | CC0 1.0 |
| `whoosh_heavy__485279.ogg` | Wooden Stick Swing 1_4 | Joao_Janz | [freesound 485279](https://freesound.org/people/Joao_Janz/sounds/485279/) | CC0 1.0 |
| `wire__337668.ogg` | String tightens and whips.wav | romeoplank | [freesound 337668](https://freesound.org/people/romeoplank/sounds/337668/) | CC0 1.0 |
