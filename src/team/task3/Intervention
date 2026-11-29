package team.task3;

import team.task1.ProcessState;

public final class Intervention {
    private final int time;
    private final int pid;
    private final String action;
    private final ProcessState fromState;
    private final ProcessState toState;
    private final double beforeUtilization;
    private final double afterUtilization;

    public Intervention(
            int time,
            int pid,
            String action,
            ProcessState fromState,
            ProcessState toState,
            double beforeUtilization,
            double afterUtilization) {
        this.time = time;
        this.pid = pid;
        this.action = action;
        this.fromState = fromState;
        this.toState = toState;
        this.beforeUtilization = beforeUtilization;
        this.afterUtilization = afterUtilization;
    }

    public int time() {
        return time;
    }

    public int pid() {
        return pid;
    }

    public String action() {
        return action;
    }

    public ProcessState fromState() {
        return fromState;
    }

    public ProcessState toState() {
        return toState;
    }

    public double beforeUtilization() {
        return beforeUtilization;
    }

    public double afterUtilization() {
        return afterUtilization;
    }

    @Override
    public String toString() {
        return String.format(
                "[Time %d ms]%n"
                        + "Medium-Term Scheduler Intervention%n"
                        + "Memory utilization: %.0f%%%n"
                        + "Action: %s Process %d%n"
                        + "Process %d: %s -> %s%n"
                        + "Memory utilization after intervention: %.0f%%",
                time,
                beforeUtilization,
                action,
                pid,
                pid,
                fromState.label(),
                toState.label(),
                afterUtilization);
    }
}
