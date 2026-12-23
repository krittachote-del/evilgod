# Evil God (Minecraft 1.20.1 Forge)

## สร้างไฟล์ .jar
- ผ่าน GitHub: อัปโหลดทุกไฟล์ (รวมโฟลเดอร์ `.github`) ขึ้น repo > แท็บ Actions > build > ดาวน์โหลด `evilgod-jar`
- บนเครื่อง: ติดตั้ง JDK 17 และ Gradle 8.8 แล้วรัน `gradle build` ไฟล์จะอยู่ใน `build/libs/`

## วิธีใช้ (ต้องเปิด cheats)
1. `/evilgod` เป็นเทพปีศาจ, `/evilgod off` กลับเป็นมนุษย์
2. กด `R` เปิดวงล้อ เลื่อนเมาส์ คลิกเลือก
3. คลิกขวาเพื่อใช้ (สกิล 1: หลังคัตซีนคลิกขวาอีกครั้งเพื่อรับดาบคู่)
4. สกิล 3/4: ใช้ซ้ำเพื่อคืนร่าง

**คำเตือน:** สกิล Lucifer ลบบล็อกและ entity ถาวรในรัศมี 48 บล็อก ให้ทดสอบในโลกใหม่
ปรับรัศมีได้ที่ `DESTROY_RADIUS` ใน `EvilGod.java`

## Epic Fight / Nightfall
ดาบใช้ชุดท่า `epicfight:sword` (ถือสองเล่มเป็นดาบคู่) ตั้งไว้ใน
`data/evilgod/capabilities/weapons/sogetsu.json`
ถ้าต้องการท่าของ Nightfall ให้เปลี่ยน `type` เป็น ID ชนิดอาวุธจากไฟล์ในโฟลเดอร์เดียวกันภายใน jar ของ Nightfall
