---
name: copilot-comments
description: Pull GitHub Copilot review comments from a pull request and fix the valid ones. Use when the user says "fix the copilot comments on PR 123", "address copilot review", "pull copilot feedback from <PR url>", or similar.
---

# Copilot PR Fixes

Fetch Copilot's review feedback on a PR, check each comment against the code, fix the ones that are correct, and report what was done.

## 1. Identify the PR

- Take the PR number or URL from the user's request. If they didn't give one, use the PR for the current branch: `gh pr view --json number,headRefName`.
- Get the repo with `gh repo view --json nameWithOwner --jq .nameWithOwner`.
- Make sure the local branch matches the PR's `headRefName`. If it doesn't, stop and ask before switching branches.

## 2. Fetch Copilot's comments

Copilot leaves feedback in two places. Fetch both:

```sh
# Inline review comments (file + line)
gh api repos/{owner}/{repo}/pulls/{number}/comments --paginate \
  --jq '.[] | select(.user.login | test("copilot"; "i")) | {id, path, line: (.line // .original_line), body}'

# Review summaries
gh api repos/{owner}/{repo}/pulls/{number}/reviews --paginate \
  --jq '.[] | select(.user.login | test("copilot"; "i")) | {id, state, body}'
```

**If `gh` fails** (for example, a sandbox blocks `~/.config/gh/hosts.yml`, or auth is missing), don't look for another way to get credentials. Give the user the commands to run themselves with the `!` prefix, piped through `| tee copilot-comments.json` so the output reaches the conversation and is saved to a file you can read. Then continue from that output.

## 3. Triage every comment before changing code

For each comment:

1. Read the code it refers to, with enough surrounding context to understand it. Comments on older commits may point at lines that have moved.
2. Classify it:
   - **Valid**: a real bug, a missed edge case, or a clear improvement that fits the codebase's conventions.
   - **Already addressed**: a later commit fixed it.
   - **Invalid or not applicable**: it misreads the code, conflicts with project conventions (check CLAUDE.md and the surrounding code), or is purely a matter of taste.
3. Don't apply suggestions blindly. Copilot is often confidently wrong. If you're unsure, say so instead of guessing.

## 4. Fix the valid comments

- Make minimal, focused changes that match the surrounding code's style, naming, and comment density.
- Follow the project's rules in CLAUDE.md (language, lint, test conventions).
- Add or update tests when a fix changes behavior.
- Run the relevant lint, type-check, and unit tests for the packages you touched. Report failures with their actual output.

## 5. Report

Summarize in a table:

| #   | File:line | Copilot said (short) | Verdict | Action |
| --- | --------- | -------------------- | ------- | ------ |

Then list the verification commands you ran and their results.

## Rules

- Don't commit, push, reply to comments, or resolve threads unless the user asks. These are outward-facing actions, so confirm first.
- If the user does ask you to reply, use `gh api repos/{owner}/{repo}/pulls/{number}/comments/{id}/replies -f body='...'` and show them the text before posting.
- Delete any temp files such as `copilot-comments.json` when you finish, and never commit them.
