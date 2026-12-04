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
