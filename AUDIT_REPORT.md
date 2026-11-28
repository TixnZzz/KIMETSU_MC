# KIMETSU Repository Audit

วันที่ตรวจ: 2026-11-28
ขอบเขต: ตรวจ baseline ตาม `KIMETSU_AGENT_FIRST_TASK.md`; ยังไม่แก้ gameplay

## สรุป

- โปรเจกต์กำหนด Minecraft 1.21.10, Fabric Loader 0.20.1, Fabric API 0.138.4+1.21.10, Gradle 9.8.2 และ Java compile target 21
- Gradle JVM ต้องเป็น Java 25 ตามข้อกำหนด Loom และ workflow; เครื่องนี้มี JDK 25 แต่ `PATH` ปัจจุบันเลือก Java 21
- mod ID และ entrypoint ตรงกับ Loom registration และ package/source set ที่พบ
- Build ยังไม่ผ่าน: `CharacterProfile.java` มีคลาส `CharacterCommands` ซ้ำและไม่มี `CharacterProfile`; จึงยังยืนยันการโหลด mod หรือเปิด client ไม่ได้
- ไม่พบ `.git` ใน `D:\Project\KIMETSU`; จึงอ่าน branch และ working tree status ไม่ได้

## ค่าที่ตรวจจากไฟล์จริง

| รายการ | ค่าปัจจุบัน |
| --- | --- |
| Minecraft | 1.21.10 (`gradle.properties`) |
| Fabric Loader | 0.20.1 (`gradle.properties`) |
| Fabric API | 0.138.4+1.21.10 (`gradle.properties`) |
| Fabric Loom | 1.19-SNAPSHOT; resolve เป็น 1.19.6 (`build.gradle`, build output) |
| Gradle wrapper | 9.8.2 (`gradle/wrapper/gradle-wrapper.properties`) |
| Java compile target | 21 (`build.gradle`, `fabric.mod.json`) |
| Java runtime ที่ใช้โดยปริยาย | Temurin 21.0.13.1 |
| Java runtime ที่ใช้ตรวจ build รอบสอง | Temurin 25.0.5.1 |
| mod ID | `kimetsu-eternal-night` ตรงกันใน `fabric.mod.json`, Loom `mods {}` และ `MOD_ID` |
| source sets | `main` และ `client`; Loom split source sets และผูกทั้งสองกับ mod เดียวกัน |

Common entrypoint `com.kimetsu.eternalnight.KIMETSUETERNALNIGHT` อยู่ใน `src/main/java`; client entrypoint `com.kimetsu.eternalnight.client.KIMETSUETERNALNIGHTClient` อยู่ใน `src/client/java`. Mixin ฝั่ง client อยู่ใน client source set และ common mixin อ้างอิง `MinecraftServer` เท่านั้น.

## ผลคำสั่ง

- `gradlew.bat --version` ด้วย PATH เริ่มต้น: Gradle 9.8.2, JVM 21.0.13.1
- `gradlew.bat build` ด้วย JVM 21: หยุดตอน resolve Loom เพราะ Loom 1.19.6 ต้องการ JVM 25 ขึ้นไป
- `gradlew.bat --version` ด้วย `JAVA_HOME` ชี้ JDK 25: ยืนยัน Gradle 9.8.2 และ JVM 25.0.5.1
- `gradlew.bat build` ด้วย JDK 25: compile ไม่ผ่าน มี 14 errors ที่เกิดจาก `CharacterProfile.java` ซึ่งประกาศ `public final class CharacterCommands` ใน package `com.kimetsu.eternalnight.command`; ทำให้ซ้ำกับ `command/CharacterCommands.java` และไม่มีคลาส `CharacterProfile` ตามที่ storage/command อ้างถึง
- `gradlew.bat runClient`: ยังไม่ได้รัน เพราะ compile ล้มเหลวก่อน และยังยืนยัน mod initialization ไม่ได้
- Git: `git rev-parse --is-inside-work-tree` แจ้งว่าไม่ใช่ Git repository; branch/status ตรวจไม่ได้

## ข้อสังเกตและความเสี่ยง

- `KIMETSUETERNALNIGHT.onInitialize()` ยังเป็น Fabric template และไม่ได้เรียก `CharacterCommands.register()`; command จึงยังไม่เชื่อมกับ entrypoint แม้แก้ compile แล้ว
- มี `ExampleMixin` และ `ExampleClientMixin` จาก template ที่ยังไม่ทำงานใด ๆ
- `README.md` ยังเป็นข้อความ setup จาก Fabric template
- มี source สำหรับ character/storage/commands อยู่แล้ว แต่ storage ใช้ static mutable state และไฟล์ข้อมูลยังไม่มี schema version, backup หรือ migration ตามแนวทางใน brief
- `.gitignore` กัน `.gradle/`, `build/`, `.idea/` และ `run/`; รายการเหล่านี้มีอยู่ในโฟลเดอร์และเป็นข้อมูลในเครื่องที่ถูก ignore
- ขนาดแผนที่ 10,000 × 10,000 blocks ยืนยันจาก Project Brief เท่านั้น; ไม่พบการตั้งค่าแผนที่ในไฟล์ที่ตรวจ

## ขั้นตอนถัดไปที่เล็กที่สุด

หลังเจ้าของรับทราบผล audit ให้แก้ `CharacterProfile.java` ให้เป็น model ที่ไฟล์อื่นคาดหวัง พร้อมกำหนดขอบเขตของงาน Character Domain Foundation ตาม brief; จากนั้น build ด้วย JDK 25 แล้วจึงลอง `runClient` เพื่อตรวจการ initialize. ยังไม่มีการแก้โค้ด gameplay ในรอบ audit นี้.
