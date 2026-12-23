# Evil God (evilgod) v0.1.0 : Forge 1.20.1

โปรเจกต์นี้เป็น repo พร้อมใช้ของมอด วางทั้งหมดที่รากของ repo ได้เลย (มี build.gradle, gradlew, src/ และ .github/ อยู่ระดับเดียวกัน)

## Build
- ใน GitHub: push ขึ้น repo แล้วดูผลที่แท็บ Actions ไฟล์ jar อยู่ในส่วน Artifacts ชื่อ `evilgod-jar`
- ในเครื่อง: `./gradlew build` (Windows ใช้ `gradlew.bat build`) ไฟล์อยู่ที่ `build/libs/`

## ทดสอบในเกม
1. `./gradlew runClient` (ต้องใช้ JDK 17)
2. วาง Epic Fight และ EpicFight NightFall (เวอร์ชันที่ตรงกับ Forge 1.20.1) ไว้ในโฟลเดอร์ `run/mods/`
3. เข้าโลก แล้วพิมพ์ `/evilgod`

## การใช้งาน
- `/evilgod` เปิด/ปิดโหมดเทพปีศาจ
- กด **G** เปิดวงล้อสกิล ลากตรงกลางเพื่อย้ายวง ชี้เพื่อเลือก แล้วคลิกขวาเพื่อใช้
- สกิล 1 Sogetsu: วงเวทย์แดง แล้วดาบคู่ลอยขึ้นมา คลิกขวาเพื่อรับพลังและดาบ
- สกิล 2 Lucifer: ท้องฟ้าแดง แล้ว Lucifer ลงมา อมตะ ลบบล็อกและสิ่งมีชีวิตในรัศมี
- สกิล 3 ครึ่งปีศาจ: ปีก 4 ข้างขวา หัวใจถูกแทนด้วย ∞ ไม่โดนดาเมจ ตีครั้งเดียวลบเป้าหมาย
- สกิล 4 เทพปีศาจ: เพิ่มปีก 4 ข้างซ้าย หัวใจแสดงเป็น Ω∞ วงแหวนทองบนหัว
- ดาบ Sogetsu: `/give @s evilgod:sogetsu_right` และ `/give @s evilgod:sogetsu_left`

## ค่าที่ปรับได้ (ในโค้ด)
- `LuciferEntity.LIFETIME` อายุของ Lucifer (ค่าเริ่มต้น 2 นาที)
- `LuciferEntity.ERASE_RADIUS` รัศมีการลบ (ค่าเริ่มต้น 10 บล็อก)
- `LuciferEntity.ERASE_PLAYERS` ลบผู้เล่นคนอื่นหรือไม่ (ค่าเริ่มต้น true)
- `SkillHandler.Skill` คูลดาวน์ของแต่ละสกิล

## ยังไม่ทำ
- สกิล 5-7
- การเชื่อมท่าต่อสู้ของ Epic Fight กับดาบ Sogetsu
- โมเดลทั้งหมดสร้างจากรูปทรงในโค้ด (ปีก ดาบ Lucifer) ถ้าต้องการโมเดลแกะละเอียดกว่านี้ ต้องทำใน Blockbench
