# Contributing to ForenSync

ForenSync follows a structured GitHub branch and Pull Request workflow so every forensic feature and concurrency optimization is reviewed and verified by automated tests before reaching `main`.

## Branching Model
- `main`: Always buildable and passes all automated tests and equivalence checks. Direct commits to `main` are discouraged once the remote repository is configured with branch protection.
- `feature/<topic>`: New forensic capabilities or concurrency improvements (e.g., `feature/sha256-hasher`, `feature/task-queue`, `feature/parallel-merge-sort`, `feature/report-exporter`).
- `fix/<issue>`: Bug fixes or synchronization defect patches.

## Standard Pull Request Workflow
1. Create a branch from `main`:
   ```bash
   git checkout -b feature/my-change
   ```
2. Implement changes with unit/integration tests under `src/test/java/com/forensync/`.
3. Run the local test suite before committing:
   ```powershell
   .\scripts\test.ps1
   ```
4. Commit with a clear message, push your branch, and open a Pull Request using `.github/pull_request_template.md`:
   ```bash
   git add .
   git commit -m "feat: describe change"
   git push -u origin feature/my-change
   ```
5. Ensure the **ForenSync CI** GitHub Actions workflow passes all checks (compilation, `TestRunner`, and CLI smoke benchmark) before merging.
