# GitHub repository controls — team action required

These controls live in GitHub repository settings and cannot be encoded or verified by a source ZIP. Configure them on the private team repository:

1. Open **Settings → Branches → Add branch protection rule** for `main` (or the repository's ruleset equivalent).
2. Require a pull request before merging; require at least one approving review; dismiss stale approvals when new commits are pushed.
3. Require the `build-test-lint-images` GitHub Actions status check before merge.
4. Require conversation resolution and prevent force pushes/deletion of `main`.
5. Add the instructor/TAs as repository collaborators as instructed by the brief.
6. Make every teammate's feature branch merge through a reviewed PR; record issue/PR links in the final report.

Attach a screenshot or exported settings evidence to the submission. A ZIP file without `.git` cannot prove protected-branch settings, reviewer approvals or the required test-first commit sequence.

## TDD history evidence

For at least three features, provide the commit sequence showing (1) a failing test, (2) implementation making it pass, and (3) cleanup/refactoring. Useful command:

```bash
git log --oneline --decorate --all -- paylink/src/test paylink/src/main/java
```

Then link each test-first sequence to its PR and CI run. Do not recreate or backdate commits to simulate evidence.
