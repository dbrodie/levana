# Levana — AI Agent Guide

## Project

Levana is an open-source Android Hebrew calendar app for Orthodox Jewish users (Diaspora & Israel). It provides zmanim, Jewish holidays, Torah readings, personal events, and notifications; its calendar calculations and stored data work offline (network is used only for the GitHub update check on sideloaded installs and for naming the current location).

- Full product vision: `specs/PROJECT_SPEC.md`
- Technical decisions: `specs/ARCHITECTURE_SPEC.md`
- Design language and foundations (the UI design source): `specs/DESIGN.md`. A change to how a screen looks is designed against it and verified by comparing its renders to it; a change that deliberately changes a rule updates DESIGN.md too. Figma is retired (`specs/archive/FIGMA.md`, history only).
- Existing RFEs in `specs/rfes/` are historical references.

## Critical Frameworks

Do not substitute these — they are architectural commitments.

| Area | Framework |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Architecture | MVI (State / Intent / ViewModel / Screen per screen) |
| DI | Koin |
| Hebrew calendar engine | KosherJava |
| Storage | Room (structured data) + DataStore (preferences) |
| Async | Kotlin Coroutines + Flow |
| Notifications | WorkManager + AlarmManager |
| UI snapshot testing | Roborazzi |


## Build & Test

`.env` holds the machine paths Gradle needs (`JAVA_HOME`, `ANDROID_HOME`). Load it in the same command as Gradle and run from the worktree root for every change:

```bash
set -a && . ./.env && set +a && ./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The `-Dorg.gradle.daemon.registry.base` flag gives each checkout its own Gradle daemon. Pass it on every `./gradlew` call. A shared daemon keeps lint's classloader across builds, so a `clean` or an archived workspace in one worktree breaks lint (`NoClassDefFoundError`) in every other worktree on that daemon (TASK-96). A `clean` also breaks lint in the same checkout, so after `clean` run `./gradlew -Dorg.gradle.daemon.registry.base="$PWD/.gradle/daemon" --stop` before the next build (TASK-100). With the flag, `--stop` and `--status` reach only this checkout's daemon. Never run `./gradlew --stop` without the flag: it stops every agent's daemons. A daemon exits after 3 hours idle, or within seconds of its worktree being deleted. Each one uses up to about 2 GB of heap.

To check what the app computes for a date (times, holidays, parasha, candle lighting, fasts, Omer, reminders and their text) under any settings, run `scripts/dayinfo DATE [TO] [--city NAME] [--set field=value ...]` (see docs/DEVELOPMENT.md, "Day info"). It needs no emulator, so use it before reaching for one.

CI (`.github/workflows/ci.yml`) runs the same three tasks on every push to `master` and on the commit of every release tag; a tag publishes nothing unless they pass. Roborazzi screenshot verification is not part of CI (baselines are recorded on macOS), so screenshot changes are checked locally only.

## Task Workflow

- **One task → one agent, branch and worktree/workspace**, created through Paseo. Group only with explicit user instruction; sequence dependent tasks or queue them when concurrency is limited. Do not nest worktrees.
- **Task agent:** claim the task, record its implementation plan in Backlog.md before implementation, then implement, verify and commit on the task branch. Write anything else you find to the task's handover file (`backlog/handover/<task-id>.md`), not as a task or draft. Leave merging, pushing and completion to the coordinator.
- **Verification:** the build and test commands above. For a change to how a screen looks, the evidence is Roborazzi renders compared against `specs/DESIGN.md` (its "How to check a screen"): the screenshot tests and `scripts/dayinfo --render`, which run on the JVM with no emulator. Use an emulator (the `android-debug` skill) only for what Robolectric can't show faithfully: home-screen widgets on the launcher, notification delivery, alarms and WorkManager timing, system permission dialogs and the real location provider, process restarts and lifecycle, and real-device fonts, insets or performance. Each task that needs one uses its own emulator. Record the tested commit, results, limitations and evidence in the task notes; keep larger artifacts outside the worktree and reference their paths.
- **Store listing:** nothing under `fastlane/` (store text, screenshots, images, changelogs) is committed without the owner's explicit approval. A task that visibly changes a screen in a store screenshot, a claim in the store text, or a walkthrough feature gets the label `store-listing` and a one-line "Store listing:" note; the coordinator handles it at release. See `specs/STORE_LISTING.md`.
- **Coordinator:** when spawning a task agent, mark the task `In Progress` with its assignee on `master` and push, so the shared board shows it while the agent works on its branch. Review changes/evidence, integrate sequentially and test the combined result. With authorization: merge to `master` → push/confirm, including the CI run on `master` (`gh run list --workflow ci.yml -L 1`) → mark the task Done and push the task update → archive workspace/agent → delete merged branch. Do not request approval already granted. Retain the workspace if blocked or awaiting approval.

## Task Tracking

Use Backlog.md (`backlog`) for all task tracking. Tasks live in `backlog/` and are committed with the work.

- Run `backlog instructions overview` for usage guidance; this file governs the project workflow.
- Find work with `backlog task list --plain` and read it with `backlog task <id> --plain`.
- Assign the task and mark it `In Progress` when starting. Keep requirements, acceptance criteria, design, implementation plans, progress, verification evidence and handoff notes in the task.
- For larger changes, use a parent task for the overall requirements and design, with subtasks for implementation.
- New discoveries become drafts, never tasks: bugs noticed during other work, follow-ups, proposed spikes, review and audit findings. Drafts stay off `task list`, so agents only pick up validated work.
- Task agents do not create drafts on their branch (parallel branches would reuse the same draft ids). They write proposed drafts to a handover file for their task, `backlog/handover/<task-id>.md` (e.g. `backlog/handover/TASK-10.md`; the Backlog CLI ignores this folder), and commit it with their work. One section per draft:
  ```markdown
  ## Draft: <title>
  labels: <comma-separated>

  <full description: what was found, repro, evidence paths, originating task, proposal>
  ```
  At merge the coordinator files each section on `master` with `backlog draft create`, records the new draft ids in the task notes, and deletes the handover file in the same merge. Each task has its own file, so parallel branches never conflict on it. A single session working directly on `master` files drafts directly.
- Only the owner validates drafts: `backlog draft list --plain`, then `backlog draft promote <id>` (to `To Do`) or `backlog draft archive <id>`. The coordinator may promote a draft only when the owner says so in the session. `backlog task demote <id>` returns a task to drafts.
- Tasks are created directly only for work the owner asks for, and for subtasks that break down a parent task the owner already validated. Use dependencies only for work that actually blocks.
- Only the coordinator marks tasks `Done`, after verification, integration and a confirmed push. Agent completion alone does not mark a task Done.
