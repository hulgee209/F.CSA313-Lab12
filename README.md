# Лаб 12 — Загварт суурилсан тест ба мини model checker

F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)

- **Нэр:** Э.Батхүлэг
- **Оюутны код:** B232270040

### `java -version`

```
java version "23.0.2" 2025-01-21
Java(TM) SE Runtime Environment (build 23.0.2+7-58)
Java HotSpot(TM) 64-Bit Server VM (build 23.0.2+7-58, mixed mode, sharing)
```

### `mvn -version`

```
Apache Maven 3.9.16 (2bdd9fddda4b155ebf8000e807eb73fd829a51d5)
Maven home: D:\apache-maven-3.9.16-bin\apache-maven-3.9.16
Java version: 23.0.2, vendor: Oracle Corporation, runtime: D:\java
Default locale: en_US, platform encoding: UTF-8
OS name: "windows 11", version: "10.0", arch: "amd64", family: "windows"
```

Орчин: Windows 11 + Git Bash (`tee` нь UTF-8 бичдэг тул `results/` дахь бүх файл текст).
`pom.xml`-д `maven.compiler.release=17` тул JDK 23 дээр Java 17 bytecode үүснэ.

---

## Хэсэг A — FSM (Mermaid)

Спецификаци: `src/main/java/mn/edu/must/sqat/GumballMachine.java` файлын толгойн тайлбар.
Шошго нь лекцийн `event [guard] / activity (буцаах утга)` хэлбэртэй. Өөр рүүгээ буцах (self-loop) шилжилтүүдийн `(false)`-тай нь
үл тоомсорлогдох event-үүд (төлөв, үлдэгдэл өөрчлөгдөхгүй).

```mermaid
stateDiagram-v2
    direction LR
    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]
    IDLE --> READY : T1 insertCoin / hasCoin=true (true)
    READY --> IDLE : T6 ejectCoin / зоос буцаана (true)<br/>T7 turnCrank [gumballs > 1] / бохь гаргана (true)
    READY --> READY : T5 insertCoin / илүү зоос буцаана (false)<br/>T9 refill(n) [n > 0] / gumballs+=n (true)
    READY --> SOLD_OUT : T8 turnCrank [gumballs == 1] / бохь гаргана (true)
    SOLD_OUT --> SOLD_OUT : T10 insertCoin / зоос буцаана (false)<br/>T11 ejectCoin (false)<br/>T12 turnCrank (false)
    SOLD_OUT --> IDLE : T13 refill(n) [n > 0] / gumballs+=n (true)
    IDLE --> IDLE : T2 ejectCoin (false)<br/>T3 turnCrank (false)<br/>T4 refill(n) [n > 0] / gumballs+=n (true)
```

- Нийт **13 шилжилт** (IDLE 4, READY 5, SOLD_OUT 4) + **эхлэлийн 2**. 3 төлөв × 4 event = 12; READY + turnCrank нь
  guard-аараа (`[gumballs > 1]` → IDLE, `[gumballs == 1]` → SOLD_OUT) хоёр өөр шилжилт болж 13 болно.
- `refill(n) [n <= 0]` — аль ч төлөвт `false` буцааж, юу ч өөрчлөхгүй (T0 — диаграмд зураагүй, хүснэгтэд нэг мөрөөр).
- Mermaid нэг төлөвийн хос (эх, очих) дээр нэгээс олон ирмэгийг давхцуулж нэгийг л харуулдаг тул ижил хос
  төлөвийн шилжилтүүдийг (IDLE→IDLE: T2–T4, READY→READY: T5, T9, READY→IDLE: T6, T7, SOLD_OUT→SOLD_OUT: T10–T12)
  нэг ирмэг дээр мөр мөрөөр (`<br/>`) бичсэн — шилжилт бүр өөрийн T-дугаартай харагдана.

---

## Хэсэг B — Шилжилтийн 100% хамралттай тестүүд

Тест файл: `src/test/java/mn/edu/must/sqat/GumballMachineTest.java`. Шилжилт бүрд тусдаа, нэрэндээ шилжилтээ
агуулсан НЭГ тест; тест бүр богино бэлтгэл (`idle(n)`, `ready(n)`, `soldOut()`) → event → assert (очих төлөв,
буцаах утга, үлдэгдэл / dispensed).

