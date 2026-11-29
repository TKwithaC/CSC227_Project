package csc227.ai.task4;

import csc227.ai.task1.JobReader;
import csc227.ai.task1.PCB;
import csc227.ai.task1.ProcessState;
import csc227.ai.task1.Slice;
import csc227.ai.task2.LongTermScheduler;
import csc227.ai.task3.Intervention;
import csc227.ai.task3.MediumTermScheduler;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Main thread, plus the long-term and medium-term threads.
 * The project does not require a lock, but these threads share the queues
 * and the memory counter, so one lock makes them take turns: load a job,
 * then consider a swap, then choose who runs.
 */
public final class Machine {
    public static final int MEMORY_MB = 2048;

    private final Object lock = new Object();
    private final Queue<PCB> jobQueue = new LinkedList<PCB>();
    private final Queue<PCB> ready = new LinkedList<PCB>();
    private final Queue<PCB> suspended = new LinkedList<PCB>();
    private final List<PCB> all = new LinkedList<PCB>();
    private final List<Slice> slices = new LinkedList<Slice>();
    private final List<Intervention> interventions = new LinkedList<Intervention>();
    private final boolean mediumOn;
    private int usedMemory;
    private int time;
    private PCB running;
    private boolean stop;

    /** Whose turn it is. Helpers sleep until this matches them. */
    private Phase phase = Phase.IDLE;
    private boolean phaseDone;
    private boolean phaseWorked;
    private RuntimeException helperFailure;
    private Thread longTerm;
    private Thread mediumTerm;

    private enum Phase {
        IDLE, LONG, MEDIUM
    }

    public Machine(boolean mediumOn) {
        this.mediumOn = mediumOn;
    }

    public static Machine run(Path file, Policy policy, boolean mediumOn) {
        Machine machine = new Machine(mediumOn);
        JobReader.read(file, machine.jobQueue, machine.all, machine.lock);

        machine.longTerm = new Thread(new Runnable() {
            @Override
            public void run() {
                machine.helperLoop(Phase.LONG);
            }
        }, "long-term");
        machine.mediumTerm = new Thread(new Runnable() {
            @Override
            public void run() {
                machine.helperLoop(Phase.MEDIUM);
            }
        }, "medium-term");
        machine.longTerm.start();
        machine.mediumTerm.start();

        try {
            machine.clock(policy);
        } finally {
            machine.stopHelpers();
        }
        return machine;
    }

    /**
     * Sleeps until the main thread sets this helper's phase.
     * wait() releases the lock, so the main thread can run callHelper
     * while this thread is asleep.
     */
    private void helperLoop(Phase mine) {
        synchronized (lock) {
            while (!stop) {
                while (phase != mine && !stop) {
                    try {
                        lock.wait();
                    } catch (InterruptedException ex) { }
                }
                if (stop) {
                    break;
                }
                try {
                    phaseWorked = mine == Phase.LONG
                            ? LongTermScheduler.loadNext(this)
                            : MediumTermScheduler.step(this);
                } catch (RuntimeException ex) {
                    helperFailure = ex;
                    phaseWorked = false;
                }
                phase = Phase.IDLE;
                phaseDone = true;
                lock.notifyAll();
            }
        }
    }

    private boolean callHelper(Phase wanted) {
        synchronized (lock) {
            if (helperFailure != null) {
                throw helperFailure;
            }
            phaseDone = false;
            phaseWorked = false;
            phase = wanted;
            lock.notifyAll();
            while (!phaseDone && helperFailure == null) {
                try {
                    lock.wait();
                } catch (InterruptedException ex) { }
            }
            if (helperFailure != null) {
                throw helperFailure;
            }
            return phaseWorked;
        }
    }

    private void clock(Policy policy) {
        // All processes arrive at time 0, so load every job that fits before the clock moves.
        while (callHelper(Phase.LONG)) {
        }
        callHelper(Phase.MEDIUM);
        dispatchIfIdle(policy);

        while (true) {
            if (running == null) {
                return;
            }

            running.setRemaining(running.remaining() - 1);
            running.setRanThisStay(running.ranThisStay() + 1);
            time++;
            if (running.remaining() == 0) {
                slices.add(new Slice(running.pid(), running.sliceStart(), time));
                usedMemory -= running.memory();
                running.setState(ProcessState.TERMINATED);
                running.setCompletion(time);
                running = null;
            } else if (policy.quantum() > 0 && running.ranThisStay() >= policy.quantum()) {
                slices.add(new Slice(running.pid(), running.sliceStart(), time));
                ready.add(running);
                running.enterReady(time, ready.size());
                running = null;
            }

            if (policy.aging()) {
                Aging.apply(ready, time);
                Starvation.mark(ready, time);
            }

            callHelper(Phase.LONG);
            callHelper(Phase.MEDIUM);
            reconsiderShortest(policy);
            dispatchIfIdle(policy);
        }
    }

    /**
     * SJF is decided again every millisecond. Priority and Round Robin skip this:
     * priority does not preempt, and Round Robin already left the CPU on its quantum.
     */
    private void reconsiderShortest(Policy policy) {
        if (running == null || policy.quantum() > 0 || policy.aging()) {
            return;
        }
        List<PCB> candidates = new ArrayList<PCB>(ready);
        candidates.add(running);
        PCB best = policy.select(candidates);
        if (best == null || best == running) {
            return;
        }
        slices.add(new Slice(running.pid(), running.sliceStart(), time));
        ready.remove(best);
        ready.add(running);
        running.enterReady(time, ready.size());
        best.setState(ProcessState.RUNNING);
        if (best.firstStart() < 0) {
            best.setFirstStart(time);
        }
        best.setSliceStart(time);
        best.setSliceBurstStart(best.remaining());
        best.setRanThisStay(0);
        running = best;
    }

    private void dispatchIfIdle(Policy policy) {
        if (running != null || ready.isEmpty()) {
            return;
        }
        List<PCB> snapshot = new ArrayList<PCB>(ready);
        PCB chosen = policy.select(snapshot);
        if (chosen == null || !ready.contains(chosen)) {
            return;
        }
        ready.remove(chosen);
        chosen.setState(ProcessState.RUNNING);
        if (chosen.firstStart() < 0) {
            chosen.setFirstStart(time);
        }
        chosen.setSliceStart(time);
        chosen.setSliceBurstStart(chosen.remaining());
        chosen.setRanThisStay(0);
        running = chosen;
    }

    private void stopHelpers() {
        Thread first;
        Thread second;
        synchronized (lock) {
            stop = true;
            lock.notifyAll();
            first = longTerm;
            second = mediumTerm;
        }
        try {
            if (first != null) {
                first.join();
            }
            if (second != null) {
                second.join();
            }
        } catch (InterruptedException ex) { }
    }

    public Queue<PCB> getJobQueue() {
        return jobQueue;
    }

    public Queue<PCB> getReady() {
        return ready;
    }

    public Queue<PCB> getSuspendQueue() {
        return suspended;
    }

    public int getUsedMemory() {
        return usedMemory;
    }

    public void setUsedMemory(int usedMemory) {
        this.usedMemory = usedMemory;
    }

    public int getTime() {
        return time;
    }

    public boolean getMediumOn() {
        return mediumOn;
    }

    public List<PCB> getProcesses() {
        return all;
    }

    public List<Slice> getSlices() {
        return slices;
    }

    public List<Intervention> getInterventions() {
        return interventions;
    }
}
