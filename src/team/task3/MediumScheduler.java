package csc227.team.task3;

import csc227.team.task1.PCB;
import csc227.team.task1.ProcessState;
import csc227.team.task4.Machine;

public class MediumTermScheduler {
    private static final double SWAP_OUT_THRESHOLD = 90.0;
    private static final double SWAP_IN_THRESHOLD = 70.0;

    public static boolean step(Machine machine) {
        if (!machine.getMediumOn()) {
            return false;
        }
        double currentMem = utilization(machine);
        if (currentMem > SWAP_OUT_THRESHOLD && canSwap(machine)) {
            return swapOut(machine, currentMem);
        } else if (currentMem < SWAP_IN_THRESHOLD && !machine.getSuspendQueue().isEmpty()) {
            return swapIn(machine, currentMem);
        }
        return false;
    }

    private static boolean canSwap(Machine machine) {
        if (machine.getReady().size() > 1) {
            return true;
        }
        if (machine.getReady().isEmpty()) {
            return false;
        }
        // Only swap out a single ready process if the CPU is currently busy, because then it wont fall into the infinite loop of switching out and in 
        for (PCB p : machine.getProcesses()) {
            if (p.state() == ProcessState.RUNNING) {
                return true;
            }
        }
        return false;
    }

    private static boolean swapOut(Machine machine, double currentMem) {
        PCB largest = getLargest(machine);
        if (largest == null) {
            return false;
        }
        machine.getReady().remove(largest);
        machine.setUsedMemory(machine.getUsedMemory() - largest.memory());
        largest.setState(ProcessState.SUSPENDED);
        machine.getSuspendQueue().add(largest);

        double afterMem = utilization(machine);
        // TODO: Add to machine.getInterventions() using your Intervention constructor:
        // machine.getInterventions().add(new Intervention(...));

        System.out.println("[Time " + machine.getTime() + " ms]");
        System.out.println("Medium-Term Scheduler Intervention");
        System.out.printf("Memory utilization: %.0f%%%n", currentMem);
        System.out.println("Action: Swap out Process " + largest.pid());
        System.out.println("Process " + largest.pid() + ": Ready -> Suspended");
        System.out.printf("Memory utilization after intervention: %.0f%%%n%n", afterMem);
        return true;
    }

    private static boolean swapIn(Machine machine, double currentMem) {
        PCB firstFit = null;
        for (PCB pcb : machine.getSuspendQueue()) {
            if ((100.0 * (machine.getUsedMemory() + pcb.memory())) / Machine.MEMORY_MB <= SWAP_OUT_THRESHOLD) {
                firstFit = pcb;
                break;
            }
        }
        if (firstFit == null) {
            return false;
        }

        machine.getSuspendQueue().remove(firstFit);
        machine.setUsedMemory(machine.getUsedMemory() + firstFit.memory());
        machine.getReady().add(firstFit);
        firstFit.setState(ProcessState.READY);
        firstFit.enterReady(machine.getTime(), machine.getReady().size());

        double afterMem = utilization(machine);
        // TODO: Add to machine.getInterventions() using your Intervention constructor:
        // machine.getInterventions().add(new Intervention(...));

        System.out.println("[Time " + machine.getTime() + " ms]");
        System.out.println("Medium-Term Scheduler Intervention");
        System.out.printf("Memory utilization: %.0f%%%n", currentMem);
        System.out.println("Action: Swap in Process " + firstFit.pid());
        System.out.println("Process " + firstFit.pid() + ": Suspended -> Ready");
        System.out.printf("Memory utilization after intervention: %.0f%%%n%n", afterMem);
        return true;
    }

    private static double utilization(Machine machine) {
        return (100.0 * machine.getUsedMemory()) / Machine.MEMORY_MB;
    }

    private static PCB getLargest(Machine machine) {
        PCB p = null;
        for (PCB pcb : machine.getReady()) {
            if (p == null || pcb.memory() > p.memory()) {
                p = pcb;
            }
        }
        return p;
    }
}
