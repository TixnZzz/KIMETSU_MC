# KIMETSU — VFX/texture concept ล่วงหน้า (ยังไม่ทำสกิล)

สถานะ: **concept / pre-production** (2026-12-03). ยังไม่มีโค้ด ไม่มีใน `assets/` ไม่ commit.
ทุกอย่างทำตาม `docs/art/VFX_STYLE_GUIDE.md` (น้ำ = ต้นแบบ). เวลาทำสกิลจริง ย้าย PNG ไป `src/main/resources/assets/kimetsu/textures/particle/` แล้วทำตาม Recipe ข้อ 6 ของ guide.

## ข้ามไป (มีของแล้ว)
| สาย | มีอะไรแล้ว |
|---|---|
| ปราณน้ำ | ชุดเต็ม `water_*` + `WaterRibbonRenderer` |
| ปราณเพลิง | `flame_band*`, `flame_curl/foam/shard_0..3`, `flame_ember`, `flame_spark` + `FlameFx` |
| BDA Thread Manipulation (ใยอสูร) | `thread_band*`, `thread_snip_0..3`, `silk_fleck`, `blood_bead` + `ThreadFx` |

ที่ทำใหม่ = **ปราณ 12 + BDA 9 = 21 สาย**, 13 PNG ต่อสาย + `stone_crack.png`, `thunder_flare.png`, `beast_swirl.png` = 276 PNG.

กติกาสีเพิ่ม: บางสายมี **accent สีที่ 6** (Love เขียว, Obi ทอง, Sound ชมพูพลุ, Dream ฟ้าอมเขียวที่ตาดำ) ใช้แค่ใน spark/ลายเล็ก เพราะอนิเมะมีสีนี้ชัด ต้องให้ Tin อนุมัติเพราะ guide บอกห้ามเกิน 5 สี.

## โครงไฟล์
```
design/vfx-concepts/
  00_overview.png            ภาพรวม 21 สาย (palette / motif 4 เฟรม / band / shard / bit)
  VFX_CONCEPTS.md            ไฟล์นี้
  manifest.json              palette + รายชื่อไฟล์ ต่อสาย
  generate_concepts.py       สคริปต์สร้างใหม่ (python3 + Pillow): python generate_concepts.py <out_dir>
  breath/<id>/<id>_sheet.png contact sheet (พื้นกลางคืน/หิมะ)
  breath/<id>/textures/*.png texture จริง ขนาดเกม
  bda/<id>/...               เหมือนกัน
```

## ชุด texture ต่อสาย (ขนาดตาม guide)
| ไฟล์ | ขนาด | ใช้ที่ layer | หมายเหตุ |
|---|---|---|---|
| `<id>_band.png` | 32x8 | 1 core strip (cutout) + 5 bloom | ลายกลางเฉพาะสาย, ขอบ outline บน-ล่าง |
| `<id>_band_glow.png` | 32x8 | 4 glow (additive) | เหมือนกันทุกสาย ต่างแค่สี |
| `<id>_band_spikes.png` | 32x16 | 3 spike edge (additive, scroll) | ทรงขอบเฉพาะสาย, tile ต่อกันได้ (wrap x) |
| `<id>_<motif>_0..3.png` | 16x16 | particle ประจำสาย 4 เฟรม | แทน foam/curl ของน้ำ |
| `<id>_shard_0..3.png` | 16x16 | particle เศษ | หมุนตาม velocity (หมอก/ฝัน = ก้อนกลม) |
| `<id>_spark.png` | 8x8 | spark | 1 เฟรม |
| `<id>_bit.png` | 8x8 | droplet/ember แทน | เฉพาะสาย (กลีบ, หัวใจ, ลูกเตมาริ, เกล็ดน้ำแข็ง...) |

กติกา: palette 5 สีเท่านั้น, nearest, ไม่มี AA, core ขาวสว่างสุด, มี outline ทุก sprite.

## Ref จากอนิเมะ (แนวคิดเท่านั้น)
ใช้ดู **ทรง/จังหวะ/สี** จากฉากจริงของ Kimetsu no Yaiba (ufotable) แล้ววาดใหม่เป็น pixel 16x16 เอง. **ไม่ดึงภาพ ไม่ trace ไม่ใช้ชื่อตัวละครใน asset id** (ASSET_NAMING, O-08). ชื่อตัวละครด้านล่างเป็นแค่โน้ตอ้างอิงในเอกสาร.

## Ref ที่ตรวจจริง (รอบ 2, 2026-12-03)
รอบแรกเขียนจากความจำ ยังไม่ได้ตรวจ รอบนี้อ่านหน้า Kimetsu no Yaiba Wiki (fandom) ของทุกสาย ผ่านเบราว์เซอร์/API บนเครื่อง Tin. หน้า wiki บรรยายสี/ทรงของ VFX ในอนิเมะไว้ตรงๆ พร้อมอ้างตอน. **ยังไม่ได้เปิดดูคลิปวิดีโอ**. ภาพที่เปิดดูจริงมี 3 อัน: Moon (หน้าสีมังงะ), Daki obi (มังงะ + ภาพจากอนิเมะ).

