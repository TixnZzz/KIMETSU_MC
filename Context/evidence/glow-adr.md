# ADR: Glow ใน mod (ไม่พึ่ง Iris) — Q-20261210-glow-shader / T1

วันที่: 2026-12-10 · สถานะ: นำไปใช้แล้ว (compile ผ่าน ยังไม่ได้ทดสอบในเกม)

## การตัดสินใจ
ใช้ API ของ vanilla 1.21.10 (blaze3d: `TextureTarget`, `RenderPipeline`, `CommandEncoder`/`RenderPass`) กับ Fabric API `WorldRenderEvents.END_MAIN` ไม่เพิ่ม dependency

## ทำไมไม่ใช้ library
- Veil (FoundryMC): รุ่นล่าสุด 4.5.2 รองรับแค่ 1.21.1 ยังไม่มีรุ่นสำหรับ 1.21.10 (Modrinth API, ตรวจเมื่อ 2026-12-10)
- Satin (Ladysnake): รุ่นล่าสุด 3.0.0-alpha.1 รองรับแค่ 1.21.2–1.21.4 (Modrinth API, ตรวจเมื่อ 2026-12-10)
- vanilla 1.21.10 มี `RenderSystem.outputColorTextureOverride/outputDepthTextureOverride` อยู่แล้ว เลยสั่งให้ RenderType ใดก็ได้วาดลง target ของเราได้ โดยไม่ต้องใช้ mixin หรือ access widener

## วิธีทำงาน (`client/glow/GlowTarget.java`)
1. เมื่อมีการวาดลง `GlowTarget.SOURCE` ครั้งแรกในเฟรม ระบบจะปรับขนาด target เป็น 1/4 ของหน้าจอตามขนาด main target ซึ่งรองรับการ resize ไปในตัว แล้วล้าง color และ depth
2. ระหว่าง world render ให้วาด geometry ลง `SOURCE` ด้วย RenderType เดิม ระบบจะส่งทุก draw ไปลง glow target
3. ใน phase หลัง default ของ END_MAIN ระบบจะ flush buffer แล้วรัน pass ต่อไปนี้
   - down: 1/4 → 1/8, 5 taps (`shaders/core/glow_down.fsh`)
   - up: 1/8 → 1/4, 8 taps (`shaders/core/glow_up.fsh`)
   - composite: 1/4 → main แบบ additive (ONE, ONE) ไม่เขียน alpha โดยใช้ `minecraft:core/blit_screen`
4. ถ้าเฟรมนั้นไม่มีใครส่ง glow เข้ามา จะไม่รัน pass ไหนเลยและไม่เสียต้นทุน

ปรับคุณภาพได้ด้วย `GlowTarget.SCALE = 4` (Low) ซึ่งตอนนี้เป็นค่าคงที่ ยังไม่มีหน้า config

## ประมาณต้นทุนบน Intel UHD 620 ที่ 1080p (ประมาณการ ยังไม่ได้วัดจริง)
| pass | พิกเซล | taps | ประมาณ |
|---|---|---|---|
| clear 480×270 (+depth) | 130k | – | ~0.02 ms |
| วาด glow geometry ที่ 1/4 | ≤130k | 1 | ~0.03–0.1 ms |
| down → 240×135 | 32k | 5 | ~0.02 ms |
| up → 480×270 | 130k | 8 | ~0.05–0.08 ms |
| composite 1920×1080 additive | 2.07M | 1 | ~0.2–0.3 ms (ติด bandwidth) |
| **รวม** | | | **~0.35–0.5 ms** ต่ำกว่าเพดาน 1.5 ms |

ฝั่ง CPU มีต้นทุนเพิ่มจากการเขียน vertex ของแถบ glow ซ้ำอีกชุด

