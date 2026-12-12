# Project Context: Android Calculator App

## Project Overview
A clean, modern Android Calculator application supporting the four basic arithmetic operations (addition, subtraction, multiplication, division), decimal numbers, clear/delete actions, and full edge-case handling (division by zero, consecutive operators, overflow/long numbers).

## Tech Stack & Standards
- **Language:** Kotlin (100%)
- **UI:** Jetpack Compose + Material 3
- **Architecture:** MVVM + Clean Domain Layer (Unidirectional Data Flow)
- **State Management:** `StateFlow` + `sealed interface` for UI State, Events, and Side Effects
- **Precision:** `java.math.BigDecimal` MUST be used for all arithmetic calculations (never `Double` or `Float`).
- **Testing:** JUnit4/5, Kotlin Coroutines Test, Turbine (for Flow testing).
- **Simplicity Rule:** Keep the implementation lean and proportional to a calculator app. Do NOT add unnecessary infrastructure (e.g., Room DB, Retrofit, over-engineered DI modules if simple constructor injection or lightweight Hilt suffices).

## Build & Test Commands
- Compile project: `./gradlew assembleDebug`
- Run unit tests: `./gradlew testDebugUnitTest`

## Multi-Agent Workflow (Mandatory for every task)
When executing implementation tasks from the plan, follow this strict pipeline:
1. **Plan First (`android-architect` / Plan Mode):** Always start in Plan Mode before writing code. Export approved plans to `docs/architecture-plan.md` and task breakdowns to `docs/tasks.md`.
2. **Develop (`android-dev`):** Delegate coding tasks to the `android-dev` sub-agent, which strictly follows `.claude/skills/android-architecture/SKILL.md` and `.claude/skills/android-compose-ui/SKILL.md`.
3. **Verify & Test (`android-qa`):** Delegate test creation and execution to the `android-qa` sub-agent using `.claude/skills/android-review-qa/SKILL.md`. Ensure `./gradlew testDebugUnitTest` passes.
4. **Code Review (`android-reviewer`):** Delegate a final read-only code review to `android-reviewer` using `.claude/skills/android-review-qa/SKILL.md`. Fix any critical or major findings before concluding the task.
