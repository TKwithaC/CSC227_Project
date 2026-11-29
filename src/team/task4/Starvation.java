package csc227.ai.task4;

import csc227.ai.task1.PCB;

/**
 * A process is starved when this ready stay lasts more than N × 5 ms.
 * N was fixed when the process entered the ready queue.
 */
public final class Starvation {

    public static void mark(Iterable<PCB> ready, int time) {
        for (PCB pcb : ready) {
            int waited = time - pcb.readyEnteredAt();
            if (waited > pcb.readyCohort() * 5) {
                pcb.setStarved(true);
            }
        }
    }

    public static String line(Iterable<PCB> finished) {
        String out = "Starved processes: ";
        boolean any = false;
        for (PCB pcb : finished) {
            if (!pcb.starved()) {
                continue;
            }
            if (any) {
                out += ", ";
            }
            out += "Process " + pcb.pid();
            any = true;
        }
        if (!any) {
            out += "none";
        }
        out += "\n";
        return out;
    }
}
