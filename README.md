# FJSP-AD-TVS instance generator

Java generator and data for 49 flexible job-shop scheduling instances with
assembly and disassembly precedence, AGV transport, and speed-dependent energy
consumption. The instances extend 10 Brandimarte, 21 Barnes–Chambers, and 18
Dauzère-Pérès–Paulli benchmarks.

The original inputs are in [data/fjsp](data/fjsp) and the generated JSON files
are in [instances](instances). The [format documentation](docs/FORMAT.md)
describes the fields and construction rules.

## Generate the instances

Run from the repository root with JDK 17 or later and Maven.

```sh
mvn package
java -jar target/fjsp-ad-tvs-instance-generator.jar data/fjsp target/recreated
```

Without arguments, the generator reads `data/fjsp` and overwrites the
corresponding JSON files in `instances`.

## Benchmark sources

- Brandimarte P (1993). Routing and scheduling in a flexible job shop by tabu
  search. *Annals of Operations Research* 41(3):157–183.
  [DOI](https://doi.org/10.1007/BF02023073).
- Chambers JB, Barnes JW (1996). Tabu search for the flexible-routing job shop
  problem. Technical Report ORP96-10, University of Texas at Austin.
- Dauzère-Pérès S, Paulli J (1997). An integrated approach for modeling and
  solving the general multiprocessor job-shop scheduling problem using tabu
  search. *Annals of Operations Research* 70:281–306.
  [DOI](https://doi.org/10.1023/A:1018930406487).