| สาย | ที่ wiki บอก (ภาพในอนิเมะ) | แก้อะไร | ระดับการตรวจ |
|---|---|---|---|
| Thunder | สายฟ้าเหลือง → ฟ้าอ่อน ขอบขาว, ทิ้งรอยสายฟ้าทุกการเคลื่อนที่, ฟัน iai แนวนอนแล้วเก็บดาบ. Kaigaku = สายฟ้าดำขอบฟ้า | Dark → ฟ้าอ่อน, outline navy | wiki (อนิเมะ) |
| Wind | ลมสีเขียว **มีเส้นขีดดำ**, ทอร์นาโด, ฟันลงแนวตั้ง 4 เส้นพร้อมกัน (ท่า 2), ลมวนรอบตัว | outline เกือบดำ, เพิ่ม "4 เส้นขนาน" ในสเปก | wiki (อนิเมะ) |
| Stone | ดินน้ำตาล เศษหิน **รอยร้าวพื้น**, VFX น้อยกว่าสายอื่น, ลูกตุ้ม+ขวาน+โซ่ | เพิ่ม `stone_crack.png` | wiki (อนิเมะ) |
| Mist | หมอกฟ้าอมเขียว-ขาว, เส้นฟันสี turquoise, ท่าแทงตรง, 8 ฟันรัว, พุ่งซิกแซก | palette ใหม่ทั้งชุด | wiki (อนิเมะ) |
| Serpent | งูขาวอมม่วง, ฟันคดเคี้ยว, งูสองหัว (ท่า 4) | ตรงเดิม | wiki (อนิเมะ) |
| Sound | เส้นฟัน **อำพัน+เทอร์ควอยซ์**, ระเบิดหลายสีเหมือนพลุ, ดาบคู่หมุน | palette ชมพูเดิม **ผิด** → เปลี่ยน | wiki (อนิเมะ) |
| Insect | แมลงสีต่างกันตามท่า (ผีเสื้อ ผึ้ง แมลงปอ ตะขาบ), แทงสั้นรัว | ตรงเดิม; ท่าในอนาคตเปลี่ยนสีตามแมลง | wiki |
| Flower | กลีบขาว-ชมพู, เส้นฟันขาวไล่ชมพู, ฟันหมุน, 9 ฟันต่อเนื่อง | ตรงเดิม | wiki (อนิเมะ) |
| Love | เส้นชมพูตามทาง + **ประกายชมพูและเขียว**, ฟันแบบแส้ยาว. **หัวใจไม่มีในอนิเมะ** (คงไว้ตามที่ Tin ขอ แบบนามธรรม) | เพิ่ม accent เขียวใน spark | wiki (อนิเมะ) |
| Beast | อนิเมะ: เส้นฟัน **ขาวไล่ฟ้าอ่อน ขอบดำ** (มังงะ: เทา), ฟันกากบาท X | palette ใหม่ | wiki (อนิเมะ) |
| Sun | วงไฟต่อเนื่อง, ฟันวงกลม 360°, **มังกรเปลวสุริยะ** (ท่า Sun Halo Dragon Head), Fire Wheel ตีลังกาฟันเป็นวง | ตรงเดิม เพิ่มโน้ตมังกร | wiki |
| Moon | ฟันโค้งจันทร์เสี้ยว + **จันทร์เสี้ยวเล็กจำนวนมาก ขนาดสุ่ม เคลื่อนไม่เป็นระเบียบ**, ฟันแบบ iai, ฟันวงเลื่อยหมุน 3 วง (ท่า 10), พายุเสี้ยวรอบตัว (ท่า 5/14) | ตรงเดิม | wiki + ดูหน้าสีมังงะ. ในหน้าสีมังงะ เสี้ยวเป็นขาวอมเหลืองอ่อน; สีม่วงตาม Tin สั่ง |
| Destructive Death | คลื่นกระแทก **สีฟ้า (แฟลชแดงบางครั้ง)**, วงคลื่นกลม, Compass Needle = เกล็ดหิมะ **แดงไล่ฟ้าอ่อน** มีเลข 1-12 | teal เดิม **ผิด** → ฟ้า+แดง | wiki (อนิเมะ) |
| Cryokinesis | พัดคู่, ดอกบัวน้ำแข็ง, เศษน้ำแข็งรูปกลีบบัว, ย้อยน้ำแข็ง, เถาน้ำแข็ง, ร่างโคลนน้ำแข็งจิ๋ว, รูปปั้นโพธิสัตว์ยักษ์, **หมอกน้ำแข็ง** (ทำเป็นเกล็ด cube แทน) | ตรงเดิม | wiki |
| Blood Sickles | เคียวเลือดบิน ควบคุมได้, **โดมเคียวหมุนรอบตัว**, คลื่นวงกลมจากแขน, **กระสุนรูป X ช้า** | เพิ่มโดม + X ในสเปก | wiki |
| Obi | 8 เส้นสานกันไม่มีมุมอับ, ผ้าเป็นแผ่นยาวคมเหมือนใบดาบ. ภาพอนิเมะ: ผ้า **ชมพูอมม่วง ลายร้าว แถบทอง ดอกสีกรมท่า** | palette + ลาย band ใหม่ | wiki + ดูภาพอนิเมะ/มังงะ |
| Emotion | Sekido สายฟ้า (ไม้เท้า), Karaku พัดลม (ทิ้งหลุมรูปใบไม้), Aizetsu หอกพุ่งหลายเส้น, Urogi คลื่นเสียง, Zohakuten **ตีกลองเรียกมังกรไม้** | ตรงเดิม | wiki |
| Spatial | ดีดบิวะ → **ประตูเปิดใต้เท้า**, ห้องกลายเป็นเสายักษ์พุ่งชน, ย้ายห้อง | เพิ่มเสาพุ่งในสเปก | wiki |
| Exploding Blood | เลือดติดไฟ **ชมพูอมแดง**, ข่วนรัวจบด้วย X, เตะส้นเท้าลงพื้นมีไฟพุ่ง | ตรงเดิม | wiki |
| Vector | ลูกศรสีแดงบนฝ่ามือ, ลูกศรลากเป้าไปทิศต่างๆ, **ลูกศรพาก้อนหิน/เตมาริ** | ตรงเดิม | wiki |
| Dream | ปากบนหลังมือสั่ง "หลับ", **ตาจำนวนมากมีคันจิ "夢" ในตาดำ**, หนวดเนื้อจากพื้น | ตรงเดิม; ตาในเกมไม่ใส่คันจิ (IP) | wiki |

ข้อจำกัด: ยังไม่ได้ดูคลิปอนิเมะจริง. Moon Breathing ใน wiki อ้างแต่ตอนในมังงะ (บทที่ 165-173).

## ดูคลิปอนิเมะจริง (รอบ 3, 2026-12-03)
เปิดคลิปใน YouTube ผ่านเบราว์เซอร์บนเครื่อง Tin แล้วจับภาพเป็นช่วงๆ (ไม่ได้ดาวน์โหลด ไม่ได้ตัดคลิป ไม่ได้เอาเฟรมมาใช้). **ได้ยินเสียงไม่ได้** เห็นแต่ภาพ. ดูจากคลิปที่คนอัปโหลด (บางคลิปเป็น Crunchyroll ทางการ).

