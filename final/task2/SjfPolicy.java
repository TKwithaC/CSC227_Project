package task2;

import task1.PCB;
import task4.Policy;

import java.util.List;

/** Shortest job first. Equal remaining time keeps the order the processes were read. */
public final class SjfPolicy implements Policy {

    public String name() {
        return "Shortest Job First";
    }

    public PCB select(List<PCB> ready) {
        PCB best = null;
        for (int i = 0; i < ready.size(); i++) {
            PCB p = ready.get(i);
            if (best == null) {
                best = p;
            } else if (p.remaining() < best.remaining()) {
                best = p;
            } else if (p.remaining() == best.remaining() && p.fileOrder() < best.fileOrder()) {
                best = p;
            }
        }
        return best;
    }

    public int quantum() {
        return 0;
    }

    public boolean aging() {
        return false;
    }
}