## ความเสี่ยง
- **มองทะลุกำแพง:** glow target ไม่มี depth ของโลก จึงเห็นแสงเรืองผ่านบล็อกได้ ถ้าต้องแก้ต้อง downsample depth ของโลกมาใช้
- **Sodium:** ไม่น่ามีผล เพราะเราไม่ได้แตะ chunk render ส่วน END_MAIN ยังเป็นของ Fabric API
- **Iris (shaderpack เปิด):** Iris เปลี่ยน pipeline และ target ของโลก composite อาจไปลง target ที่ไม่ใช่ภาพสุดท้าย หรือซ้อนกับ bloom ของ pack ทำให้สว่างเกิน ควรปิด glow เมื่อ shaderpack ทำงาน (ยังไม่ได้ทำ)
- **Fabulous graphics:** composite ลง main ก่อนที่ transparency post chain จะผสมชั้นโปร่งใสกลับมา น้ำหรือกระจกจึงอาจทับ glow บางส่วน ยังไม่ได้ทดสอบ
- **Resize หรือ fullscreen:** ระบบปรับขนาดตอน submit ครั้งแรกของเฟรม ตามขนาด main target
- **Output override เป็นค่า global:** ระบบตั้งและคืนค่ารอบทุก `getBuffer`/`endBatch` ของ SOURCE ถ้าโค้ดอื่นใช้ override ซ้อนกันในจังหวะเดียวกัน ระบบจะคืนค่าเดิมให้

## GlowTarget API — วิธีใช้
เรียกระหว่าง world render ใน END_MAIN หรือก่อนหน้านั้น แล้ววาดตามปกติ ระบบจะ blur และ composite ให้เอง

```java
import com.kimetsu.eternalnight.client.glow.GlowTarget;

WorldRenderEvents.END_MAIN.register(ctx -> {
    // วาดลง glow อย่างเดียว
    VertexConsumer vc = GlowTarget.SOURCE.getBuffer(RenderType.energySwirl(tex, 0, 0));
    vc.addVertex(matrix, x, y, z).setColor(r, g, b, 1f).setUv(u, v)
      .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);

    // หรือวาดทั้งภาพหลักและ glow ด้วย vertex ชุดเดียวกัน (แบบที่ WaterRibbonRenderer ใช้)
    VertexConsumer both = VertexMultiConsumer.create(ctx.consumers().getBuffer(type),
            GlowTarget.SOURCE.getBuffer(type));
});
```
กติกา: ใช้ VertexConsumer ให้เสร็จก่อนเรียก `SOURCE.getBuffer` ด้วย RenderType อื่น เพราะการเปลี่ยน type จะ flush batch ก่อนหน้า

## ColoredLight pass (`client/light/ColoredLightPass.java`)
วันที่: 2026-12-10 · สถานะ: compile ผ่าน (`./gradlew compileClientJava`) ยังไม่ได้ทดสอบในเกม

เป้าหมาย: ตอนใช้สกิลในที่มืด พื้น กำแพง ผู้เล่น และม็อบรอบ ๆ จะสว่างเป็นสีของพลังนั้น ทำเป็น post pass ล้วน ไม่แตะ lightmap ไม่ rebuild chunk จึงใช้กับ Sodium ได้

### วิธีทำงาน
1. `SkillLights.tick()` ถูกเรียกทุก client tick (`END_CLIENT_TICK`) จาก `ColoredLightPass.register()`
2. END_MAIN phase `kimetsu-eternal-night:colored_light` เรียงไว้หลัง default และก่อน `glow_composite` แสงจึงลงภาพก่อน glow
3. ถ้า `SkillLights.isEmpty()` หรือไม่มีแสงที่ strength > 0 จะ return ทันที ไม่มี pass และไม่มีต้นทุน
4. เลือกแสงที่ใกล้กล้องที่สุดตามคุณภาพ เขียนลง UBO `SkillLightData` (std140: `InvView` mat4, `Info`, `LightPos[8]`, `LightColor[8]`) ผ่าน `Std140Builder` และ `CommandEncoder.writeToBuffer` ใช้ GpuBuffer เดียวที่มี `USAGE_UNIFORM|USAGE_COPY_DST` ตามแบบ `GlobalSettingsUniform`
5. pass แสง (`shaders/core/skill_light.vsh/.fsh`) วาดลง target ความละเอียดต่ำ
   - bind UBO `Projection` ของ vanilla (`RenderSystem.getProjectionMatrixBuffer()` ใน END_MAIN ยังเป็น perspective ของโลก รวม view bobbing) vertex shader คำนวณ `InvView * inverse(ProjMat)` ครั้งเดียวต่อ vertex
   - อ่าน depth ของ main target แล้วสร้างตำแหน่งแบบ camera-relative (view ของ 1.21.10 คือ `rotation(conj(camera.rotation()))` ตรวจจาก bytecode ของ `GameRenderer`)
   - normal ได้จาก `cross(dFdx(pos), dFdy(pos))` แล้วกลับด้านให้หันเข้ากล้อง ใช้ N·L แบบ wrap 0.15 ด้านหลังของพื้นผิวจึงไม่ได้แสง
   - falloff `(1 - d/r)^2` × สี × `strength(pt)`
   - น้ำหนักความมืด `(1 - lum)^2` จากสีฉาก 4 จุด ทำให้กลางวันไม่ขาวโพลน และคูณ hue ของฉากครึ่งหนึ่ง (`mix(1, tint, 0.5)`) ให้บล็อกยังเห็นสีเนื้อเดิม