| สาย | คลิปที่ดู | ที่เห็นจริง | แก้ |
|---|---|---|---|
| Thunder | รวมท่า Thunderclap and Flash | ทางพุ่งเป็น **เส้นตรงหักมุมซิกแซก** สีเหลืองขาวหนา **มีดาวแฉกที่ทุกมุมเลี้ยว** | เพิ่ม `thunder_flare.png` วางที่จุดหักมุม |
| Wind | รวมท่า (Hashira Training) | เคียวลมเขียวสดบางโค้ง มี **เส้นดำด้านใน**; ท่า 2 = เส้นเขียวพุ่งเป็นกอเหมือนใบหญ้า | ตรง palette; spike ควรเป็นเส้นบางหลายเส้น |
| Stone | Stone Skin (S4) | โซ่เหวี่ยงเป็น **วงโค้งขาว** รอบตัว + ประกายไฟ เศษหิน สีหินแทบไม่มี | stroke ใช้ core ขาว, cube เป็นเศษหิน |
| Mist | Obscuring Clouds (S3) | ทั้งฉากถูกหมอกฟ้าเทาคลุม เส้นฟันฟ้าอ่อนเร็ว ตัวคนโผล่ออกจากหมอก | ตรง; หมอกทำเป็นก้อนบล็อกตามเดิม |
| Serpent | รวมท่า (4K) | **งูตัวใหญ่สีขาวอมม่วง มีเกล็ด ขอบดำ ตาเหลือง** พันรอบศัตรู พื้นหลังม่วงน้ำเงิน | stroke ควรมีหัวงูที่ปลาย, band ลายเกล็ด (มีแล้ว) |
| Sound | Constant Resounding Slashes | วงโค้งใหญ่ **ส้มอำพัน** จากดาบคู่หมุน มีเส้นมืดด้านใน + ฉากชมพู | ตรงกับ palette รอบ 2 |
| Insect | Butterfly Dance (S1), Shinobu vs Doma (ทางการ) | ฝูงผีเสื้อม่วงขาว; จุดแทงมีเลือดแตกเป็นแฉก; ท่าผึ้งทั้งฉากเป็น **ส้มอำพัน** | ยืนยัน: สีเปลี่ยนตามท่า |
| Love | รวมท่า (Swordsmith) | **เส้นบางมาก** ชมพูอมม่วงตามแส้ ประกายขาวที่ปลาย | palette เปลี่ยนเป็นชมพูอมม่วง, stroke บางลง |
| Beast | รวมท่า Inosuke | ลม **วนก้นหอยแบบภาพพิมพ์ญี่ปุ่น** ขาวเทา, เส้น speed line รัศมี | เพิ่ม `beast_swirl.png` |
| Sun | Tanjiro vs Upper Moon 4 | **มังกรไฟ แดง-ส้ม-เหลือง** แกนขาว, ประกายไฟชมพูส้มลอย | Dark เป็นแดง |
| Moon | ค้นแล้ว | **ยังไม่มีฉากอนิเมะทางการ** เจอแต่แฟนอนิเมชัน (เสี้ยวสีทอง/ส้ม) | คงสีม่วงตามที่ Tin สั่ง |
| Destructive Death | Tanjiro & Giyu vs Akaza (ทางการ) + thumbnail | ฉากปราสาทฟ้าเข้ม, เกล็ดหิมะเข็มทิศฟ้า, ร่างเรืองชมพูม่วงตอนพลังเต็ม | ตรงกับรอบ 2 |
| Cryokinesis | Shinobu vs Doma (ทางการ) | **ดอกบัวน้ำแข็งใหญ่ใส กลีบแหลมหลายชั้น** ฟ้าขาว พัดทองมีลาย | lotus ใหญ่ขึ้นตอน impact |
| Blood Sickles | รวมท่า Gyutaro | เส้นเลือดแดง **มีลายเซลล์ร้าวดำ** เรืองแดง, เคียวหนาแดงลายร้าว | band ใส่ลายร้าว (แก้แล้ว) |
| Obi | ภาพจาก wiki (อนิเมะ) | ผ้าชมพูม่วง ลายร้าว แถบทอง ดอกกรมท่า | ตรงกับรอบ 2 |
| Emotion | Tanjiro vs Upper Moon 4 | Zohakuten ปีกใหญ่ ฉากแดงเข้ม, กลองไม้ | ตรง |
| Spatial | thumbnail หลายคลิป | ห้องไม้ส้มอุ่น โคมแสงอำพัน มืดรอบๆ ดีดบิวะ | ตรง (palette ไม้กระดาษ) |
| Exploding Blood | S3 ep 4 | **เลือดแดงสาดก่อน** แล้วกลายเป็นไฟชมพูสดแกนขาว | Dark เป็นแดงเลือด |
| Vector | Susamaru & Yahaba fight | ลูกเตมาริสีส้มแดง ฝุ่นตลบ (ลูกศรเห็นไม่ชัดในเฟรมที่จับได้) | ตรง |
| Dream | thumbnail Enmu ฉากรถไฟ | **ตาเรืองแสงฟ้าอมเขียว**, เนื้อชมพูม่วง | เพิ่ม accent ตาดำ |

ข้อจำกัด: จับภาพเป็นช่วงๆ ไม่ได้ดูทุกเฟรม, บางคลิปติดโฆษณา, Moon ไม่มีของทางการ.

## SFX (ออกแบบจากจังหวะในคลิป + คำบรรยาย wiki)
ฉันได้ยินเสียงในคลิปไม่ได้ เลยออกแบบจาก (1) จังหวะ/น้ำหนักที่เห็นในภาพ (2) wiki ที่บรรยายเสียง (3) ไฟล์ที่มีใน `design/audio/raw/`. ทุกท่าใช้ไม่เกิน 2 เสียงซ้อนต่อ hit ตาม guide. pitch สุ่ม ±8%.

