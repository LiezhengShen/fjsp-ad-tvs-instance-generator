package research.fjsp;

import java.io.IOException;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public final class InstanceGenerator {
    private static final List<String> FAMILIES = List.of("Brandimarte", "Barnes", "Dauzere");

    // Each pair lists the global IDs of the supplying and receiving jobs, in that order.
    private static final int[][] JOB_EDGES = {
            {2, 1}, {3, 1}, {4, 2}, {5, 2}, {5, 3}, {6, 3},
            {7, 4}, {8, 4}, {9, 4}, {10, 5},
            {12, 11}, {13, 11}, {14, 12}, {15, 12}, {15, 13},
            {17, 16}, {18, 16}, {19, 17}, {20, 17}, {20, 18}
    };

    // Loaded travel factors, indexed by global job ID minus one.
    private static final double[] TRANSPORT_FACTORS = {
            6, 4, 2, 3, 1, 1, 1, 1, 1, 1, 3, 2, 1, 1, 1, 3, 2, 1, 1, 1
    };
    private static final double[] SPEEDS = {1, 2, 3, 4, 5};

    // Rows give origins and columns give destinations. Location 0 is the L/U station.
    private static final int[][] TRANSPORT_MATRIX = {
            {0, 2, 3, 4, 5, 6, 7, 1, 2, 3, 4, 5, 6, 2, 3, 4, 5, 6, 7},
            {2, 0, 1, 2, 3, 4, 5, 2, 3, 4, 5, 6, 5, 3, 4, 5, 6, 7, 8},
            {3, 1, 0, 1, 2, 3, 4, 2, 3, 4, 5, 6, 5, 3, 4, 5, 6, 7, 6},
            {3, 2, 1, 0, 1, 2, 3, 3, 4, 5, 6, 5, 4, 4, 5, 6, 7, 6, 5},
            {5, 3, 2, 1, 0, 1, 2, 4, 5, 6, 5, 4, 3, 5, 6, 7, 6, 5, 4},
            {6, 4, 3, 2, 1, 0, 1, 5, 6, 5, 4, 3, 2, 6, 7, 6, 5, 4, 3},
            {7, 5, 4, 3, 2, 1, 0, 6, 5, 4, 3, 2, 1, 7, 6, 5, 4, 3, 2},
            {1, 1, 2, 3, 4, 5, 6, 0, 1, 2, 3, 4, 5, 1, 2, 3, 4, 5, 6},
            {2, 2, 3, 4, 5, 6, 5, 2, 0, 1, 1, 2, 3, 2, 3, 4, 5, 6, 5},
            {3, 3, 4, 5, 6, 5, 4, 2, 1, 0, 1, 2, 3, 3, 4, 5, 6, 5, 4},
            {4, 4, 5, 6, 5, 4, 3, 3, 2, 1, 0, 1, 2, 4, 5, 6, 5, 4, 3},
            {5, 5, 6, 5, 4, 3, 2, 4, 3, 2, 1, 0, 1, 5, 6, 5, 4, 3, 2},
            {6, 6, 5, 4, 3, 2, 1, 5, 4, 3, 2, 1, 0, 6, 5, 4, 3, 2, 1},
            {2, 2, 3, 4, 5, 6, 7, 1, 2, 3, 4, 5, 6, 0, 2, 3, 4, 5, 6},
            {3, 3, 4, 5, 6, 7, 6, 2, 3, 4, 5, 6, 5, 1, 0, 1, 2, 3, 4},
            {4, 4, 5, 6, 7, 6, 5, 3, 4, 5, 6, 5, 4, 2, 1, 0, 1, 2, 3},
            {5, 5, 6, 7, 6, 5, 4, 4, 5, 6, 5, 4, 3, 3, 2, 1, 0, 1, 2},
            {6, 6, 7, 6, 5, 4, 3, 5, 6, 5, 4, 3, 2, 4, 3, 2, 1, 0, 1},
            {7, 8, 7, 6, 4, 3, 2, 6, 5, 4, 3, 2, 4, 5, 4, 3, 2, 1, 0}
    };

    private record Operation(int id, int jobId, int productId, int localJobId,
                             int jobOperationIndex, List<Map<String, Object>> machines) { }

    private InstanceGenerator() { }

    public static void main(String[] args) throws IOException {
        if (args.length != 0 && args.length != 2) {
            throw new IllegalArgumentException("Usage: InstanceGenerator [input-directory output-directory]");
        }
        Path inputRoot = Path.of(args.length == 0 ? "data/fjsp" : args[0]);
        Path outputRoot = Path.of(args.length == 0 ? "instances" : args[1]);
        int total = 0;
        for (String family : FAMILIES) {
            List<Path> inputs;
            try (var paths = Files.list(inputRoot.resolve(family))) {
                inputs = paths.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".fjs"))
                        .sorted().toList();
            }
            if (inputs.isEmpty()) throw new IOException("No .fjs inputs in " + inputRoot.resolve(family));
            Files.createDirectories(outputRoot.resolve(family));
            for (Path input : inputs) {
                String name = input.getFileName().toString();
                Map<String, Object> instance = generate(input, family + "/" + name);
                Path output = outputRoot.resolve(family).resolve(name.substring(0, name.length() - 4) + ".json");
                Files.writeString(output, json(instance) + "\n", StandardCharsets.UTF_8);
            }
            total += inputs.size();
            System.out.println(family + ": " + inputs.size() + " instances");
        }
        System.out.println("Generated " + total + " JSON files in " + outputRoot.toAbsolutePath().normalize());
    }

    public static Map<String, Object> generate(Path input, String instanceName) throws IOException {
        List<String> lines = Files.readAllLines(input, StandardCharsets.UTF_8).stream()
                .map(String::trim).filter(line -> !line.isEmpty()).toList();
        String[] header = lines.get(0).split("\\s+");
        int jobCount = Integer.parseInt(header[0]);
        int machineCount = Integer.parseInt(header[1]);
        if (jobCount != 10 && jobCount != 15 && jobCount != 20) {
            throw new IOException(input + ": the benchmark templates require 10, 15 or 20 jobs");
        }
        if (machineCount < 1 || machineCount >= TRANSPORT_MATRIX.length || lines.size() != jobCount + 1) {
            throw new IOException(input + ": unsupported machine count or inconsistent job rows");
        }

        List<Operation> operations = new ArrayList<>();
        int[] lastOperation = new int[jobCount + 1];
        double sumMeanProcessingTime = 0;
        for (int jobId = 1; jobId <= jobCount; jobId++) {
            String[] values = lines.get(jobId).split("\\s+");
            int operationCount = Integer.parseInt(values[0]);
            if (operationCount < 1) throw new IOException(input + ": empty job " + jobId);
            int productId = jobId <= 10 ? 1 : jobId <= 15 ? 2 : 3;
            int localJobId = jobId - (productId == 1 ? 0 : productId == 2 ? 10 : 15);
            int cursor = 1;
            for (int index = 0; index < operationCount; index++) {
                int optionCount = Integer.parseInt(values[cursor++]);
                if (optionCount < 1) throw new IOException(input + ": operation without eligible machines");
                List<Map<String, Object>> machines = new ArrayList<>();
                double sum = 0;
                for (int option = 0; option < optionCount; option++) {
                    int machine = Integer.parseInt(values[cursor++]);
                    int time = Integer.parseInt(values[cursor++]);
                    if (machine < 1 || machine > machineCount || time < 1) {
                        throw new IOException(input + ": invalid machine or processing time in job " + jobId);
                    }
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("optionIndex", option);
                    data.put("machineId", machine);
                    data.put("standardProcessingTime", time);
                    machines.add(data);
                    sum += time;
                }
                sumMeanProcessingTime += sum / optionCount;
                operations.add(new Operation(operations.size() + 1, jobId, productId, localJobId, index, machines));
            }
            if (cursor != values.length) throw new IOException(input + ": inconsistent operation count in job " + jobId);
            lastOperation[jobId] = operations.size();
        }

        List<Map<String, Object>> operationData = new ArrayList<>();
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (Operation operation : operations) {
            List<Integer> predecessors = new ArrayList<>();
            if (operation.jobOperationIndex > 0) {
                predecessors.add(operation.id - 1);
            } else {
                for (int[] edge : JOB_EDGES) {
                    if (edge[1] == operation.jobId) predecessors.add(lastOperation[edge[0]]);
                }
            }
            // JOB_EDGES lists suppliers in increasing job ID for each receiving job.
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("id", operation.id);
            data.put("name", "O" + operation.productId + "," + operation.localJobId + "," + (operation.jobOperationIndex + 1));
            data.put("jobId", operation.jobId);
            data.put("productId", operation.productId);
            data.put("jobOperationIndex", operation.jobOperationIndex);
            data.put("transportFactor", TRANSPORT_FACTORS[operation.jobId - 1]);
            data.put("predecessors", predecessors);
            data.put("machineOptions", operation.machines);
            operationData.add(data);

            // An operation without a predecessor receives its material from the L/U station.
            List<Integer> suppliers = predecessors.isEmpty() ? Arrays.asList((Integer) null) : predecessors;
            for (Integer supplier : suppliers) {
                Map<String, Object> task = new LinkedHashMap<>();
                task.put("id", tasks.size() + 1);
                task.put("receiverOperationId", operation.id);
                task.put("supplierOperationId", supplier);
                tasks.add(task);
            }
        }

        double[] standbyPower = new double[machineCount];
        Arrays.fill(standbyPower, 1.0);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("instance", instanceName);
        data.put("jobCount", jobCount);
        data.put("operationCount", operations.size());
        data.put("machineCount", machineCount);
        data.put("agvCount", (int) Math.ceil(machineCount / 3.0));
        data.put("operations", operationData);
        data.put("transportationTasks", tasks);
        data.put("transportMatrix", TRANSPORT_MATRIX);
        data.put("magnifyRatio", Math.ceil(sumMeanProcessingTime / (5.0 * operations.size())));
        data.put("machineSpeeds", SPEEDS);
        data.put("agvSpeeds", SPEEDS);
        data.put("machineStandbyPower", standbyPower);
        data.put("machineGamma", 2.0);
        data.put("agvGamma", 2.0);
        data.put("fixedEmptyPower", 1.0);
        data.put("rounding", "ceil each duration after speed conversion; loaded and empty separately");
        data.put("alpha", "supplying job for loaded travel only; initial L/U uses current job");
        return data;
    }

    private static String json(Object value) {
        if (value == null) return "null";
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof String text) {
            StringBuilder result = new StringBuilder("\"");
            for (char ch : text.toCharArray()) {
                if (ch == '\\' || ch == '"') result.append('\\').append(ch);
                else if (ch < 32) result.append(String.format("\\u%04x", (int) ch));
                else result.append(ch);
            }
            return result.append('"').toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringJoiner result = new StringJoiner(",", "{", "}");
            for (var entry : map.entrySet()) result.add(json(entry.getKey()) + ":" + json(entry.getValue()));
            return result.toString();
        }
        StringJoiner result = new StringJoiner(",", "[", "]");
        if (value instanceof Iterable<?> list) {
            for (Object item : list) result.add(json(item));
        } else if (value.getClass().isArray()) {
            for (int i = 0; i < Array.getLength(value); i++) result.add(json(Array.get(value, i)));
        } else {
            throw new IllegalArgumentException("Unsupported JSON type: " + value.getClass());
        }
        return result.toString();
    }
}
