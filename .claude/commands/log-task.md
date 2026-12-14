---
description: Write and commit a plain-text transcript (all prompts and model feedback, start to finish) for a task to docs/logs/<task-id>-transcript.txt
argument-hint: <task-id>, e.g. T2
---

Create a transcript for task **$ARGUMENTS** and commit it on the current branch.

## What the file is
A single plain-text file, `docs/logs/$ARGUMENTS-transcript.txt`, containing every prompt and every piece of model feedback in this session, from the beginning to the end, in the order they happened. It is a transcript, not a summary.

## 1. Write the file
- Start from the first user message of this session and go to the last one before this command.
- Include, in order:
  - Every user message, copied exactly as written (including the expanded text of slash commands such as `/run-task`), labelled `USER:`.
  - Every model response and feedback message, labelled `CLAUDE:`, copied as written. This includes the summaries and answers shown to the user.
  - Sub-agent reports that came back to this session, labelled `AGENT <name>:`, copied as written.
  - Tool calls and their results that are shown to the user (for example test runs and their outcome), labelled `TOOL:`, with the command and the output that matters.
- Do not paraphrase, shorten, reorder or fix typos. Do not add commentary inside the transcript.
- Do not include content from the file itself beyond what the messages show.
- Plain text only: no markdown headings or block quotes.

## 2. Commit only the transcript
- Stage the file: `git add docs/logs/$ARGUMENTS-transcript.txt`.
- Commit only that path, so other staged files are left out:
  `git commit -m "docs: add session transcript for $ARGUMENTS" -- docs/logs/$ARGUMENTS-transcript.txt`
- Do not push.

## 3. Report
Give the commit hash and the transcript path.