| สาย | CAST (ปล่อยท่า) | TRAVEL | IMPACT | พิเศษ |
|---|---|---|---|---|
| Thunder | `draw__320521` (ชักดาบ iai) | `ENTITY_LIGHTNING_BOLT_THUNDER` vol 0.3 pitch 1.6 | `clash__334169` + `sheath__175957` (เก็บดาบหลังฟัน) | เสียงแตกเปรี๊ยะเล็กทุกมุมเลี้ยว (`click__321083` pitch 1.8) |
| Wind | `whoosh_heavy__234547` | `swing__60024` ซ้อน 2 ครั้งห่าง 2 tick | `swing__507466` + `PLAYER_ATTACK_SWEEP` pitch 1.3 | ลมวนค้าง: `ELYTRA_FLYING` vol 0.2 |
| Stone | `rope__540266` (โซ่) | `whoosh_heavy__485279` pitch 0.7 | `boom__201571` + `body_fall__447922` | พื้นแตก: `ANVIL_LAND` pitch 0.6, shake 2.6 |
| Mist | `breath__65620` (หายใจ) | `swing__60024` เบา vol 0.5 | `stab__395373` | หายตัว: `breath__151919` pitch 1.4 |
| Serpent | `draw__423935` | `rope__664929` (เลื้อย) | `swing__507466` + `squish__159669` เบา | หัวงู: `ENTITY_SILVERFISH_AMBIENT` pitch 0.6 vol 0.3 |
| Sound | `taiko__486140` | `explosion__47252` vol 0.4 ทุก beat | `explosion__47252` + `clash__326868` | wiki: เสียงดังเหมือนฟ้าผ่า → `ENTITY_LIGHTNING_BOLT_IMPACT` pitch 1.2 |
| Insect | `draw__320521` pitch 1.2 | `swing__60024` pitch 1.5 สั้น | `stab__649982` + `AMETHYST_BLOCK_CHIME` | ปีก: `cloth__494797` pitch 1.6 |
| Flower | `draw__423935` | `swing__507466` นุ่ม | `swing__60024` + `AMETHYST_BLOCK_RESONATE` | กลีบร่วง: `bell__148849` vol 0.2 pitch 1.5 |
| Love | `whoosh_heavy__475135` pitch 1.3 | `wire__337668` / `rope__861827` (แส้) | `string__449267` + `swing__507466` | wiki: มีเสียงแมวร้อง → `ENTITY_CAT_AMBIENT` vol 0.25 นานๆ ครั้ง |
| Beast | `footstep_dash__504204` | `swing__60024` ×2 (ดาบคู่) | `squish__385966` + `flesh__321810` | คำราม: `ENTITY_RAVAGER_ROAR` pitch 1.4 vol 0.3 |
| Sun | `breath__146769` | `fire_whoosh__260554` | `fireball__431174` + `bell__131348` | มังกร: `fire_crackle__462111` loop สั้น |
| Moon | `draw__320521` (iai) | `swing__507466` pitch 0.8 | `clash__275159` + `AMETHYST_CLUSTER_BREAK` | เสี้ยวจันทร์แตก: `click__692828` pitch 1.6 รัว |
| Destructive Death | `breath__65621` | `whoosh_heavy__234547` | `boom__201571` + `PLAYER_ATTACK_KNOCKBACK` | เข็มทิศกาง: `bowl__271370` pitch 1.4 |
| Cryokinesis | `cloth__496188` (พัด) | `GLASS_BREAK` pitch 1.8 vol 0.3 | `GLASS_BREAK` + `POWDER_SNOW_BREAK` | ดอกบัวงอก: `AMETHYST_BLOCK_RESONATE` pitch 1.6 |
| Blood Sickles | `squish__495118` | `swing__60024` pitch 1.3 วน | `stab__395373` + `squish__411671` | โดมหมุน: `whoosh_heavy__485279` loop |
| Obi | `cloth__494797` | `cloth__496188` | `swing__507466` + `cloth__494797` | ผ้าหดกลับ: `paper_scroll__185051` |
| Emotion | `taiko__486140` (กลอง) | ตามท่าที่ยืม | `stick__352719` + `ENTITY_LIGHTNING_BOLT_IMPACT` เบา | มังกรไม้: `stick__72189`/`72190`/`72191` สุ่ม |
| Spatial | `string__449267` (บิวะ) pitch สุ่ม | — | `click__840321` (ประตูปิด) + `WOODEN_DOOR_OPEN` | ย้ายห้อง: `reverse__23127` |
| Exploding Blood | `drip__174718` | `drip__396484` ต่อหยด | `fireball__186932` + `fire_whoosh__171255` | เผาค้าง: `fire_crackle__186374` |
| Vector | `click__220200` | `whoosh_heavy__475135` | `PLAYER_ATTACK_KNOCKBACK` + `body_fall__321810` | เตมาริเด้ง: `stick__59988` pitch 1.4 |
| Dream | `bowl__82901` (กล่อม) | `bell__131348` vol 0.2 | `bowl__202018` + `ENTITY_ILLUSIONER_CAST_SPELL` เบา | หลับ: `breath__65620` pitch 0.7 |

ไฟล์ในตารางมีอยู่ใน `design/audio/raw/` แล้ว (ที่มาใน `design/audio/SOURCES.md`). ชื่อตัวพิมพ์ใหญ่ = เสียง vanilla Minecraft. ต้องฟังจริงก่อนใช้.

---

# A. ปราณ 12 สาย

### 1. Thunder — `thunder` (motif `bolt`)
- **Ref:** Zenitsu "Thunderclap and Flash" (Natagumo, Entertainment District) เส้นสายฟ้าซิกแซกตามทางพุ่ง, จบด้วยแฟลชเดียว. Kaigaku (Infinity Castle) สายฟ้าดำ = เก็บไว้เป็น variant.
- **Palette:** `#FFFFF4 #FFF59A #FFD91A #6EC8FF #18203A` (หางสายฟ้าเปลี่ยนเป็นฟ้าอ่อนแบบอนิเมะ)
- **Stroke:** ไม่ใช่โค้ง แต่ **เส้นตรงหักมุม** (polyline 3-5 จุด) พุ่งเร็วมาก head ไปถึงใน 3-4 tick. band มีเส้นซิกแซก dark กลาง, spikes หยักสูงต่ำไม่เท่ากัน.
- **Particle:** bolt 4 เฟรม (โผล่→แตกกิ่ง→กิ่งเต็ม→แตกเป็นจุด), spark เยอะ, cube น้อย (บาง เร็ว).
- **Event:** ANTICIPATION ประกายเล็กรอบเท้า 6 tick → CAST แฟลช + dash → TRAVEL afterimage (style 1) ตามทาง → IMPACT burst + bolt ที่เป้า → LINGER spark ไหลลงพื้น 10 tick.
- **Sound:** `ENTITY_LIGHTNING_BOLT_THUNDER` (vol ต่ำ pitch สูง) + `draw__*`/`sheath__*`. Shake 2.0 / 8 tick เฉพาะท่าหนัก.
- **Hitbox:** capsule ตามเส้นทาง dash.