| № | Эх төлөв | Event | Guard | Очих төлөв | Буцаах | Тестийн нэр |
|---|---|---|---|---|---|---|
| S1 | [*] | `new GumballMachine(n)` | n > 0 | IDLE | — | `init_positiveGumballs_startsIdle` |
| S2 | [*] | `new GumballMachine(n)` | n == 0 | SOLD_OUT | — | `init_zeroGumballs_startsSoldOut` |
| T1 | IDLE | `insertCoin` | — | READY | true | `t1_idle_insertCoin_goesReady` |
| T2 | IDLE | `ejectCoin` | — | IDLE | false | `t2_idle_ejectCoin_ignored` |
| T3 | IDLE | `turnCrank` | — | IDLE | false | `t3_idle_turnCrank_ignored` |
| T4 | IDLE | `refill(n)` | n > 0 | IDLE | true | `t4_idle_refill_staysIdleAddsGumballs` |
| T5 | READY | `insertCoin` | — | READY | false | `t5_ready_insertCoin_ignoredExtraCoinReturned` |
| T6 | READY | `ejectCoin` | — | IDLE | true | `t6_ready_ejectCoin_goesIdle` |
| T7 | READY | `turnCrank` | gumballs > 1 | IDLE | true | `t7_ready_turnCrank_moreThanOne_goesIdle` |
| T8 | READY | `turnCrank` | gumballs == 1 | SOLD_OUT | true | `t8_ready_turnCrank_lastOne_goesSoldOut` |
| T9 | READY | `refill(n)` | n > 0 | READY | true | `t9_ready_refill_staysReadyAddsGumballs` |
| T10 | SOLD_OUT | `insertCoin` | — | SOLD_OUT | false | `t10_soldOut_insertCoin_ignoredCoinReturned` |
| T11 | SOLD_OUT | `ejectCoin` | — | SOLD_OUT | false | `t11_soldOut_ejectCoin_ignored` |
| T12 | SOLD_OUT | `turnCrank` | — | SOLD_OUT | false | `t12_soldOut_turnCrank_ignored` |
| T13 | SOLD_OUT | `refill(n)` | n > 0 | IDLE | true | `t13_soldOut_refill_goesIdle` |
| T0 | дурын | `refill(n)` | n <= 0 | (өөрчлөлтгүй) | false | `t0_refill_nonPositive_ignoredInEveryState` |

13 шилжилт + эхлэлийн 2 бүгд тусдаа тесттэй → **шилжилтийн хамралт 100% (15/15)**, нэмээд T0.

```bash
mvn clean test 2>&1 | tee results/mvn-test-B.txt
```

[results/mvn-test-B.txt](results/mvn-test-B.txt):

```
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

**Юу батлав / юу баталж чадахгүй вэ.** 16 тест бүгд ногоон: энэ нь FSM-ийн шилжилт бүр ДОР ХАЯЖ НЭГ удаа, тухайн
бэлтгэлийн нөхцөлд, спецификацийн дагуу зөв төлөв, буцаах утга, үлдэгдэл өгч байгааг баталж байна. Гэхдээ тест бүр
зөвхөн өөрийн assert хийсэн талбаруудыг (state, буцаах утга, gumballs, dispensed) шалгадаг бөгөөд `hasCoin` гэх мэт
бусад талбар болон шилжилтүүдийг ДАРААЛУУЛАН хийхэд (жишээ нь T8-ын дараа T13) инвариантууд хадгалагдах эсэхийг
баталж чадахгүй. Шилжилтийн хамралт 100% нь "алдаагүй" гэсэн үг биш — тест зөвхөн бидний сонгосон богино замуудыг л үздэг.

---

## Хэсэг C — Мини bounded model checker

Файл: `src/test/java/mn/edu/must/sqat/ExplorerTest.java` — JUnit тест (`mvn test`-ээр ажиллана).

- Event: `insertCoin`, `ejectCoin`, `turnCrank`, `refill(2)`; эхний бохь `{0, 1, 3}`; гүн 0..5.
- **Iterative deepening:** гадна давталт нь гүн (0, 1, 2, …), дотор нь тухайн урттай БҮХ 4^гүн дарааллыг (4-тийн
  тооллын системийн код) гүйцэтгэнэ — тиймээс ЭХНИЙ олдсон зөрчил нь ХАМГИЙН БОГИНО сөрөг жишээ.
- Дараалал бүрийн төгсгөлд I1–I3-ийг шалгаж, зөрчил олдсон ч хайлтыг ЗОГСООХГҮЙ — нийт ба зөрчилтэй дарааллыг тоолно.
- Төгсгөлд `assertEquals(4095, total)` ба `assertEquals(0, violations)` — зөрчил байвал тест УНАНА.

```bash
mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-bug.txt
```

[results/checker-bug.txt](results/checker-bug.txt):

```
depth 0:    3 sequences checked,    0 violating
depth 1:   12 sequences checked,    0 violating
depth 2:   48 sequences checked,    1 violating
depth 3:  192 sequences checked,    7 violating
depth 4:  768 sequences checked,   35 violating
depth 5: 3072 sequences checked,  153 violating
=== Bounded model checker (depth 0..5, initial gumballs {0,1,3}, events [insertCoin, ejectCoin, turnCrank, refill(2)]) ===
TOTAL sequences checked: 4095 (non-empty: 4092)
VIOLATING sequences: 196
SHORTEST counterexample: initialGumballs=1, sequence=[insertCoin, turnCrank] (length 2)
    violated: [I3 hasCoin == true <=> state == READY]
    final: state=SOLD_OUT, hasCoin=true, gumballs=0, dispensed=1
