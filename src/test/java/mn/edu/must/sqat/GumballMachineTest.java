package mn.edu.must.sqat;

import mn.edu.must.sqat.GumballMachine.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Хэсэг B — FSM-ийн ШИЛЖИЛТ БҮРД НЭГ тест (13 + эхлэлийн 2 + refill(n<=0)).
 * Тест бүр: тухайн төлөвт хүргэх богино бэлтгэл -> event -> assert
 * (очих төлөв, буцаах утга, үлдэгдэл / dispensed).
 */
class GumballMachineTest {

    // ---- бэлтгэлийн туслахууд ----

    /** IDLE төлөвтэй, n бохьтой машин. */
    private static GumballMachine idle(int n) {
        GumballMachine m = new GumballMachine(n);
        assertEquals(State.IDLE, m.getState());
        return m;
    }

    /** READY төлөвтэй (зоос орсон), n бохьтой машин. */
    private static GumballMachine ready(int n) {
        GumballMachine m = idle(n);
        assertTrue(m.insertCoin());
        assertEquals(State.READY, m.getState());
        return m;
    }

    /** SOLD_OUT төлөвтэй (0 бохь) машин. */
    private static GumballMachine soldOut() {
        GumballMachine m = new GumballMachine(0);
        assertEquals(State.SOLD_OUT, m.getState());
        return m;
    }

    // ---- эхлэлийн 2 шилжилт ----

    @Test
    void init_positiveGumballs_startsIdle() {
        GumballMachine m = new GumballMachine(3);
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void init_zeroGumballs_startsSoldOut() {
        GumballMachine m = new GumballMachine(0);
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
    }

    // ---- IDLE (T1–T4) ----

    @Test
    void t1_idle_insertCoin_goesReady() {
        GumballMachine m = idle(3);
        assertTrue(m.insertCoin());
        assertEquals(State.READY, m.getState());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t2_idle_ejectCoin_ignored() {
        GumballMachine m = idle(3);
        assertFalse(m.ejectCoin());
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t3_idle_turnCrank_ignored() {
        GumballMachine m = idle(3);
        assertFalse(m.turnCrank());
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void t4_idle_refill_staysIdleAddsGumballs() {
        GumballMachine m = idle(3);
        assertTrue(m.refill(2));
        assertEquals(State.IDLE, m.getState());
        assertEquals(5, m.getGumballs());
    }

    // ---- READY (T5–T9) ----

    @Test
    void t5_ready_insertCoin_ignoredExtraCoinReturned() {
        GumballMachine m = ready(3);
        assertFalse(m.insertCoin());
        assertEquals(State.READY, m.getState());
        assertEquals(3, m.getGumballs());
    }

    @Test
    void t6_ready_ejectCoin_goesIdle() {
        GumballMachine m = ready(3);
        assertTrue(m.ejectCoin());
        assertEquals(State.IDLE, m.getState());
        assertEquals(3, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void t7_ready_turnCrank_moreThanOne_goesIdle() {
        GumballMachine m = ready(3);           // guard: gumballs > 1
        assertTrue(m.turnCrank());
        assertEquals(State.IDLE, m.getState());
        assertEquals(2, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    void t8_ready_turnCrank_lastOne_goesSoldOut() {
        GumballMachine m = ready(1);           // guard: gumballs == 1
        assertTrue(m.turnCrank());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(1, m.getDispensed());
    }

    @Test
    void t9_ready_refill_staysReadyAddsGumballs() {
        GumballMachine m = ready(3);
        assertTrue(m.refill(2));
        assertEquals(State.READY, m.getState());
        assertEquals(5, m.getGumballs());
    }

    // ---- SOLD_OUT (T10–T13) ----

    @Test
    void t10_soldOut_insertCoin_ignoredCoinReturned() {
        GumballMachine m = soldOut();
        assertFalse(m.insertCoin());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
    }

    @Test
    void t11_soldOut_ejectCoin_ignored() {
        GumballMachine m = soldOut();
        assertFalse(m.ejectCoin());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
    }

    @Test
    void t12_soldOut_turnCrank_ignored() {
        GumballMachine m = soldOut();
        assertFalse(m.turnCrank());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertEquals(0, m.getDispensed());
    }

    @Test
    void t13_soldOut_refill_goesIdle() {
        GumballMachine m = soldOut();
        assertTrue(m.refill(2));
        assertEquals(State.IDLE, m.getState());
        assertEquals(2, m.getGumballs());
    }

    // ---- T0: refill(n <= 0) — аль ч төлөвт false, өөрчлөлтгүй ----

    @Test
    void t0_refill_nonPositive_ignoredInEveryState() {
        GumballMachine i = idle(3);
        assertFalse(i.refill(0));
        assertEquals(State.IDLE, i.getState());
        assertEquals(3, i.getGumballs());

        GumballMachine r = ready(3);
        assertFalse(r.refill(-1));
        assertEquals(State.READY, r.getState());
        assertEquals(3, r.getGumballs());

        GumballMachine s = soldOut();
        assertFalse(s.refill(0));
        assertEquals(State.SOLD_OUT, s.getState());
        assertEquals(0, s.getGumballs());
    }

    // ---- D1: регресс тест — Хэсэг C-ийн ХАМГИЙН БОГИНО сөрөг жишээ ----
    // ExplorerTest: initialGumballs=1, [insertCoin, turnCrank] -> I3 зөрчигдсөн
    // (state=SOLD_OUT, hasCoin=true, gumballs=0).

    @Test
    void regression_lastGumball_insertCoin_turnCrank_clearsCoin() {
        GumballMachine m = new GumballMachine(1);
        assertTrue(m.insertCoin());
        assertTrue(m.turnCrank());
        assertEquals(State.SOLD_OUT, m.getState());
        assertEquals(0, m.getGumballs());
        assertFalse(m.hasCoin(), "I3: no coin may remain in SOLD_OUT");
    }
}