### 2. Wind — `wind` (motif `blade`)
- **Ref:** Sanemi (Hashira Training) ใบมีดลมเป็นเส้นโค้งคมหลายเส้นซ้อน, ลมหมุนวงกลม.
- **Palette:** `#FFFFFF #E2FFF2 #8CF0C4 #2FB884 #06140E` (outline เกือบดำ = เส้นลมดำในอนิเมะ)
- **Stroke:** โค้งบาง (width 0.8-1.6) **หลายเส้นซ้อน 3-5 เส้น** offset กัน, spikes เอียงไปทิศเดียว (กวาด). band มีเส้นทแยง.
- **Particle:** blade 4 เฟรม = เคียวลมหมุน 90°/เฟรม. shard เร็ว. cube น้อย เน้นเส้น.
- **Event:** CAST ลมวนเท้า (ring cube เล็ก) → TRAVEL หลายเส้น → IMPACT shard กระจายแนวราบ → LINGER ใบมีดเล็กลอยวน 2-3 อัน.
- **Sound:** `swing__*`, `whoosh_heavy__*`. Shake เบา 1.6.
- **Hitbox:** sector กว้าง, ระยะไกลกว่าน้ำเล็กน้อย.

### 3. Stone — `stone` (motif `rock`)
- **Ref:** Gyomei (Hashira Training, Infinity Castle) ลูกตุ้ม+ขวานโซ่, พื้นแตก, คลื่นแรงสั่น.
- **Palette:** `#F4EFE6 #D6CBB8 #A89478 #6E5A44 #241A12`
- **Stroke:** หนา (2.5-3.0) สั้น, **cube ใหญ่ หนัก ตกเร็ว** (gravity x1.6). band เป็นแผ่นหินมีรอยร้าว, spikes เป็นก้อนเหลี่ยมขั้นบันได.
- **Particle:** rock 4 เฟรม (ก้อน→ร้าว→แตก 3→กรวด). bit = เศษหิน.
- **Event:** ANTICIPATION ยกอาวุธ 8 tick → IMPACT ring cube ใหญ่ + shard + พื้นยุบ (cube สีพื้นที่ยืน) → LINGER กรวดกลิ้ง.
- **Sound:** `boom__*`, `body_fall__*`, `ANVIL_LAND` pitch ต่ำ. Shake 2.6 / 12 (หนักสุดของชุด).
- **Hitbox:** sphereAt ที่จุดตก + ring shockwave.

### 4. Mist — `mist` (motif `cloud`)
- **Ref:** Muichiro (Swordsmith Village) ตัวหายในหมอก, ภาพติดตา, ฟันโผล่จากหมอก.
- **Palette:** `#FFFFFF #E0FBFF #9CEAF0 #3CB8C8 #0C2E36` (ฟ้าอมเขียว turquoise ตามอนิเมะ)
- **ข้อห้าม guide:** ห้าม fog นุ่ม. ทำหมอกเป็น **ก้อนบล็อกขั้นบันได มี outline** ลอยเป็นชั้นๆ. band เป็นเส้นขาดๆ (ช่วงหายช่วงโผล่) = "มองเห็นบ้างไม่เห็นบ้าง".
- **Particle:** cloud 4 เฟรม (ก้อน 3 ชิ้นเลื่อน→แยก→เหลือ 2). shard = ก้อนกลม.
- **Event:** CAST afterimage 2-3 ร่าง (style 1) → TRAVEL เส้นขาด → IMPACT burst เล็ก คมชัด → LINGER cloud block 4-6 ลอยต่ำ 20 tick แล้วแตก.
- **Sound:** `breath__*`, `swing__*` เบา. ไม่ shake.
- **Hitbox:** arc ปกติ, เส้นขาดแต่ hit ทั้งเส้น.

### 5. Serpent — `serpent` (motif `coil`)
- **Ref:** Obanai (Hashira Training, Infinity Castle) ดาบคดเคี้ยว, เส้นฟันเลี้ยวหลบสิ่งกีดขวาง.
- **Palette:** `#FFFFFF #E6E0F4 #A898D0 #6A5A9A #1A142E`
- **Stroke:** **เส้น S ยาว** (sine 2-3 ลูก) Catmull-Rom นุ่ม, width แคบ 1.0-1.4. band ลายเกล็ด, spikes คลื่น sine เรียบ (ไม่มีหนาม).
- **Particle:** coil 4 เฟรม = งูเลื้อย (phase 90°). หัวงูที่ head ของ stroke.
- **Event:** TRAVEL ยาวกว่าเฉลี่ย, head ช้าลงตอนเลี้ยว → IMPACT ไม่ระเบิด แค่ shard + coil.
- **Sound:** `swing__*` + `rope__*` (เสียงเลื้อย). ไม่ shake.
- **Hitbox:** หลาย sphere ตามเส้น S.

### 6. Sound — `sound` (motif `blast`)
- **Ref:** Tengen (Entertainment District) ดาบคู่+โซ่, ระเบิดเล็กต่อเนื่อง, "musical score" จังหวะ.
- **Palette:** `#FFFFFF #FFE6A0 #FFB43C #2EC8C0 #2A1A08` + accent `#FF6BC8` (เส้นฟันอำพัน+เทอร์ควอยซ์, พลุหลายสี)
- **Stroke:** โค้งสั้นสองเส้นสลับ (ดาบคู่), ตามทางมี **ระเบิดจุด** ทุก 1.5 block ตามจังหวะ (beat). band มีแท่งแบ่งจังหวะ, spikes เป็นกราฟ equalizer.
- **Particle:** blast 4 เฟรม (จุด→ดาว 8 แฉก→วงแหวน→เศษ). ใช้ซ้ำเป็น "พลุ".
- **Event:** CAST กลองจังหวะ → TRAVEL + blast ทุก 3 tick → IMPACT blast ใหญ่ + ring cube.
- **Sound:** `explosion__*`, `taiko__*`, `GENERIC_EXPLODE` pitch สูง. Shake 1.8 / 8.
- **Hitbox:** arc + sphere เล็กที่จุดระเบิด.

