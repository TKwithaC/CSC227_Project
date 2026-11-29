package csc227.ai.task4;

import csc227.ai.task1.PCB;
import csc227.ai.task1.ProcessReport;
import csc227.ai.task1.Slice;
import csc227.ai.task2.SjfPolicy;
import csc227.ai.task3.Intervention;
import csc227.ai.task3.RoundRobinPolicy;
import csc227.ai.task3.SwapReport;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Asks for the job file, whether the medium-term scheduler starts enabled,
 * and which of the three algorithms to run.
 */
public final class SchedulerApp {

    public static void main(String[] args) {
        try {
            run();
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getMessage());
            System.exit(1);
        }
    }

    static void run() {
        Scanner scanner = new Scanner(System.in);

        // Which job file to read.
        System.out.print("Enter the file path (job.txt): ");
        if (!scanner.hasNextLine()) {
            return;
        }
        String fileName = scanner.nextLine().trim();

        // Whether the medium-term scheduler starts enabled. Only 1 or 2 is accepted.
        boolean enabled = false;
        while (true) {
            System.out.println("Medium-term scheduler at startup:");
            System.out.println("  1  Enabled");
            System.out.println("  2  Disabled");
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                throw new IllegalArgumentException("Choose whether the medium-term scheduler is enabled");
            }
            String medium = scanner.nextLine().trim();
            if ("1".equals(medium)) {
                enabled = true;
                break;
            }
            if ("2".equals(medium)) {
                enabled = false;
                break;
            }
            System.out.println("Enter 1 for enabled or 2 for disabled.");
        }

        // Which scheduling algorithm to run. Only 1, 2, or 3 is accepted.
        Policy policy = null;
        while (policy == null) {
            System.out.println("Select a scheduling algorithm:");
            System.out.println("  1  Shortest Job First");
            System.out.println("  2  Round Robin (q = 5 ms)");
            System.out.println("  3  Priority (non-preemptive, with aging)");
            System.out.print("> ");
            if (!scanner.hasNextLine()) {
                return;
            }
            String algorithm = scanner.nextLine().trim();
            if ("1".equals(algorithm)) {
                policy = new SjfPolicy();
            } else if ("2".equals(algorithm)) {
                policy = new RoundRobinPolicy();
            } else if ("3".equals(algorithm)) {
                policy = new PriorityPolicy();
            } else {
                System.out.println("Enter 1, 2, or 3.");
            }
        }
        Path path = Paths.get(fileName);
        System.out.println("Job file: " + path);
        System.out.println();
        Machine machine = Machine.run(path, policy, enabled);
        System.out.println(format(policy.name(), machine.getMediumOn(), policy.aging(),
                machine.getProcesses(), machine.getSlices(), machine.getInterventions()));
    }

    public static String format(String algorithm, boolean mediumOn, boolean showStarvation,
                                List<PCB> finished, List<Slice> slices, List<Intervention> interventions) {
        String out = "";
        out += "Algorithm: " + algorithm + "\n";
        out += "Medium-term scheduler: " + (mediumOn ? "enabled" : "disabled") + "\n";
        out += "Main memory: " + Machine.MEMORY_MB + " MB\n";
        out += "Context switch: 0 ms\n\n";
        if (!interventions.isEmpty()) {
            for (Intervention event : interventions) {
                out += SwapReport.format(event) + "\n\n";
            }
        }
        out += ProcessReport.format(finished, slices);
        if (showStarvation) {
            out += "\n";
            out += Starvation.line(finished);
        }
        return out;
    }

}
