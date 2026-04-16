import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Main {

    private static int[] parent;
    private static int[] groupSize;

    /**
     * Returns the root of the group containing {@code x}.
     * Uses path halving to keep the tree flat over time.
     *
     * @param x element index
     * @return root index of the group
     */
    private static int find(int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]]; // path halving: point to grandparent
            x = parent[x];
        }
        return x;
    }

    /**
     * Merges the groups containing {@code a} and {@code b}.
     * Attaches the smaller group under the larger one (union by size).
     *
     * @param a element index
     * @param b element index
     */
    private static void union(int a, int b) {
        a = find(a);
        b = find(b);
        if (a == b) return;
        if (groupSize[a] < groupSize[b]) {
            int tmp = a; a = b; b = tmp;
        }
        parent[b] = a;
        groupSize[a] += groupSize[b];
    }


    /**
     * Parses a semicolon-delimited line. Each field may be:
     * <ul>
     *   <li>empty — treated as an empty value</li>
     *   <li>quoted: {@code "value"} — quotes are stripped</li>
     *   <li>unquoted: {@code value} — used as-is</li>
     * </ul>
     *
     * @param line raw line from the input file
     * @return array of field values (empty string for empty fields),
     *         or {@code null} if any field has malformed quoting (e.g. {@code "abc"def"})
     */
    private static String[] parseLine(String line) {
        String[] parts = line.split(";", -1);
        String[] result = new String[parts.length];
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (p.isEmpty()) {
                result[i] = "";
                continue;
            }
            if (p.charAt(0) == '"') {
                // quoted field: must be properly closed, no inner quotes
                if (p.length() < 2 || p.charAt(p.length() - 1) != '"') return null;
                String inner = p.substring(1, p.length() - 1);
                if (inner.indexOf('"') >= 0) return null;
                result[i] = inner;
            } else if (p.indexOf('"') >= 0) {
                return null; // unquoted field with a quote inside — malformed
            } else {
                result[i] = p;
            }
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.err.println("Usage: java -Xmx1G -jar lng-grouper.jar <input-file>");
            System.exit(1);
        }

        long startTime = System.currentTimeMillis();

        // Pass 1: read file, parse, deduplicate, skip invalid lines
        List<String> rows = new ArrayList<>();
        Map<String, Integer> rowIndex = new HashMap<>();

        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(args[0]), StandardCharsets.UTF_8), 1 << 16)) {

            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] parsed = parseLine(line);
                if (parsed == null) continue;

                // store the original line for output, but use parsed values for grouping
                if (!rowIndex.containsKey(line)) {
                    rowIndex.put(line, rows.size());
                    rows.add(line);
                }
            }
        }

        int n = rows.size();
        parent    = new int[n];
        groupSize = new int[n];
        Arrays.fill(groupSize, 1);
        for (int i = 0; i < n; i++) parent[i] = i;

        // Pass 2: union rows sharing the same non-empty value in the same column
        // columnMap: column index -> (value -> first row index with that value in this column)
        Map<Integer, Map<String, Integer>> columnMap = new HashMap<>();

        for (int i = 0; i < n; i++) {
            String[] parts = parseLine(rows.get(i));
            if (parts == null) continue; // rows contains only pre-validated lines, never null
            for (int col = 0; col < parts.length; col++) {
                String val = parts[col];
                if (val.isEmpty()) continue;

                Map<String, Integer> valMap = columnMap.computeIfAbsent(col, k -> new HashMap<>());
                Integer prev = valMap.putIfAbsent(val, i);
                if (prev != null) {
                    union(prev, i);
                }
            }
        }

        rowIndex  = null;
        columnMap = null;

        // Collect group members by root
        Map<Integer, List<Integer>> groups = new HashMap<>();
        for (int i = 0; i < n; i++) {
            groups.computeIfAbsent(find(i), k -> new ArrayList<>()).add(i);
        }

        // Sort groups: largest first
        List<List<Integer>> sorted = new ArrayList<>(groups.values());
        sorted.sort((a, b) -> b.size() - a.size());

        long multiGroupCount = sorted.stream().filter(g -> g.size() > 1).count();

        String outputPath = writeResults(sorted, rows, multiGroupCount);

        long elapsed = System.currentTimeMillis() - startTime;
        System.out.println("Число групп с более чем одним элементом: " + multiGroupCount);
        System.out.printf("Время выполнения: %.2f сек%n", elapsed / 1000.0);
        System.out.println("Результат записи в: " + outputPath);
    }

    /**
     * Writes grouped results to {@code output.txt} in the working directory.
     * Groups are written in descending order of size.
     *
     * @param sorted         groups sorted by size descending (each group is a list of row indices)
     * @param rows           original raw lines indexed by their position
     * @param multiGroupCount number of groups containing more than one element
     * @return path of the output file
     * @throws IOException if the file cannot be written
     */
    private static String writeResults(List<List<Integer>> sorted, List<String> rows, long multiGroupCount) throws IOException {
        String outputPath = "output.txt";
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(outputPath), StandardCharsets.UTF_8)))) {

            pw.println("Число групп с более чем одним элементом: " + multiGroupCount);
            pw.println();

            for (int g = 0; g < sorted.size(); g++) {
                pw.println("Группа " + (g + 1));
                for (int idx : sorted.get(g)) {
                    pw.println(rows.get(idx));
                }
                pw.println();
            }
        }
        return outputPath;
    }
}