### 7. Insect — `insect` (motif `butterfly`)
- **Ref:** Shinobu (Natagumo, Infinity Castle) แทงเร็วมาก, ผีเสื้อ, พิษวิสทีเรีย.
- **Palette:** `#FFFFFF #E8F0FF #A8B8FF #6858E0 #140E3C`
- **Stroke:** **เส้นตรงสั้นพุ่ง (thrust)** width แคบมาก 0.5-0.8, spikes เป็นเข็มบาง. band มีจุดพิษเรียงกัน.
- **Particle:** butterfly 4 เฟรม (กระพือปีก). bit = เกล็ดปีก. ผีเสื้อ 2-4 ตัวบินตามทาง.
- **Event:** CAST กระโดด → TRAVEL thrust → IMPACT จุดพิษ (cube สี dark) ติดเป้า 40 tick เป็น status marker.
- **Sound:** `stab__*` + `AMETHYST_BLOCK_CHIME`. ไม่ shake.
- **Hitbox:** ray แคบ ระยะไกล.

### 8. Flower — `flower` (motif `blossom`)
- **Ref:** Kanao (Infinity Castle) กลีบดอกไม้ตามรอยฟัน, ดอกบานที่ปลาย.
- **Palette:** `#FFFFFF #FFE6F0 #F7A8C8 #C8608E #33102A`
- **Stroke:** โค้งนุ่ม width กลาง, **กลีบดอกหลุดจาก spike edge** แทน cube foam. band ลายกลีบเรียง.
- **Particle:** blossom 4 เฟรม (ตูม→บาน→หมุน→หุบ). bit = กลีบเดี่ยว ร่วงช้า (gravity 0.4).
- **Event:** IMPACT ดอกบาน 1 ดอก + กลีบ 12 → LINGER กลีบร่วง 30 tick.
- **Sound:** `swing__*` + `AMETHYST_BLOCK_RESONATE` เบา.
- **Hitbox:** arc ปกติ.

### 9. Love — `love` (motif `heart`)
- **Ref:** Mitsuri (Swordsmith Village) ดาบบางยืดหยุ่นเหมือนแส้, วาดวงโค้งยาวหลายรอบ.
- **Palette:** `#FFFFFF #FFD6F0 #FF7AD0 #D02E9A #3A0A2A` + accent เขียว `#9BE07A` (คลิป: เส้นบางชมพูอมม่วง ประกายขาวที่ปลายดาบ)
- **Stroke:** **แส้ยาวบาง (0.6-0.9) วนเป็นห่วง** 2-3 รอบ, เคลื่อนแบบ wave ไหล. band ลายเกลียวแส้, spikes ห่วงโค้ง.
- **Particle:** heart 4 เฟรม (เล็ก→ใหญ่→แตกครึ่ง→เศษ) **นามธรรม ไม่หวาน** ใช้น้อย (1-2 ต่อ impact). bit = หัวใจจิ๋ว.
- **Event:** TRAVEL แส้ไล่ปลาย (head เร็ว tail ตามช้า = ดูยืด) → IMPACT heart burst เล็ก.
- **Sound:** `rope__*`/`wire__*` (เสียงแส้) + `swing__*`.
- **Hitbox:** หลาย sphere ตามห่วง ระยะไกล.

### 10. Beast — `beast` (motif `claw`)
- **Ref:** Inosuke (Natagumo เป็นต้นไป) ดาบคู่ฟันหยัก, รอยข่วนขนานกัน, ท่าหมุน.
- **Palette:** `#FFFFFF #DDF2FF #9CCFF0 #5A8AB8 #0A0E14` (ขาวไล่ฟ้าอ่อน ขอบดำ ตามอนิเมะ)
- **Stroke:** **2-3 เส้นขนาน** (ดาบคู่ = 2, รอยข่วน = 3) สั้น หยาบ. band ฟันเลื่อย, spikes เลื่อยใหญ่.
- **Particle:** claw 4 เฟรม (รอยข่วนโผล่ทีละเส้น). shard หยาบ.
- **Event:** CAST ก้มตัว → TRAVEL ขนาน → IMPACT claw ที่เป้า + shard.
- **Sound:** `squish__*`, `flesh__*`, `swing__*`. Shake 1.6.
- **Hitbox:** box กว้าง สั้น.

### 11. Sun — `sun` (motif `disc`)
- **Ref:** Tanjiro Hinokami Kagura (Natagumo ep. Hinokami, Swordsmith Village) วงไฟสุริยะ, ไฟเป็นวงต่อเนื่อง.
- **Palette:** `#FFFFFF #FFF0A0 #FFB43C #E0300E #3A0800` (คลิป: มังกรไฟแดง-ส้ม-เหลือง แดงชัดกว่าที่คิด)
- **ต่างจาก Flame:** Flame = ไฟลุกส้มแดงตามโค้ง. Sun = **วงกลมสมบูรณ์ต่อเนื่อง + จานแสง** สว่างกว่า เหลืองทอง. spikes เป็นเปลวสูงเรียงสม่ำเสมอ, band มีจุดแสง.
- **Particle:** disc 4 เฟรม (ดวงอาทิตย์รัศมีหมุน 15°/เฟรม). bit = ember ทอง.
- **Event:** TRAVEL วงกลม 360° (style 0 ปิดวง) → IMPACT disc + ring → LINGER ember ลอยขึ้น.
- **Sound:** `fire_whoosh__*`, `bell__*` (เสียงศักดิ์สิทธิ์). Shake 2.2 / 10.
- **Hitbox:** ring/sector ตามวง.