6. composite แบบ additive (ONE, ONE) ผ่าน `minecraft:core/blit_screen` ขึ้น main และไม่เขียน alpha

### คุณภาพ (`ColoredLightPass.QUALITY`, ค่าคงที่ ไม่มี UI)
| ระดับ | ขนาด target | แสงสูงสุด |
|---|---|---|
| Low (ค่าเริ่มต้น) | 1/4 จอ | 4 |
| Mid | 1/2 จอ | 6 |
| High | 1/2 จอ | 8 |

### ประมาณต้นทุนบน Intel UHD 620 ที่ 1080p (ประมาณการ ยังไม่ได้วัดจริง)
| pass | Low | Mid/High |
|---|---|---|
| แสง (1 depth + 4 color taps + loop แสง) | 480×270 ~0.05–0.1 ms | 960×540 ~0.2–0.35 ms |
| composite 1920×1080 additive | ~0.2–0.3 ms | ~0.2–0.3 ms |
| **รวมแสง** | **~0.25–0.4 ms** | **~0.4–0.65 ms** |
| **รวมกับ glow (~0.35–0.5 ms)** | **~0.6–0.9 ms** | **~0.75–1.15 ms** |

ทุกระดับอยู่ใต้เพดาน 1.5 ms ฝั่ง CPU ต่อเฟรมมีแค่ sort ≤64 แสงและเขียน UBO 336 ไบต์

### ข้อจำกัด
- **แสงทะลุกำแพงบางส่วน:** ไม่มี shadow ถ้ากำแพงอยู่ระหว่างแสงกับพื้นผิวที่หันเข้าหาแสง พื้นผิวนั้นยังได้แสง N·L ตัดได้เฉพาะด้านหลัง
- **ขอบวัตถุ:** normal จาก derivative ที่ความละเอียด 1/4 จะเพี้ยนตรงขอบ depth อาจเห็นขอบแสงหยาบหรือเป็นขั้นเล็กน้อย
- **albedo เป็นการประมาณ:** ใช้สีฉากหลังจากจัดแสงแล้ว จุดที่มืดสนิทจึงได้แสงเกือบแบน ไม่เห็นลายเท็กซ์เจอร์ชัด
- **โปร่งใสและ Fabulous:** น้ำ กระจก และ particle ที่ไม่เขียน depth จะได้แสงตามพื้นที่อยู่ด้านหลัง ส่วนโหมด Fabulous ยังไม่ได้ทดสอบ
- **Iris (shaderpack เปิด):** ยังไม่ได้ปิดให้อัตโนมัติ ความเสี่ยงเหมือน glow
- **ค่าสี:** target เป็น RGBA8 ผลรวมแสงจึงถูกตัดที่ 1.0 ต่อพิกเซล

## ผลวัดและการทดสอบ (2026-12-10 รอบ 4)
- เครื่องนี้: NVIDIA RTX 4060 (ไม่ใช่ UHD 620) หน้าต่าง runVfx 854x480, เปิดตัววัดด้วย `-Dkimetsu.gputime=true` (ใส่ผ่าน JAVA_TOOL_OPTIONS ได้): LOW สูงสุด ~0.19 ms ตอนมีแสง 2–4 ดวง, HIGH ~0.33 ms, ไม่มีสกิล ~0.004 ms. ตัวเลข UHD 620/1080p ยังไม่ได้วัด
- Fabulous: ภาพไม่พัง (runVfx graphicsMode:2)
- คำสั่ง harness ที่ใช้ท่าได้: setup ต้องมี `item replace entity @s weapon.mainhand with kimetsu-eternal-night:nichirin_sword` (มนุษย์) หรือ `kimetsu create demon;kimetsu art grant @s bloodfire` (อสูร)
