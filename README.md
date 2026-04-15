# lng-grouper

Groups rows from a large semicolon-delimited file by shared column values.

## Problem

Given a file where each line contains quoted fields separated by `;`:
```
"111";"123";"222"
"200";"123";"100"
"300";"";"100"
```

Two rows belong to the same group if they share the same non-empty value **in the same column**. Grouping is transitive — if A is grouped with B and B with C, all three are in one group.

## Algorithm

Uses **Union-Find (DSU)** with union-by-size and path halving.

For each column, a map tracks the first row index that contained a given value. When a subsequent row has the same value in the same column, the two rows are merged into one group via `union`. This avoids explicit graph construction and runs in near-linear time.

## Requirements

- Java 17+
- Maven 3.6+

## Build

```bash
mvn clean package
```

Produces `target/lng-grouper.jar`.

## Usage

```bash
java -Xmx1G -jar target/lng-grouper.jar /path/to/input.txt
```

Results are written to `output.txt` in the working directory.

## Output format

```
Число групп с более чем одним элементом: 1000

Группа 1
"79091456279";"79815345729";...

Группа 2
...
```

Groups are sorted by size in descending order.