### 12. Moon — `moon` (motif `crescent`)
- **Ref:** Kokushibo (Infinity Castle) เส้นฟันหลัก + **จันทร์เสี้ยวเล็กๆ ขนาดสุ่ม** กระจายตามเส้น, สีม่วง.
- **Palette:** `#FFFFFF #F0D9FF #C08CFF #7A3ACC #1E0A36`
- **Stroke:** โค้งกว้าง, spike edge มี crescent ลอย (ขนาดไม่เท่ากัน = เอกลักษณ์). band มีรูเสี้ยว.
- **Particle:** crescent 4 เฟรม (หมุน 90°). bit = จันทร์เสี้ยวจิ๋ว. **spawn 6-12 crescent สุ่มขนาด 0.2-0.9 ตามทาง** แต่ละอันมี hit เล็ก.
- **Event:** TRAVEL → LINGER crescent ค้าง 8 tick แล้วแตก.
- **Sound:** `draw__*` + `AMETHYST_CLUSTER_BREAK`. Shake 2.0.
- **Hitbox:** arc หลัก + sphere เล็กที่ crescent (ดาเมจน้อย).

---

# B. Blood Demon Art 9 สาย

### 1. Destructive Death — `compass` (motif `needle`)
- **Ref:** Akaza (Mugen Train, Infinity Castle) **Compass Needle** วงเกล็ดหิมะ 8 แฉกใต้เท้า, หมัดปล่อยคลื่นกระแทกเป็นเส้นแสง.
- **Palette:** `#FFFFFF #CFE8FF #4FA8FF #E0304A #0A1430` (ฟ้า + แดงแฟลช ตามอนิเมะ, แยกจากน้ำด้วยสีแดง)
- **Stroke:** ไม่ใช่โค้งดาบ — **หมัดพุ่งตรงสั้น** + ring shockwave. band มีขีด tick เหมือนเข็มทิศ, spikes เป็นเส้นขีดตั้ง.
- **Particle:** needle 4 เฟรม (ดาว 8 แฉกโต→มีวงรอบ). **ใช้เป็น decal พื้น** (โหมด stance) หมุนช้า.
- **Event:** ANTICIPATION วง needle ใต้เท้า → CAST หมัด → TRAVEL ลำแสงตรง → IMPACT ring + shard.
- **Sound:** `PLAYER_ATTACK_KNOCKBACK`, `boom__*`. Shake 1.8.
- **Hitbox:** ray ตรง + sphereAt.

### 2. Cryokinesis — `cryo` (motif `lotus`)
- **Ref:** Doma (Infinity Castle) พัดคู่, ดอกบัวน้ำแข็ง, รูปปั้นน้ำแข็ง, ผงน้ำแข็ง.
- **Palette:** `#FFFFFF #EAF8FF #A8DCF4 #5AA0D0 #102838`
- **ข้อห้าม:** ผงน้ำแข็งในอนิเมะเป็นหมอก → ทำเป็น **เกล็ด cube เล็ก มี outline** แทน.
- **Stroke:** โค้งพัด (2 เส้นสมมาตร), spikes เป็นแท่งน้ำแข็งพุ่งขึ้น, band ผิวคริสตัล.
- **Particle:** lotus 4 เฟรม (งอกจากพื้น→บาน→มีเกล็ด). bit = เกล็ดหิมะ 6 แฉก.
- **Event:** CAST พัด → TRAVEL → IMPACT lotus งอกที่เป้า + cube น้ำแข็ง (ค้าง 20 tick = slow marker) → LINGER แตกเป็นเกล็ด.
- **Sound:** `GLASS_BREAK` pitch สูง, `POWDER_SNOW_STEP`.
- **Hitbox:** sector + sphereAt ที่ lotus.

### 3. Blood Sickles — `sickle` (motif `sickle`)
- **Ref:** Gyutaro (Entertainment District) เคียวเลือดหมุนบินโค้ง, ใบเลือดแดงเข้ม.
- **Palette:** `#FFEEEE #F07A6A #C81414 #6E0606 #1A0202`
- **Stroke:** **เคียวบินหมุน (boomerang)** วิ่งโค้งออกแล้วกลับ. spikes เป็นใบโค้งงอ, band เลือดไหลมีหยด.
- **Particle:** sickle 4 เฟรม (หมุน 90°). bit = หยดเลือด.
- **Event:** CAST เหวี่ยง → TRAVEL เคียว 2 อันวนเป็นวงรี → IMPACT burst แดง → LINGER หยดเลือดตก.
- **Sound:** `swing__*` เร็ว + `squish__*`.
- **Hitbox:** sphere เคลื่อนตามเคียว (projectile).

### 4. Obi Manipulation — `obi` (motif `sash`)
- **Ref:** Daki (Entertainment District) ผ้าโอบิยาวหลายเส้นพุ่ง/ฟัน มีลายผ้า.
- **Palette:** `#FFF4F8 #E6A6C6 #B8689A #6A2A5A #1E0A1E` + accent ทอง `#E8C050` (ผ้าสีชมพูอมม่วง ลายร้าว แถบทอง ดอกสีเข้ม จากภาพอนิเมะ)
- **Stroke:** **แถบกว้างแบน (2.0) ไม่มี cube foam** แต่เป็นแถบผ้าพลิ้ว (offset sine), หลายเส้นจากตัว. band ลายข้าวหลามตัดทอ, spikes ชายผ้ารุ่ย.
- **Particle:** sash 4 เฟรม (ปลายผ้าพลิ้ว). shard = เศษผ้า.
- **Event:** TRAVEL แถบผ้ายืดออกแล้วหดกลับ (tail ไม่หาย ม้วนกลับ) → IMPACT burst ผ้า.
- **Sound:** `cloth__*` + `swing__*`.
- **Hitbox:** capsule ตามแถบ (ยาว).

### 5. Emotion Manifestation — `emotion` (motif `mask`)
- **Ref:** Hantengu (Swordsmith Village) แยกร่างตามอารมณ์: โกรธ (สายฟ้า/ไม้เท้า), สุข (พัดลม), เศร้า (หอก), สนุก (คลื่นเสียง), + มังกรไม้.
- **Palette หลัก:** `#FFF6E0 #F4D27A #C08A3A #6E4A1E #1E1208` (ไม้/ทอง)
- **ระบบ:** 1 สาย 4 อารมณ์ → mask 4 เฟรม = 4 หน้า (โกรธ/สุข/เศร้า/สนุก) ใช้เป็น **ป้ายบอกโหมด** ไม่ใช่ animation. แต่ละท่ายืม stroke ของสายอื่นแต่ tint ด้วย palette นี้: โกรธ→ทรง thunder, สุข→ทรง wind, เศร้า→thrust แบบ insect, สนุก→ring แบบ sound. มังกรไม้ = band ลายเสี้ยนไม้ + spikes กิ่งหนาม.
- **Event:** CAST mask ลอยเหนือหัว 10 tick → ท่าตามอารมณ์.
- **Sound:** `stick__*`, `taiko__*`.
- **Hitbox:** ตามท่าที่ยืม.

