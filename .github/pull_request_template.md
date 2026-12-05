## Summary
<!-- Describe what this PR changes and why -->

## Category
- [ ] Forensics core (hashing, metadata, keyword search, timeline)
- [ ] Concurrency / Parallelism (Threads, TaskQueue, Fork/Join, Parallel Merge Sort)
- [ ] Benchmarking / Reporting (Speedup, Efficiency, Markdown/JSON/CSV)
- [ ] Tests / CI / Documentation

## Verification Checklist
- [ ] Ran `.\scripts\test.ps1` and all tests passed
- [ ] Parallel engines pass `EquivalenceVerifier` against `SequentialEngine`
- [ ] No race conditions or unsynchronized shared mutable state introduced
- [ ] Documentation / `README.md` updated if CLI flags or outputs changed