[ERROR] Tests run: 1, Failures: 1, Errors: 0, Skipped: 0
[INFO] BUILD FAILURE
```

- Нийт **4095** дараалал (1365 × 3 эхлэл; хоосныг тооцохгүй бол 4092) шалгагдсан, үүнээс **196** нь зөрчилтэй.
- **Хамгийн богино сөрөг жишээ (урт 2):** `new GumballMachine(1)` → `insertCoin` → `turnCrank`.
  Үр дүн: `state=SOLD_OUT, hasCoin=true, gumballs=0` — **I3** (`hasCoin <=> state == READY`) зөрчигдсөн:
  машин дууссан мөртлөө зоос "дотроо" үлдсэн гэж үзэж байна.

**Хэсэг B яагаад алдсан бэ?** Яг энэ дарааллыг Хэсэг B-ийн `t8_ready_turnCrank_lastOne_goesSoldOut` тест ГҮЙЦЭТГЭДЭГ
(`ready(1)` + `turnCrank`), гэхдээ тэр нь зөвхөн очих төлөв (`SOLD_OUT`), буцаах утга, `gumballs`, `dispensed`-ийг шалгаад
`hasCoin`-ийг огт assert хийдэггүй — тиймээс шилжилт "хамрагдсан" ч алдаа баригдсангүй. Checker харин тодорхой
талбар биш, бүх төлөвийн хувьд үнэн байх ёстой ИНВАРИАНТЫГ шалгадаг тул хэн ч assert бичихээ мартсан талбарын
алдааг ч барьж чадсан.

---

## Хэсэг D — Алдааг засах ба дахин баталгаажуулах

### Алдааны шинжилгээ

Сөрөг жишээний төгсгөлийн төлөв `SOLD_OUT, hasCoin=true` нь `turnCrank()`-ийн **сүүлийн бохь** салаанд `hasCoin`
талбар "мартагдсаныг" харуулна: `gumballs > 0` салаа нь `hasCoin = false` хийдэг, харин `else` (SOLD_OUT руу орох)
салаа нь зөвхөн `state`-ийг өөрчлөөд зоосыг цэвэрлэдэггүй. Үр дагавар нь зөвхөн I3 биш: дараа нь `refill(2)` хийхэд
машин `IDLE, hasCoin=true` болж (зоосгүй төлөвт зоостой), checker-ийн гүн 3–5 дээрх олон зөрчил (196) бүгд энэ нэг
мартагдсан мөрөөс гарсан.

### D1 — Регресс тест (засварын ӨМНӨ улаан)

Хамгийн богино сөрөг жишээг `GumballMachineTest`-д энгийн JUnit тест болгож нэмсэн:

```java
@Test
void regression_lastGumball_insertCoin_turnCrank_clearsCoin() {
    GumballMachine m = new GumballMachine(1);
    assertTrue(m.insertCoin());
    assertTrue(m.turnCrank());
    assertEquals(State.SOLD_OUT, m.getState());
    assertEquals(0, m.getGumballs());
    assertFalse(m.hasCoin(), "I3: no coin may remain in SOLD_OUT");
}
```

```bash
mvn test -Dtest=GumballMachineTest 2>&1 | tee results/mvn-test-regression-red.txt
```

[results/mvn-test-regression-red.txt](results/mvn-test-regression-red.txt):

```
[ERROR]   GumballMachineTest.regression_lastGumball_insertCoin_turnCrank_clearsCoin:202 I3: no coin may remain in SOLD_OUT ==> expected: <false> but was: <true>
[ERROR] Tests run: 17, Failures: 1, Errors: 0, Skipped: 0
[INFO] BUILD FAILURE
```

Регресс тест УЛААН — алдаа бодитоор давтагдаж байна (бусад 16 тест ногоон хэвээр).

### D2 — Засвар (`src/main` зөвхөн энэ commit-д өөрчлөгдсөн)

```diff
@@ -60,8 +60,8 @@ public class GumballMachine {
         if (state != State.READY) return false;
         gumballs--;
         dispensed++;
+        hasCoin = false;          // зоос бохь гаргахад зарцуулагдана — аль ч очих төлөвт (I3)
         if (gumballs > 0) {
-            hasCoin = false;
             state = State.IDLE;
         } else {
             state = State.SOLD_OUT;
```

`hasCoin = false`-г салааны гадна гаргаснаар бохь гарсан бүх тохиолдолд (IDLE ч, SOLD_OUT ч) зоос зарцуулагдана.

```bash
mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-clean.txt
mvn clean test 2>&1 | tee results/mvn-test-final.txt
```

[results/checker-clean.txt](results/checker-clean.txt):

```
depth 0:    3 sequences checked,    0 violating
depth 1:   12 sequences checked,    0 violating
depth 2:   48 sequences checked,    0 violating
depth 3:  192 sequences checked,    0 violating
depth 4:  768 sequences checked,    0 violating
depth 5: 3072 sequences checked,    0 violating
TOTAL sequences checked: 4095 (non-empty: 4092)
VIOLATING sequences: 0
No invariant violation up to depth 5
[INFO] BUILD SUCCESS
```

[results/mvn-test-final.txt](results/mvn-test-final.txt) — регресс тест орсон бүх тест ногоон:

```
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0, ... -- in mn.edu.must.sqat.ExplorerTest
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0, ... -- in mn.edu.must.sqat.GumballMachineTest
[INFO] Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Регресс тест: улаан (D1, `expected: <false> but was: <true>`) → ногоон (D2). Checker: 196 зөрчил → 0, нийт 4095 бүтэн.

**"Гүн 5-д зөрчилгүй" = алдаагүй гэсэн баталгаа мөн үү?** Үгүй — энэ нь зөвхөн бидний сонгосон хязгаар дотор
(эхний бохь {0, 1, 3}, event-үүд дотор зөвхөн `refill(2)`, 5 хүртэлх урттай дараалал, I1–I3 инвариант) зөрчил байхгүйг
баталдаг. 6 ба түүнээс урт дараалал, өөр эхний утга (жишээ нь маш том тоо — int overflow), `refill`-ийн өөр аргумент,
эсвэл инвариантаар илэрхийлээгүй алдаа (жишээ нь `dispensed` буруу тоологдох) энэ хайлтаас гадуур үлдэнэ. Энэ машины
төлөвийн орон зай жижиг тул практикт өндөр итгэл өгнө, гэхдээ математик баталгаа биш, "bounded" баталгаа юм.

---

## Дүгнэлт

Загвараас (FSM) тест гаргах нь шилжилт бүрийг тусад нь, ойлгомжтой нэртэй тестээр хамруулж (15/15 шилжилт,
16 тест), спецификацийн "энэ event энэ төлөвт юу хийх ёстой вэ" гэсэн асуултад хариулсан — гэхдээ тест бүр зөвхөн
бидний санасан талбарыг, бидний сонгосон нэг богино замаар шалгадаг тул T8 шилжилтийг "хамарсан" ч `hasCoin` алдааг
алдсан. Инвариант шалгалт (bounded model checker) харин assert бичих талбарыг сонгох шаардлагагүй, бүх төлөвт үнэн
байх ёстой шинжийг 4095 дарааллын БҮГД дээр шалгаж, 2 алхамтай хамгийн богино сөрөг жишээг автоматаар олсон.
Хоёулаа хэрэгтэй: загварын тест нь "зөв зүйлийг хийдэг үү" (функциональ зан төлөв), инвариант шалгалт нь "хэзээ ч
муу төлөвт ордоггүй юу" (аюулгүй байдлын шинж) гэдгийг хэмжиж, checker-ийн олсон сөрөг жишээ нь регресс тест болж
тестийн багцыг бэхжүүлсэн. TLA+ (TLC model checker) шиг багаж энэ лабын Хэсэг C-г "том" болгодог: бидний 30 мөр
Java-гийн гараар бичсэн event жагсаалт, гүний хязгаар, дарааллын тоолуурыг тэр нь формал спецификацаас автоматаар
үүсгэж, ижил төлөвийг дахин шалгахгүйгээр (state hashing) бүх хүрэх боломжтой төлөвийг бүрэн хайж, олон процесс,
зэрэгцээ ажиллагаа, liveness ("эцэстээ бохь гарна") шинжүүдийг ч шалгадаг. Мөн TLA+ нь код биш загвар дээр ажилладаг
тул дизайны алдааг код бичихээс өмнө олох боломжтой — энэ лабад бид алдааг кодонд суулгасны дараа л олсон.
