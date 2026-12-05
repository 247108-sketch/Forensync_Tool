# ForenSync — Parallel Digital Forensics Evidence Triage & Performance Comparison System

ForenSync is a Java 21 digital forensics triage and concurrency benchmarking tool. It traverses evidence directories, computes streaming **SHA-256** cryptographic hashes, extracts filesystem metadata and magic-byte file types, performs case-insensitive keyword searches, builds chronological forensic timelines, compares **Sequential** vs. **Parallel** execution architectures, and exports structured case reports.

---

## Key Capabilities

1. **Digital Forensics Triage Core**
   - **SHA-256 Hashing (`FileHasher`)**: Streaming 64 KB buffered `MessageDigest` calculation to prevent out-of-memory errors on large artifacts.
   - **Metadata & File Signature Inspection (`MetadataReader`)**: Reads `BasicFileAttributes` (size, created/modified/accessed timestamps, hidden, read-only, symlink flags) and probes file headers for magic bytes (`PNG`, `PDF`, `JPEG`, `GIF`, `ZIP`, `GZIP`, `ELF`, `PE/DOS`, `SQLite`, and text formats).
   - **Keyword Search (`KeywordSearcher`)**: Multi-keyword case-insensitive scanning over text-eligible files, recording hit counts, line numbers, and sample snippets while safely skipping binary files.
   - **Chronological Timeline (`TimelineEvent`)**: Extracts `CREATED`, `MODIFIED`, `ACCESSED`, and `KEYWORD_HIT` events sorted deterministically.

2. **Sequential vs. Parallel Execution Engines**
   - **`SequentialEngine`**: Single-threaded baseline triage + `SequentialMergeSort`.
   - **`ThreadQueueEngine`**: Producer thread + configurable worker `Thread` pool backed by a custom bounded **`EvidenceTaskQueue`** (`synchronized`, `wait()`, `notifyAll()`), **`SynchronizedResultCollector`**, and **`ParallelMergeSort`**.
   - **`ForkJoinEngine`**: Work-stealing `ForkJoinPool` + `RecursiveTask` divide-and-conquer file triage paired with **`ParallelMergeSort`** (`RecursiveAction`).

3. **Performance Metrics & Equivalence Verification**
   - Reports **Triage Time**, **Sort Time**, **Total Time**, **Throughput (MB/s & files/s)**, **Speedup**, and **Efficiency**:
     $$\text{Speedup } S_p = \frac{T_{\text{seq}}}{T_{\text{par}}}, \qquad \text{Efficiency } E_p = \frac{S_p}{p} \times 100\%$$
   - **`EquivalenceVerifier`** validates that both parallel engines produce the exact same file count, byte totals, SHA-256 hashes, keyword hit counts, and sorted timeline as the sequential baseline.

4. **Case Report Exports (`CaseReportExporter`)**
   - `case-report.md` — Executive summary, benchmark table, keyword hit table, inventory & timeline preview
   - `case-report.json` — Machine-readable benchmark metrics and full evidence inventory
   - `evidence-inventory.csv` — Spreadsheet-ready file metadata and SHA-256 hashes
   - `forensic-timeline.csv` — Complete chronologically sorted timeline

---

## Project Structure

```text
ForenSync/
├── .github/
│   ├── pull_request_template.md
│   └── workflows/ci.yml
├── scripts/
│   ├── build.ps1
│   ├── test.ps1
│   └── run-demo.ps1
├── src/
│   ├── main/java/com/forensync/
│   │   ├── Main.java
│   │   ├── benchmark/      (PerformanceComparator, EquivalenceVerifier)
│   │   ├── concurrency/    (EvidenceTask, EvidenceTaskQueue, SynchronizedResultCollector)
│   │   ├── core/           (FileDiscovery, FileHasher, MetadataReader, KeywordSearcher, EvidenceProcessor)
│   │   ├── engine/         (TriageEngine, SequentialEngine, ThreadQueueEngine, ForkJoinEngine)
│   │   ├── model/          (BenchmarkResult, EvidenceFileRecord, ExecutionMode, KeywordMatch, TimelineEvent, TriageConfig)
│   │   ├── report/         (CaseReportExporter, ConsolePrinter)
│   │   ├── sort/           (SequentialMergeSort, ParallelMergeSort)
│   │   └── util/           (SampleEvidenceGenerator)
│   └── test/java/com/forensync/
│       ├── TestRunner.java
│       ├── Assertions.java
│       └── *Test.java
├── CONTRIBUTING.md
└── README.md
```

---

## Quick Start (JDK 21, Zero External Dependencies)

### 1. Run Automated Tests
```powershell
.\scripts\test.ps1
```

### 2. Run Interactive Synthetic Evidence Benchmark
Generates a synthetic forensic evidence directory (`demo-evidence/`), compares Sequential vs. Threads+Queue vs. Fork/Join, and writes reports to `reports/`:
```powershell
.\scripts\run-demo.ps1 -Files 200 -Kb 128 -Threads 4 -Runs 3
```

### 3. Triage a Custom Evidence Directory
```powershell
.\scripts\build.ps1
java -cp out\main com.forensync.Main `
  --target C:\path\to\evidence `
  --output .\reports `
  --keywords "password,confidential,exfiltrate,bitcoin" `
  --threads 8 `
  --runs 3 `
  --case-id "IR-2026-042"
```

---

## GitHub Workflow & CI
- Every push or Pull Request targeting `main` triggers [`.github/workflows/ci.yml`](.github/workflows/ci.yml), which compiles all Java 21 sources, executes the full `TestRunner` suite, and runs a CLI benchmark smoke test verifying all 4 report artifacts.
- See [CONTRIBUTING.md](CONTRIBUTING.md) for the branch naming and PR checklist workflow.
