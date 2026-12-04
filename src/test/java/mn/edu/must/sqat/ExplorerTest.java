package mn.edu.must.sqat;

import mn.edu.must.sqat.GumballMachine.State;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Хэсэг C — мини bounded model checker.
 * 4 event, гүн 0..5 (iterative deepening), эхний бохь {0, 1, 3}:
 * БҮХ дарааллыг гүйцэтгэж, төгсгөлийн төлөв дээр I1–I3 инвариантыг шалгана.
 * Гүнийг өсгөж хайдаг тул ЭХНИЙ олдсон зөрчил нь ХАМГИЙН БОГИНО сөрөг жишээ.
 */
class ExplorerTest {

    static final int MAX_DEPTH = 5;
    static final int[] INITIAL_GUMBALLS = {0, 1, 3};

    static final String[] EVENT_NAMES = {"insertCoin", "ejectCoin", "turnCrank", "refill(2)"};
    static final List<Consumer<GumballMachine>> EVENTS = List.of(
            GumballMachine::insertCoin,
            GumballMachine::ejectCoin,
            GumballMachine::turnCrank,
            m -> m.refill(2));

    /** Зөрчигдсөн инвариантуудын нэрс (хоосон бол бүгд хангагдсан). */
    static List<String> violatedInvariants(GumballMachine m) {
        List<String> v = new ArrayList<>();
        if (!(m.getGumballs() >= 0))
            v.add("I1 gumballs >= 0");
        if ((m.getState() == State.SOLD_OUT) != (m.getGumballs() == 0))
            v.add("I2 state == SOLD_OUT <=> gumballs == 0");
        if (m.hasCoin() != (m.getState() == State.READY))
            v.add("I3 hasCoin == true <=> state == READY");
        return v;
    }

    static String describe(GumballMachine m) {
        return "state=" + m.getState() + ", hasCoin=" + m.hasCoin()
                + ", gumballs=" + m.getGumballs() + ", dispensed=" + m.getDispensed();
    }

    @Test
    void allSequencesUpToDepth5_preserveInvariants() {
        int total = 0;
        int violations = 0;
        String shortest = null;

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {          // iterative deepening
            int perDepth = 0, perDepthViol = 0;
            int count = (int) Math.pow(EVENTS.size(), depth);      // 4^depth дараалал
            for (int init : INITIAL_GUMBALLS) {
                for (int code = 0; code < count; code++) {
                    // code-ийг 4-тийн тооллын системд задалж дарааллыг гаргана
                    int[] seq = new int[depth];
                    for (int i = depth - 1, c = code; i >= 0; i--, c /= EVENTS.size()) {
                        seq[i] = c % EVENTS.size();
                    }
                    GumballMachine m = new GumballMachine(init);
                    for (int e : seq) EVENTS.get(e).accept(m);
                    total++;
                    perDepth++;

                    List<String> bad = violatedInvariants(m);
                    if (!bad.isEmpty()) {
                        violations++;
                        perDepthViol++;
                        if (shortest == null) {                     // эхнийх = хамгийн богино
                            List<String> names = new ArrayList<>();
                            for (int e : seq) names.add(EVENT_NAMES[e]);
                            shortest = "initialGumballs=" + init + ", sequence=" + names
                                    + " (length " + depth + ")\n    violated: " + bad
                                    + "\n    final: " + describe(m);
                        }
                    }
                }
            }
            System.out.printf("depth %d: %4d sequences checked, %4d violating%n",
                    depth, perDepth, perDepthViol);
        }

        System.out.println("=== Bounded model checker (depth 0.." + MAX_DEPTH
                + ", initial gumballs {0,1,3}, events " + List.of(EVENT_NAMES) + ") ===");
        System.out.println("TOTAL sequences checked: " + total
                + " (non-empty: " + (total - INITIAL_GUMBALLS.length) + ")");
        System.out.println("VIOLATING sequences: " + violations);
        if (shortest == null) {
            System.out.println("No invariant violation up to depth " + MAX_DEPTH);
        } else {
            System.out.println("SHORTEST counterexample: " + shortest);
        }

        assertEquals(4095, total, "all sequences of depth 0..5 must be checked");
        assertEquals(0, violations, "invariant violated; shortest counterexample: " + shortest);
    }
}
