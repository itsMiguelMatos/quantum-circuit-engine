# Quantum Circuit Engine

A dependency-free Java 17 state-vector simulator for small ideal quantum circuits. It is designed as a reusable backend for teaching tools, circuit experiments, and algorithm prototyping. It computes complex amplitudes and samples measurement outcomes from the Born distribution; it does not use quantum hardware or claim quantum speedup.

## Quick start

Run the included JAR with Java 17 or newer:

```sh
java -jar dist/app.jar examples/bell.qc 10000 42
java -jar dist/app.jar examples/grover.qc 10000 42
java -jar dist/app.jar examples/ghz.qc 10000 42
```

The last arguments are the shot count and random seed. The CSV-style output includes each reported basis state's real and imaginary amplitudes, exact simulated probability, and observed count. The first line reports the circuit size and norm. Run `build.bat` on Windows or `./build.sh` on Unix to compile with a JDK. The scripts require no network or Maven installation. The Maven coordinates are `io.nidhogg:quantum-circuit-engine:1.0.0`; `mvn install` may need access to its build plugins.

## Circuit format

A text file begins with `qubits N`, followed by one operation per line. A hash starts a comment. The supported gates are H, X, Y, Z, S, T, RX, RY, RZ, CX, CZ and SWAP. Rotation arguments are radians. Two-qubit gates receive the control and target (or the two swap positions). Qubit 0 is the least significant bit of the computational basis label.

```text
qubits 2
H 0
CX 0 1
```

This circuit creates (|00> + |11>)/sqrt(2). The exact probabilities are 0.5 for each outcome. In a run with 10,000 shots and seed 42, the respective counts were 4,956 and 5,044. The included Grover circuit marks |11> with CZ and performs one diffusion iteration. It yields |11> with probability 1, up to floating-point error and an irrelevant global phase. This is a fixed two-qubit example, not a general oracle compiler.

## Library integration

```java
import io.nidhogg.quantum.StateVector;
import java.util.Random;

var state = new StateVector(2);
state.h(0);
state.cx(0, 1);
var rng = new Random(42);
int first = state.measure(0, rng);
int second = state.measure(1, rng);
assert first == second;
```

`measure` mutates the state using projective collapse and normalization. `sample` instead represents repeated preparations of the same state and does not mutate it. The circuit DSL supports unitary gates only; interleaved measurements are available through the Java API. Each execution constructs a fresh state. `StateVector` is mutable and not thread-safe; allocate a separate instance per concurrent experiment.

## Algorithm and design

The state is stored in two primitive double arrays (real and imaginary parts), each of length 2^n. The initial amplitude of |0...0> is one. Single-qubit operations update disjoint index pairs separated by 2^q using a complex 2x2 matrix. CX and SWAP exchange selected pairs, and CZ negates amplitudes selected by a bit mask. This avoids allocating a dense 2^n by 2^n gate matrix.

```mermaid
flowchart LR
    A[Text circuit] --> B[Parser and validation]
    B --> C[Immutable operation sequence]
    C --> D[Complex state vector]
    D --> E[Gate kernels]
    E --> D
    D --> F[Born probabilities]
    F --> G[Cumulative distribution]
    G --> H[Shot counts]
```

Measurement probabilities are squared amplitude magnitudes. Full-state sampling builds a cumulative distribution, then uses binary search for each independent draw. Single-qubit collapse computes the two marginal probabilities, samples an outcome, zeros the incompatible basis amplitudes, and renormalizes the surviving branch. Norm checks reject significant numerical drift rather than silently producing invalid distributions.

| Component | Responsibility |
| --- | --- |
| `StateVector.java` | Complex arithmetic, bit-indexed gate kernels, collapse and sampling |
| `Circuit.java` | Gate definitions, validated immutable operation list and file parsing |
| `Main.java` | CLI argument handling and measurement report |
| `examples/` | Bell, GHZ, phase interference and a two-qubit Grover search |

## Complexity and limits

For n qubits and g gates, execution takes O(g * 2^n) time and O(2^n) memory. Sampling s shots takes O(2^n + s*n) time with O(2^n) additional storage. At the 20-qubit limit, the amplitude arrays use 16 MiB; sampling adds approximately 16 MiB for counts and cumulative probabilities, excluding JVM overhead. The parser limits circuits to 10,000 operations and 1 MiB input. Large circuits can still take considerable time. There is no density-matrix simulation, noise model, hardware adapter, OpenQASM compatibility, or general quantum compiler. Do not use seeded samples as cryptographic randomness.

## Validation

Compiled with JDK 21 targeting Java 17. Local checks exercised Bell amplitudes, correlated collapse, Hadamard and Pauli Y inverses, complex phases, rotations, controlled gates, SWAP, deterministic sampling, Grover search and invalid parameters. The temporary validation harness is not included. Native Windows execution and Maven builds were not verified.
