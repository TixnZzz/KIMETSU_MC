# Status — บริบทปัจจุบัน

ไม่ใช่ backlog งานที่ต้องทำอยู่ใน [quests/](quests/) แผนระยะยาวอยู่ที่ [../docs/ROADMAP.md](../docs/ROADMAP.md)  
อัปเดตล่าสุด: 2026-12-01 โดย Q-20261201-ai-setup (อ่านไฟล์ในเครื่อง ไม่ได้รัน build)

## โปรเจกต์
- Fabric mod `kimetsu-eternal-night`, Minecraft 1.21.10, Fabric Loader 0.20.1, Fabric API 0.138.4+1.21.10 (แหล่ง: `gradle.properties`)
- source set: `src/main` (common) และ `src/client` (client)
- สภาพ repo, Java/Gradle และความเสี่ยงที่ตรวจล่าสุด: [../docs/audit/REPOSITORY_AUDIT.md](../docs/audit/REPOSITORY_AUDIT.md) (snapshot 2026-12-01 ไม่ใช้ยืนยัน runtime ปัจจุบัน)

## Git (snapshot จาก REPOSITORY_AUDIT 2026-12-01)
- branch `main` มี 3 commit งานส่วนใหญ่ยังไม่ commit
- ไฟล์ใน `.gradle/`, `build/`, `run/` เคยถูก track (294 ไฟล์) ตอนนี้ `.gitignore` กันแล้ว แต่ต้องถอดออกจาก index ด้วยมือก่อน commit ถัดไป (ดู Q-20261201-ai-setup)
- `backup/` ยังไม่ได้ตัดสินว่าควรอยู่ใน Git หรือย้ายออก

## ข้อจำกัดที่ทราบ
- Gradle ต้องใช้ JVM 25
- `.gitignore` มี `*.zip` และ `*.jar` จากเดิม ไฟล์ `.zip` ใน `design/` จึงไม่ถูก track
