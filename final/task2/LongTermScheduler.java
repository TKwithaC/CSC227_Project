package task2;

import task1.PCB;
import task4.Machine;

import java.util.Queue;

/** Thread 2. Loads the next job into the ready queue only when it fits in 2048 MB. */
public final class LongTermScheduler {
    private LongTermScheduler() {
    }

    public static boolean loadNext(Machine machine) {
        Queue<PCB> jobQueue = machine.getJobQueue();
        if (jobQueue.isEmpty()) {
            return false;
        }
        PCB next = jobQueue.peek();
        if (next.memory() > Machine.MEMORY_MB) {
            throw new IllegalArgumentException("Process " + next.pid() + " is larger than 2048 MB");
        }

        if (machine.getUsedMemory() + next.memory() > Machine.MEMORY_MB) {
            return false;
        }

        jobQueue.poll();
        machine.setUsedMemory(machine.getUsedMemory() + next.memory());
        Queue<PCB> ready = machine.getReady();
        ready.add(next);
        next.enterReady(machine.getTime(), ready.size());
        return true;
    }
}
