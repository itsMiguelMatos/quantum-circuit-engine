# Search for |11> among four basis states: one Grover iteration.
qubits 2
H 0
H 1
CZ 0 1
# Diffusion (up to global phase)
H 0
H 1
X 0
X 1
CZ 0 1
X 0
X 1
H 0
H 1