### 6. Spatial Manipulation — `spatial` (motif `door`)
- **Ref:** Nakime (Infinity Castle) ดีดบิวะ → ประตูโชจิเปิด/ปิด, ห้องสลับ, ย้ายคน.
- **Palette:** `#FFFDF4 #F2E6C8 #C89A5A #7A4A22 #1C0E06` (กระดาษ-ไม้)
- **Stroke:** ไม่ใช้โค้งฟัน. **ประตูบานเลื่อน (cube แผ่นบาง) เปิดที่จุดหมาย** + เส้นตาราง lattice. band ลายกรอบ lattice, spikes เป็นเสาโชจิ.
- **Particle:** door 4 เฟรม (ปิด→แง้ม→เปิด→เปิดสุด). ใช้เป็น portal.
- **Event:** ANTICIPATION ดีดบิวะ (spark ทุกจังหวะ) → CAST ประตูโผล่ใต้/ข้างเป้า → เป้าหายไป→โผล่อีกประตู.
- **Sound:** `string__*` (บิวะ) + `click__*`/`wood door`. ไม่ shake.
- **Hitbox:** ไม่ใช่ damage — box ที่ประตูสำหรับ teleport.

### 7. Exploding Blood — `bloodfire` (motif `burst`)
- **Ref:** Nezuko (Natagumo เป็นต้นไป) เลือดติดไฟสีชมพูอมแดง เผาเฉพาะอสูร.
- **Palette:** `#FFF0F6 #FFB4D8 #FF4FA0 #C8102E #2E0410` (คลิป: เลือดแดงก่อน แล้วติดไฟชมพูสด แกนขาว)
- **Stroke:** เตะ/ข่วนสั้น + **หยดเลือดตามทาง จุดไฟทีละหยด** (delay 2 tick ต่อหยด). spikes เปลวสั้นไม่เป็นระเบียบ, band หยดเลือดติดไฟ.
- **Particle:** burst 4 เฟรม (หยด→ติดไฟ→ระเบิด→ember). bit = ember ชมพู.
- **Event:** TRAVEL หยด → IMPACT ignite chain → LINGER ไฟชมพูบนเป้า 30 tick (burn marker).
- **Sound:** `drip__*` แล้ว `fireball__*`.
- **Hitbox:** sphere เล็กที่ทุกหยด.

### 8. Projectile / Vector — `vector` (motif `arrow`)
- **Ref:** Yahaba (Asakusa arc) ลูกศรเวกเตอร์บนฝ่ามือ บังคับทิศ; Susamaru ลูกเตมาริเด้ง.
- **Palette:** `#FFFFFF #FFD0DA #FF3C64 #A8123A #24020E`
- **Stroke:** **เส้นลูกศรตรง ">>>" หักมุม 90° ได้** (เวกเตอร์เปลี่ยนทิศ). band ลาย chevron, spikes หัวลูกศร.
- **Particle:** arrow 4 เฟรม = 4 ทิศ (ใช้แสดงทิศแรงบนเป้า). bit = ลูกเตมาริ (projectile ลูกบอล).
- **Event:** CAST ลูกศรโผล่บนมือ → TRAVEL projectile/เตมาริ มีหาง vector → เมื่อเลี้ยว แสดง arrow ที่มุม → IMPACT burst + knockback ตามลูกศร.
- **Sound:** `click__*` + `PLAYER_ATTACK_KNOCKBACK`.
- **Hitbox:** projectile sphere + knockback vector.

### 9. Dream Manipulation — `dream` (motif `eye`)
- **Ref:** Enmu (Mugen Train) ตาบนฝ่ามือ, "หลับไป", ภาพฝันซ้อน.
- **Palette:** `#FFFFFF #FFE0F8 #F09CE0 #A040A8 #2A0A2E` + accent ตาดำ `#5CF0E0` (คลิป: ตาเรืองแสงฟ้าอมเขียว)
- **Stroke:** **คลื่นนุ่มช้า** (sine ต่ำ), width กลาง, alpha ฝัน = กะพริบ (ไม่ใช่ blur). band ลูกตาเรียง, spikes หนวดคลื่น.
- **Particle:** eye 4 เฟรม (ปิด→ลืมครึ่ง→ลืมเต็ม→ครึ่ง). shard = ก้อนกลม (ฟองฝันแบบบล็อก ไม่ใช่ bubble).
- **Event:** CAST ตาลืมบนมือ → TRAVEL คลื่นช้า → IMPACT eye ลอยเหนือหัวเป้า + "zzz" pixel (sleep marker).
- **Sound:** `bell__*` เบา + `bowl__*` (เสียงกล่อม).
- **Hitbox:** sector กว้าง ระยะกลาง (status เป็นหลัก).

---

## ตรวจแล้ว
- palette 5 สีเท่านั้นในทุก PNG (สร้างจาก generator ไม่มีสีนอก palette)
- outline มีทุก sprite, core ขาวสว่างสุด
- spikes tile ต่อขอบซ้าย-ขวาได้ (outline แบบ wrap)
- contact sheet ทดสอบบนพื้นกลางคืน + หิมะ

## ยังไม่ทำ / ต้องทดสอบในเกม
- ยังไม่ได้ลองในเกม (ไม่มีโค้ด). ค่า width/size/timing ในเอกสารเป็นค่าเริ่มต้น ปรับตอนทำจริง.
- palette คู่ที่ใกล้กัน: Love ↔ Exploding Blood ↔ Flower (ชมพู), Moon ↔ Dream ↔ Serpent (ม่วง). แยกด้วยทรง stroke + motif แล้ว แต่ควรเช็กในเกมอีกรอบ.
- Emotion Manifestation ต้องตัดสินใจว่าจะทำ 4 ท่าแยก หรือ 1 สายสลับโหมด.
