# Agent Handoff — Active Quest Board

Board คือโฟลเดอร์ [quests/](quests/) หนึ่งไฟล์ต่อหนึ่งงานที่ยังไม่ปิด งานปิดแล้วอยู่ใน [archive/quests/](archive/quests/)

## ดู Board แบบประหยัด
อ่านเฉพาะหัว สถานะ และเจ้าของของทุก Quest:

```
rg -N "^### |^- Status:|^- Owner:" Context/quests
```

แล้วเปิดเต็มเฉพาะ Quest ที่เกี่ยวข้อง หรือที่ `Files:` ทับกับงานของคุณ (`rg -N "^- Files:" Context/quests`)

## สถานะ
| สถานะ | ความหมาย |
| --- | --- |
| `active` | กำลังทำงาน |
| `waiting` | รอข้อมูล การตัดสินใจ หรือการรับช่วง |
| `blocked` | ไปต่อไม่ได้ ต้องระบุ blocker และ next action |
| `ready-to-close` | ผ่านเกณฑ์และบันทึก Log แล้ว รอผู้ใช้ยืนยันปิด |

## ตั้งชื่อ
- ID: `Q-YYYYMMDD-short-name` (ตัวเล็ก a-z 0-9 และ `-`) ตรวจว่าไม่ชนกับ `quests/` และ `archive/quests/`
- ชื่อไฟล์: `Context/quests/<Q-ID>.md`

## Template
```
### YYYY-MM-DD — Q-ID — ชื่องาน
- Status: active
- Owner: ชื่อ agent / chat หรือ thread ID ที่ทราบจริง
- Goal: ผลลัพธ์และเกณฑ์ตรวจรับ
- Files: path ที่รับผิดชอบอย่างชัดเจน ไม่ใช้คำว่า all
- Context: ลิงก์เอกสารหรือหลักฐานที่จำเป็น
- Validation: ผลตรวจจริง หรือระบุว่ายังไม่ได้ตรวจ
- Next action: ขั้นตอนถัดไปและสิ่งที่ต้องรอ
```

## รับช่วงงาน
เปลี่ยน `Owner:` เมื่อผู้ใช้สั่งให้รับช่วงเท่านั้น อ่านไฟล์ล่าสุดก่อน patch และไม่แก้ส่วนที่ไม่ใช่ของตัวเอง กติกาเต็มอยู่ที่ [Rules.md](Rules.md#หลาย-agent)

## ปิดงาน
ทำตาม [Rules.md](Rules.md#เกณฑ์จบงาน) แล้วย้ายไฟล์ไป `archive/quests/` เมื่อผู้ใช้ยืนยันเท่านั้น
