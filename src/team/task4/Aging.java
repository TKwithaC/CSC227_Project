package csc227.ai.task4;

import csc227.ai.task1.PCB;

/** Every 4 ms in the ready queue, decrease the priority number by 1, down to 1. */
public final class Aging {

    public static void apply(Iterable<PCB> ready, int time) {
        for (PCB pcb : ready) {
            int due = (time - pcb.readyEnteredAt()) / 4;
            while (pcb.agedSteps() < due) {
                ageOneStep(pcb);
            }
        }
    }

    /** Apply one aging step. Priority number decreases, and 1 is the best priority. */
    private static void ageOneStep(PCB pcb) {
        if (pcb.priority() > 1) {
            pcb.setPriority(pcb.priority() - 1);
        }
        pcb.setAgedSteps(pcb.agedSteps() + 1);
    }
}
