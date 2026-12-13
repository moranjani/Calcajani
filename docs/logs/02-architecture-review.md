 ▐▛███▛█   Claude Code v2.1.346
▝▜██████▀  Haiku 5.5 · Claude Team
 ▝▝   ▝▝   ~/Dev/Android/Calcajani


❯ Read .claude/CLAUDE.md and all skills under .claude/skills/. Use the          
  android-architect sub-agent to design a clean, lean architecture for our      
  Android Calculator app and break the work into small, independent, PR-sized   
  tasks. Write the full technical design to docs/architecture-plan.md and the   
  ordered task checklist to docs/tasks.md. Do not write any production code     
  yet.                                                                          

  Listed 2 directories, ran 1 shell command (ctrl+o to expand)

⏺ android-architect(Design calculator architecture and tasks)
  ⎿  Backgrounded agent (↓ to manage · ctrl+o to expand)

⏺ The architect agent is working through the design now. I'll wait for its
  completion notification before reviewing the two documents.

✻ Brewed for 16s · done Saturday 5:03 PM

❯ /agents                                                                       
  ⎿  The /agents wizard has been removed.

     Ask Claude to create or update subagents for you (e.g. "create a code-reviewer subagent that ..."),
     or edit the files directly:
       • .claude/agents/       (this project)
       • ~/.claude/agents/     (all projects)

     Docs: https://code.claude.com/docs/en/sub-agents

› Message from android-architect
  I wrote the architecture plan and the task list. These are the only files I
  created; no production code, Gradle or test files were touched.
  - /Users/moran/Dev/Android/Calcajani/docs/architecture-plan.md
  - /Users/moran/Dev/Android/Calcajani/docs/tasks.md

  Key decisions:
  - **Code layout:** a pure-Kotlin `domain/` folder holds the calculation
  engine, display formatter and input rules. ViewModel and Compose code live in
  `ui/calculator/`.
  - **Error type:** the QA checklist's `Result.Failure(...)` becomes
  `CalculationResult.Failure(CalculatorError.DivisionByZero)`. Naming it
  `Result` would clash with Kotlin's built-in `Result`.
  - **No Hilt:** plain constructor defaults plus `viewModel {
  CalculatorViewModel() }`.
  - **No dispatcher:** calculation runs synchronously in `onAction`. It takes
  microseconds, and running it in the background could let a digit tap get ahead
  of `=`. This deliberately departs from the skill's sample.
  - **No `ConsumeError`:** an error stays on the display until the next input,
  so it isn't a one-time event.
  - **Limits:** numbers are capped at 15 digits and use `toPlainString()`, so
  scientific notation never appears.
  - **Tasks:** 7 PRs (T1 dependencies, T2 domain, T3 input rules, T4 ViewModel,
  T5 stateless UI, T6 screen wiring, T7 review). T1 and T2 can run in parallel.

  Open decisions for the user (my recommended default in brackets):
  - D1: does `×` / `÷` go before `+` / `−`, so `2+3×4` = 14 [yes]?
  - D2: carry results forward as displayed, 15 digits [yes]?
  - D3: show an Overflow error at 10^15 or more instead of scientific notation
  [error]?
  - D4: survive the OS killing the app [not in v1]?
  - D5: add `±` or `%` keys [no]?
  - D6: does `5 + =` give `5` [yes]?
  - D7: are operators ignored while an error is shown [yes]?

  Library versions are left to T1, which must confirm they sync with AGP 9.5.3.

  Ran 1 shell command (ctrl+o to expand)

⏺ Agent "Design calculator architecture and tasks" finished · 5m 52s

⏺ The architecture and task checklist are written, and no production code was
  touched. The only new files are docs/architecture-plan.md and docs/tasks.md,
  both untracked and uncommitted.

  Design (MVVM + pure Kotlin domain, no Hilt)
  - Domain: a pure-Kotlin engine evaluates the expression with BigDecimal, with
    ×/÷ binding tighter than +/−. Division by zero and overflow (15-digit cap)
    return typed errors, and the display formatter never produces scientific
    notation. An immutable input state machine handles leading zeros, double
    decimals, consecutive operators, delete and clear.
  - Presentation: a single CalculatorUiState, a CalculatorAction sealed
    interface, and a CalculatorViewModel with one onAction entry point. The
    Compose side is a stateful screen over a stateless CalculatorContent wrapped
    in Scaffold.
  - DI: plain constructor defaults, no Hilt, because the object graph has no
    scopes or Android dependencies.
  - Dispatchers: evaluation runs synchronously on the main thread. Each
    evaluation takes microseconds, and a background dispatcher could let a digit
    tap overtake =. This departs from the skill's sample, and the plan says so.

  Tasks (7 PRs, each leaving assembleDebug and testDebugUnitTest green)
  - T1: build and test dependencies
  - T2: domain model, engine and formatter (can run in parallel with T1)
  - T3: input state machine
  - T4: ViewModel and UI state
  - T5: stateless Compose UI
  - T6: screen wiring and MainActivity
  - T7: final android-reviewer pass and fixes

  Open decisions (the plan lists a recommended default for each; I have not
  confirmed them with you)
  - D1: precedence, so 2+3×4 = 14
  - D2: results carry forward as displayed, at 15 digits
  - D3: overflow shows an error at 10^15 or above
  - D4: no process-death restoration in v1
  - D5: no ± or % keys
  - D6: 5 + = gives 5
  - D7: operators are ignored while an error is shown

  The plan is marked "Proposed (awaiting approval)". Reply with any decisions
  you want changed, and I'll proceed with T1 through the android-dev, android-qa
  and android-reviewer pipeline if you want that next.

✻ Brewed for 10s · done Saturday 5:09 PM

※ recap: Goal: a lean architecture and PR-sized task list for the calculator app. Both docs are written in docs/ and uncommitted. Next: you confirm or change the open decisions D1 to D7, then I start T1. (turn off recaps in /config)

❯ /export docs/logs/01-planning.md                                              
  ⎿  Conversation exported to
     /Users/moran/Dev/Android/Calcajani/docs/logs/01-planning.md

※ recap: Goal: a lean architecture and PR-sized task list for the calculator app. Both docs are written in docs/ and uncommitted. Next: you confirm or change the open decisions D1–D7, then I start task T1. (turn off recaps in /config)

❯ Before we dive into the sections, please generate a clear Mermaid diagram     
  (class/component interaction and data flow) showing which class talks to      
  which across the UI, ViewModel, and Domain layers, and add it to              
  docs/architecture-plan.md.                                                    
  Then, even though you already generated an initial draft of the task          
  breakdown, let's review docs/architecture-plan.md across all 8 sections, one  
  section at a time, before touching any code.                                  
  For each section:                                                             
  1. Explain the technical decisions and trade-offs in plain, clear language.   
  2. Highlight any potential over-engineering or unnecessary complexity for a   
  basic calculator app.                                                         
  3. Pause and wait for my questions or adjustments.                            
     Only when I reply "section finalized", update docs/architecture-plan.md    
  with any agreed changes and move on to the next section. Once all 8 sections  
  are finalized, we will sync docs/tasks.md so it aligns 100% with the approved 
  architecture.                                                                 
     Start by showing me the Mermaid diagram and Section 1.                     

  Read 1 file (ctrl+o to expand)

⏺ Update(docs/architecture-plan.md)
  ⎿  Added 83 lines
       5 
       6  ---
       7 
       8 +## 0. Architecture Diagram                                     
       9 +                                                               
      10 +### 0.1 Component and dependency map                           
      11 +Arrows point from the caller to the callee. Each layer may only
         + call the layer below it.                                      
      12 +                                                               
      13 +```mermaid                                                     
      14 +flowchart TD                                                   
      15 +    subgraph UI["UI layer · ui/calculator"]                    
      16 +        MA["MainActivity"]                                     
      17 +        CS["CalculatorScreen<br/>stateful · collects state"]   
      18 +        CC["CalculatorContent<br/>stateless · Scaffold"]       
      19 +        DS["CalculatorDisplay"]                                
      20 +        KP["CalculatorKeypad + CalculatorKey<br/>key data → Cal
         +culatorAction"]                                                
      21 +    end                                                        
      22 +                                                               
      23 +    subgraph VM["ViewModel layer · ui/calculator"]             
      24 +        VMC["CalculatorViewModel<br/>onAction(action) · single 
         +source of truth"]                                              
      25 +        MAP["toUiState() mapper<br/>CalculatorUiState.kt"]     
      26 +        FLOW[("uiState: StateFlow&lt;CalculatorUiState&gt;")]  
      27 +    end                                                        
      28 +                                                               
      29 +    subgraph DOM["Domain layer · pure Kotlin, no android.*"]   
      30 +        IN["CalculatorInput<br/>immutable editing state machine
         +"]                                                             
      31 +        ENG["CalculatorEngine<br/>BigDecimal evaluation"]      
      32 +        FMT["DisplayFormatter<br/>BigDecimal → String"]        
      33 +        TYPES["MathOperator · ExpressionToken<br/>CalculationRe
         +sult · CalculatorError · CalculatorLimits"]                    
      34 +    end                                                        
      35 +                                                               
      36 +    MA -->|"setContent"| CS                                    
      37 +    CS -->|"viewModel { CalculatorViewModel() }"| VMC          
      38 +    CS -->|"collectAsStateWithLifecycle()"| FLOW               
      39 +    CS -->|"uiState, viewModel::onAction"| CC                  
      40 +    CC --> DS                                                  
      41 +    CC --> KP                                                  
      42 +    KP -->|"CalculatorAction"| VMC                             
      43 +                                                               
      44 +    VMC -->|"apply action"| IN                                 
      45 +    VMC -->|"Equals: evaluate(tokens)"| ENG                    
      46 +    VMC -->|"format(value)"| FMT                               
      47 +    VMC -->|"input.toUiState()"| MAP                           
      48 +    MAP -->|"_uiState.update"| FLOW                            
      49 +                                                               
      50 +    IN --> TYPES                                               
      51 +    ENG --> TYPES                                              
      52 +    FMT --> TYPES                                              
      53 +```                                                            
      54 +                                                               
      55 +### 0.2 Data flow for one key press (`=` example)              
      56 +```mermaid                                                     
      57 +sequenceDiagram                                                
      58 +    actor User                                                 
      59 +    participant KP as CalculatorKeypad                         
      60 +    participant CS as CalculatorScreen                         
      61 +    participant VM as CalculatorViewModel                      
      62 +    participant IN as CalculatorInput                          
      63 +    participant EN as CalculatorEngine                         
      64 +    participant FM as DisplayFormatter                         
      65 +    participant ST as uiState StateFlow                        
      66 +                                                               
      67 +    User->>KP: taps "="                                        
      68 +    KP->>CS: onAction(CalculatorAction.Equals)                 
      69 +    CS->>VM: viewModel::onAction(Equals)                       
      70 +    VM->>IN: tokensForEvaluation()                             
      71 +    IN-->>VM: [Number, Operator, Number]                       
      72 +    VM->>EN: evaluate(tokens)                                  
      73 +    alt Success(value)                                         
      74 +        EN-->>VM: CalculationResult.Success                    
      75 +        VM->>FM: format(value)                                 
      76 +        FM-->>VM: "18.5"                                       
      77 +        VM->>IN: withResult("18.5")                            
      78 +    else Failure(error)                                        
      79 +        EN-->>VM: CalculationResult.Failure                    
      80 +        VM->>IN: withError(error)                              
      81 +    end                                                        
      82 +    VM->>ST: _uiState.update { input.toUiState() }             
      83 +    ST-->>CS: new CalculatorUiState                            
      84 +    CS-->>KP: recompose display and keypad                     
      85 +```                                                            
      86 +                                                               
      87 +Rule of thumb: the UI never imports domain classes except `Calc
         +ulatorAction`-level types, the ViewModel is the only class that
         + calls the engine or formatter, and the domain never calls back
         + up.                                                           
      88 +                                                               
      89 +---                                                            
      90 +                                                               
      91  ## 1. Scope and Non-Goals
      92 
      93  **In scope**

⏺ Update(docs/architecture-plan.md)
  ⎿  Added 1 line, removed 1 line
      84      CS-->>KP: recompose display and keypad
      85  ```
      86 
      87 -Rule of thumb: the UI never imports domain classes except `Calc
         -ulatorAction`-level types, the ViewModel is the only class that
         - calls the engine or formatter, and the domain never calls back
         - up.                                                           
      87 +Rule of thumb: the ViewModel is the only class that calls the e
         +ngine or formatter, the UI only sees `CalculatorUiState` and `C
         +alculatorAction` (plus the `MathOperator` and `CalculatorError`
         + value types they carry), and the domain never calls back up.  
      88 
      89  ---
      90 

⏺ I added the Mermaid diagrams to docs/architecture-plan.md as section 0: a
  component and dependency map, and a sequence diagram for one = press. The map
  shows the UI, ViewModel and Domain layers, with each layer calling only the
  one below it.

  Section 1: Scope and Non-Goals

  What it decides
  - In scope: +, −, ×, ÷ with standard precedence (2 + 3 × 4 = 14), decimal
    entry, AC, ⌫, and the edge cases from the spec. One screen, portrait and
    landscape, light and dark.
  - Out of scope for v1: history, memory keys, %, ±, parentheses, scientific
    functions, thousands separators, navigation, persistence, networking, Hilt,
    and restoring state after the OS kills the app.
  - Negatives: entered by subtraction (0 − 5) or produced by results (3 − 8 = 
    -5). There is no ± key.

  Trade-offs
  - Precedence is the biggest complexity driver in this section. Standard
    precedence needs a two-pass evaluator: fold ×/÷ first, then sum. A plain
    left-to-right calculator that evaluates on each operator press is simpler,
    but gives 2 + 3 × 4 = 20. Phone calculators use precedence, so I kept it.
    Say if you would rather have the simpler version.
  - No ± key. This is the cost of keeping the keypad small. Typing a negative
    number takes 0 − 5, which is slightly awkward but acceptable for a basic
    calculator.
  - Limits: numbers are capped at 15 digits, so anything larger shows an error
    instead of scientific notation. That keeps the display formatter simple.

  Over-engineering check: I see nothing to cut in section 1 itself. The
  non-goals list is what keeps the project small. Portrait and landscape, and
  light and dark, cost almost nothing with Compose Material 3.

  Reply with your questions or changes to section 1. When you're happy with it,
  reply "section finalized" and I'll record any agreed changes and move on to
  section 2.

✻ Sautéed for 23s · done 2:54 PM

※ recap: Goal: a reviewed architecture plan for the calculator app, then a synced task list. Now waiting on your feedback for section 1 of docs/architecture-plan.md. Next action: you reply with changes or "section finalized". (turn off recaps in /config)

❯ i don't like the (0-5), let's handle -5                                       

⏺ You're right that typing 0 − 5 for a negative is awkward. I'd add a ± key that
  toggles the sign of the number you're entering, or of the last result.

  This reverses non-goal D5 in section 1. It also affects two later sections:
  the input rules in section 3 and the keypad layout in section 4.

  - Behaviour: ± on a number adds or removes the leading -. On an empty entry,
    it starts a negative number. After =, it negates the result. It does nothing
    while an error is showing.
  - Keypad: the bottom row becomes [±] [0] [.] [=], which is four keys in four
    columns. That removes the double-width 0 and gives a plain 4×5 grid with no
    spans.

  I haven't changed docs/architecture-plan.md yet, since you haven't finalized
  section 1. Does this match what you meant? If so, I'll record the change when
  you reply "section finalized".

✻ Sautéed for 8s · done 3:33 PM

❯ yes, add the ± key, but update the  docs/architecture-plan.md only after we   
  finish reviewing everything                                                   

⏺ Got it. I won't edit docs/architecture-plan.md until all eight sections are
  reviewed. I'm tracking the ± key change as pending, along with the others
  below.

  Pending changes, to apply at the end:
  1. §1 Scope: remove the "no ± key" non-goal, and change D5 from "omit ±/%" to
     "add ±, omit %".
  2. §3 Input model: add a ± action with these rules:
     - On a number, toggle its leading -.
     - On an empty entry, start a new number -.
     - After =, negate the result.
     - In error state, ignore it.
     - The digit cap still counts digits only, not the sign.
  3. §4 Keypad: the bottom row becomes [±] [0] [.] [=], a plain 4×5 grid with no
     double-width keys. The test tag is btn_negate.
  4. §4 Actions: add CalculatorAction.Negate.
  5. Diagram §0: no change needed.

  Section 1 still has the ± change to finalize. Reply "section finalized" and
  I'll move on to section 2, the package layout.

✻ Brewed for 5s · done 3:35 PM

❯ section finalized                                                             
⏺ Section 1 is marked finalized. I'm holding the doc edits until the review is
  done, so I'll keep going.

  Section 2: Package Layout

  What it decides
  - domain/ is pure Kotlin with no android.* or androidx.* imports. It holds the
    engine, the formatter, the input state machine, and the model types.
  - ui/calculator/ holds the ViewModel, the UI state and actions, the screen,
    and a components/ subfolder for the display, keypad and key model.
  - Tests mirror this structure.

  Trade-offs
  - Keeping domain/ separate from ui/ is worth it. Domain tests run as plain JVM
    tests with no Android runtime, and the no-Android-imports rule is easy to
    check with a grep.
  - The layout is more granular than a calculator needs. domain/ has four
    subpackages (model/, engine/, format/, input/) and five model files, one of
    them just a single const. components/ has four files for what is roughly one
    display and one keypad.

  Over-engineering check: this is the first section with real excess. I'd
  flatten it:
  - domain/ as one folder with about four files: CalculatorEngine.kt,
    DisplayFormatter.kt, CalculatorInput.kt, and CalculatorTypes.kt for
    MathOperator, ExpressionToken, CalculationResult, CalculatorError and the
    15-digit constant.
  - ui/calculator/ with CalculatorViewModel.kt, CalculatorUiState.kt (state,
    actions and mapper together), and CalculatorScreen.kt. The keypad, display
    and key model go in one CalculatorComponents.kt, or two files at most.

  Same architecture, roughly half the files. Each file would still have one
  clear purpose.

  Do you want the flattened layout, or the current one? Reply "section
  finalized" to lock section 2, or tell me what to change.

✻ Cooked for 7s · done 3:36 PM

※ recap: Goal: design the calculator architecture, reviewed section by section before any code. Sections 1 is finalized; we're on section 2 (package layout). Next: you choose the flattened or current layout, then say "section finalized".

❯ Use the flattened layout                                                      

⏺ Flattened layout noted. I'll apply it to the plan when the review is finished,
  not now.

  Pending change (§2 Package Layout):
  com.example.calcajani
  ├── MainActivity.kt
  ├── domain/                          // pure Kotlin, no android.* / androidx.*
  │   ├── CalculatorEngine.kt
  │   ├── DisplayFormatter.kt
  │   ├── CalculatorInput.kt           // immutable editing state machine
  │   └── CalculatorTypes.kt           // MathOperator, ExpressionToken, 
  CalculationResult,
  │                                    // CalculatorError, MAX_DIGITS
  └── ui/
      ├── theme/                       // existing
      └── calculator/
          ├── CalculatorViewModel.kt
          ├── CalculatorUiState.kt     // state, CalculatorAction, toUiState() 
  mapper
          ├── CalculatorScreen.kt      // stateful screen + stateless content
          └── CalculatorComponents.kt  // display, keypad, key model, error text

  Tests mirror this structure. Reply "section finalized" to lock section 2 and
  move on to section 3, the input model and the editing rules.

✻ Baked for 6s · done 3:42 PM

❯ section finalized                                                             

⏺ Section 3: Input Model, Engine and Formatter

  This section covers the domain types, the evaluator, the display formatter,
  and the editing state machine. Most of the logic lives here, so it's where the
  complexity is.

  What it decides
  - Types: MathOperator, ExpressionToken (numbers are kept as their raw text),
    CalculationResult (Success or Failure), CalculatorError (DivisionByZero,
    Overflow, InvalidExpression), and a 15-digit limit.
  - Engine: a pure function that takes a token list and returns a result. It
    applies ×/÷ before +/−, uses BigDecimal with DECIMAL128 for intermediate
    math, and never throws.
  - Formatter: rounds the result to 15 digits, strips trailing zeros, and prints
    plain text with no E notation.
  - Input state machine: an immutable CalculatorInput that applies each key
    press to the current entry, with rules for digits, ., operators, ⌫, = and AC
    in three states: editing, evaluated, and error.

  Trade-offs
  - Precedence needs a two-pass evaluator. It's a little more code than
    left-to-right, but it's the standard behaviour and the only real algorithmic
    work in the app.
  - Carrying results forward as displayed (15 digits, not full precision) keeps
    the behaviour predictable: what you see is what gets computed. The cost is
    that 1 ÷ 3 × 3 shows 0.999999999999999, not 1. That's a known trade-off, and
    it matches basic calculators.
  - The formatter needs two rounding rules. Rounding to 15 significant digits
    alone would let tiny numbers like 0.000000000000000001 print with too many
    characters, so it also caps decimal places at 15.

  Over-engineering check
  1. Three states stored as nullable fields. CalculatorInput has
     evaluatedExpression and error as nullable fields, so the state is inferred
     from which fields are set. A sealed interface with three variants (Editing,
     Evaluated, Error) would make impossible combinations unrepresentable and
     mirror the table below. I'd recommend the sealed version.
  2. InvalidExpression and the try/catch. The input state machine already
     guarantees the token shape, so the engine's shape check can never fire from
     the UI. I'd keep a single defensive check and drop the outer try/catch
     unless the test matrix needs it.
  3. The 6×3 rules table is the biggest source of code. Each cell is a small
     rule, but together they form most of the logic, and a few cases, such as an
     operator right after a result, are judgement calls. That's the right place
     for complexity, because it's where the bugs will be. I'd keep the rules
     and not reduce them further.

  Pending change (§3)
  - Add the ± rules from our earlier discussion (toggle the sign of the current
    entry; start - on an empty entry; negate the result after =; ignore in error
    state).
  - If you agree to the sealed-interface state, §3.4 changes accordingly.

  Reply "section finalized" to lock section 3, or tell me which of the three
  over-engineering points you want changed.

✻ Cooked for 17s · done 3:42 PM

※ recap: Overall goal: review the Calcajani architecture plan one section at a time before any code. Sections 1 and 2 are finalized, and section 3 (input model, engine, formatter) is waiting on your decisions. Next action: reply "section finalized" or say which over-engineering points to change.

❯ 1. use the sealed interface                                                   
  2. ok                                                                         
  3. add the rules for the ± to the table                                       
                                                                                
  don't edit the doc now, only at the end                                       

⏺ Here's the revised section 3. The doc is unchanged until the end.

  3.4 Input model (revised)

  State: sealed interface, three variants
  sealed interface CalculatorInput {
      data class Editing(val tokens: List<ExpressionToken> = emptyList()) :
  CalculatorInput
      data class Evaluated(val expression: List<ExpressionToken>, val result:
  String) : CalculatorInput
      data class Failed(val expression: List<ExpressionToken>, val error:
  CalculatorError) : CalculatorInput
  }
  Each variant holds only the fields that are valid for it, so an impossible
  combination can't be represented. The state machine is a set of pure
  functions: CalculatorInput.appendDigit(d), appendDecimal(),
  appendOperator(op), negate(), delete(), equals(), clear().

  Transition table

  Key: Digit d
  Editing: Last token is "0" or "-0": replace the digit, keep the sign. Number
    with 15 digits: ignore. Number: append. Operator or empty: new Number d.
  Evaluated: Start fresh: Editing([d])
  Failed: Start fresh: Editing([d])
  ────────────────────────────────────────
  Key: .
  Editing: Number already has .: ignore. Number: append .. Operator or empty:
    new Number "0.".
  Evaluated: Editing(["0."])
  Failed: Editing(["0."])
  ────────────────────────────────────────
  Key: Operator op
  Editing: Empty: ["0", op]. Last is Operator: replace it. Last is Number:
    strip a trailing ., then append.
  Evaluated: Editing([Number(result), op]) (continue from result)
  Failed: Ignored
  ────────────────────────────────────────
  Key: ±
  Editing: Last is Number: toggle its leading -; a zero value stays "0"/"-0",
    both allowed. Empty or last is Operator: append new Number "-0".
  Evaluated: Evaluated(expression, result) with the result's sign flipped. A
    result of "0" is unchanged.
  Failed: Ignored
  ────────────────────────────────────────
  Key: ⌫
  Editing: Last is Operator: remove it. Last is Number: drop its last
    character, and remove the token if it becomes "" or "-". Empty: no-op.
  Evaluated: Reset to Editing()
  Failed: Reset to Editing()
  ────────────────────────────────────────
  Key: =
  Editing: Empty or a single Number: no-op. Otherwise evaluate
    tokensForEvaluation() (drops a trailing operator and a trailing .). On
    success: Evaluated. On error: Failed.
  Evaluated: No-op
  Failed: Ignored
  ────────────────────────────────────────
  Key: AC
  Editing: Reset
  Evaluated: Reset
  Failed: Reset

  Notes
  - The digit cap counts digits only, so the sign and . don't count toward the
    15 limit.
  - ± never produces a bare "-" token. An empty entry starts at "-0", so the
    display is always a valid number.
  - Negating a result changes only its sign text, so the expression line stays
    the same.

  Decision for you: when the entry is empty, ± starts -0 (typing 5 then gives
  -5). The alternative is to ignore ± on an empty entry, which forces you to
  type the number first and press ± after it. I recommend -0, since that matches
  phone calculators.

  If you're happy with the table and the -0 default, reply "section finalized"
  and I'll move to section 4.

✻ Worked for 22s · done 3:57 PM

❯ section finalized                                                             

⏺ Section 3 is locked. Here is section 4, Presentation, with the ± changes
  applied.

  Section 4: Presentation

  What it decides
  - UI state: CalculatorUiState holds the expression text, the display text, the
    active operator (for key highlighting) and the error. It's built from the
    input state by a pure mapper.
  - Actions: a single CalculatorAction sealed interface with Digit, Operator,
    Decimal, Negate (new, for ±), Equals, Delete and Clear.
  - ViewModel: one onAction entry point. It applies the action to the input
    state, then publishes the mapped UI state.
  - Compose: a stateful CalculatorScreen that collects state with
    collectAsStateWithLifecycle(), and a stateless CalculatorContent inside
    Scaffold.
  - Keypad: a uniform 4×5 grid with no double-width keys. The bottom row is [±] 
    [0] [.] [=].
  - Display: an expression line above a large value line. Errors replace the
    value and use the theme's error colour.

  Trade-offs and over-engineering

  1. Two sources of truth in the current draft. The ViewModel holds a mutable
     input field and also a _uiState flow. They can drift apart. I'd hold the
     input in one MutableStateFlow<CalculatorInput> and derive the UI state from
     it with map and stateIn(viewModelScope, WhileSubscribed(5_000), …). That's
     one more operator, but there's only one place the state lives.
  2. Active-operator highlight is optional. It needs a activeOperator field, a
     mapper rule, and a third key colour. It's a nice touch but not in the spec.
     I'd drop it for v1.
  3. Auto-sizing the display is the riskiest piece. The plan uses BasicText with
     autoSize, which needs a check that the API is available and stable in this
     Compose BOM. A simpler option is to pick the font size from the number of
     characters (two or three steps), with maxLines = 1. With at most 17
     characters, that covers every case. I'd use the simple version.
  4. Keypad styles. Keys need a colour role each: digits, operators, =, and
     AC/⌫. That's a small enum, which is fine. The span property can go, since
     no key is double-width now.
  5. Screen/Content split. It's required by the Compose skill, and it's what
     makes previews and UI tests possible. I wouldn't cut it.

  Pending changes (§4)
  - CalculatorAction.Negate and the ± key at the bottom left, test tag
    btn_negate.
  - The keypad grid is 4×5 with no spans.
  - The mapper handles all three input states.

  Decisions for you
  - Accept the single-source-of-truth ViewModel (recommended), or keep the
    current two-field version?
  - Drop the active-operator highlight for v1 (recommended), or keep it?
  - Use character-count font steps instead of autoSize (recommended), or keep
    autoSize?

  Reply with your choices, or "section finalized" if the recommendations are
  fine.

✻ Brewed for 18s · done 4:00 PM

※ recap: Goal: a lean Android calculator, with the design reviewed section by section before any code. We're on section 4 (Presentation). Next: you pick the three recommended options, or say "section finalized".

❯ 1. keep the _uiState standard                                                 
                                                                                
  i designed a ux for this calc using claude ai.                                
                                                                                
  use the compose file and prompt to figure the ui, you may change it to adapt  
  to our needs.                                                                 
                                                                                
  /Users/moran/Downloads/Colors.kt /Users/moran/Downloads/PlasticKeys.kt        
  /Users/moran/Downloads/CLAUDE_CODE_PROMPT.md                                  

  Read 3 files (ctrl+o to expand)

⏺ I read all three files. The design works with our app, with one key swap and
  two problems to settle. Section 4 is still open, so the doc is unchanged.

  Section 4: Presentation (updated with the design)

  Your _uiState decision: kept. The ViewModel keeps the input state in a private
  field and publishes through a private _uiState with update { }. That's the
  standard pattern, and the duplication is small enough to accept.

  Keypad: the design fits, with one key swap. The app has no %, but it has ⌫.
  Put ⌫ in the % slot and nothing else moves:

  [ C ] [ ± ] [ ⌫ ] [ ÷ ]
  [ 7 ] [ 8 ] [ 9 ] [ × ]
  [ 4 ] [ 5 ] [ 6 ] [ − ]
  [ 1 ] [ 2 ] [ 3 ] [ + ]
  [   0   ] [ . ] [ = ]

  This replaces the bottom-left ± I proposed earlier with the design's own
  placement, which I think is better. The 0 key still spans two columns, so
  there's no reflow.

  Problems to settle

  1. Landscape doesn't fit. Five 65 dp rows plus gaps is about 373 dp of keypad
     height. A landscape phone has roughly 360 dp in total, so the keypad would
     clip. Section 1 promised landscape support. Options:
     - Lock to portrait (my recommendation for v1). Simplest, and it changes the
       §1 scope.
     - Size keys by weight so they fill the available height. This keeps
       landscape but moves away from the fixed 65 dp design.
     - Scroll the keypad in landscape. This is awkward for a calculator.
  2. onKey(String) versus typed actions. The design passes label strings and
     then maps them back to logic. That's an extra layer, and a typo in a label
     would fail silently. I'd make each key carry its CalculatorAction, so
     PlasticKeypad(onAction: (CalculatorAction) -> Unit) is still a single
     callback but there's no string matching. The design's onKey contract
     changes, so it's your call.
  3. Where the code lives. CalcColors is a colour object, so I'd move it to
     ui/theme/CalcColors.kt, next to the existing theme files. The key
     composables go in CalculatorComponents.kt, as section 2 specifies. The
     skill forbids hardcoded hex colours in composables, and the design requires
     fixed pastels in every theme, so the hex values stay in the theme file.
  4. Accessibility. Give each key an explicit contentDescription, such as
     "Backspace" for ⌫ and "Negate" for ±, so TalkBack doesn't rely on the glyph
     names.
  5. Glyph check. ⌫ may not exist in the Roboto font, and Android would then
     fall back to another font. I'll check it on the emulator. If it fails, I'll
     use a vector icon.

  Pending changes (§4), once decided
  - Keypad is the design grid above, with ⌫ replacing % and ± in the top row.
    This supersedes my earlier bottom-left ± proposal.
  - Keys are typed actions, if you choose option 2.
  - Colours live in ui/theme/CalcColors.kt.
  - Landscape handling per option 1.

  Please answer 1 (landscape) and 2 (typed actions). The other recommendations
  will go in unless you object.

✻ Brewed for 30s · done 4:37 PM

❯ 1. size by weights of course, make sure there's enough width and height for   
  touch area defaults.                                                          
  2. typed actions                                                              
  3. good                                                                       
  4. do it                                                                      
  5. ok, let me know if you need me to provide it                               

⏺ Section 4 decisions are recorded, and the doc is unchanged until the review
  ends.

  Section 4 decisions
  - Keypad sizing: rows and columns use weight, so the keypad fills the space
    under the display. Each key is at least 48 dp in both directions. The 65 dp
    fixed height from the design is gone.
    - Portrait has plenty of room.
    - Landscape is tight. A short phone could leave rows just under 48 dp once
      the display takes its share, so the keypad will scroll before a key
      shrinks below 48 dp.
  - Typed actions: each key carries its CalculatorAction.
    PlasticKeypad(onAction: (CalculatorAction) -> Unit) is the only callback,
    and there is no label-to-action string mapping.
  - Keys: the grid is [C][±][⌫][÷], then 7 8 9 ×, 4 5 6 −, 1 2 3 +, and 0(2
    columns) . =.
  - Colours: CalcColors goes in ui/theme/CalcColors.kt. The key composables go
    in CalculatorComponents.kt.
  - Accessibility: each key gets an explicit contentDescription, plus
    Role.Button. ⌫ is "Delete" and ± is "Negate".
  - Glyph check: I'll verify ⌫ on an emulator when we implement. If it doesn't
    render, I'll switch to a vector icon. I don't need anything from you for
    this.
  - ViewModel: the standard _uiState pattern, as you chose.

  Reply "section finalized" to lock section 4 and move on to section 5,
  dependency injection.

✻ Cogitated for 9s · done 4:43 PM

❯ section finalized                                                             

⏺ Section 5: Dependency Injection

  What it decides
  - No Hilt, no KSP, no Application class.
  - The ViewModel takes its collaborators as constructor parameters with default
    values: CalculatorViewModel(engine = CalculatorEngine(), formatter = 
    DisplayFormatter()).
  - Compose creates it with viewModel { CalculatorViewModel() }.
  - Tests pass fakes or fresh instances through the same constructor.

  Trade-offs
  - Simple and testable. The engine and formatter are pure, stateless classes
    with no Android dependencies, so there's nothing to scope, qualify, or swap
    in production. Tests use the same constructor the app uses.
  - Deviates from the architecture skill. The skill prefers @HiltViewModel.
    CLAUDE.md allows "clean constructor injection" when it's enough, and for
    this app it is. I'd call this out in the PR description so the reviewer
    doesn't flag it.
  - Process-death restoration (D4) would need a SavedStateHandle. The factory
    above doesn't take one. If we ever add restoration, the change is a single
    factory parameter, not a DI rewrite.

  Over-engineering check: none. Hilt would add a plugin, an annotation
  processor, an Application class, and generated code, for a graph of two
  stateless objects. The one thing to avoid is letting the default arguments
  grow into a service locator. If a repository or persistence layer ever
  appears, that's the point to revisit.

  Reply "section finalized" to lock section 5 and move on to section 6,
  dispatchers and testing.

✻ Cooked for 7s · done 4:43 PM

※ recap: Overall goal: plan the Android calculator architecture in docs/architecture-plan.md and docs/tasks.md, reviewed one section at a time. Sections 1 through 5 are finalized, and the doc edits wait until all eight are done. Next action: your "section finalized" for section 5, then I'll present section 6, dispatchers and testing.

❯ section finalized                                                             

⏺ Section 6: Dispatchers and Testing

  What it decides
  - No dispatcher. Evaluation runs synchronously in onAction on the main thread.
    Each evaluation takes microseconds, and a background dispatcher could let a
    digit tap overtake =.
  - Domain tests are plain JUnit4 with no coroutines: engine, formatter, input
    state machine, and the mapper.
  - ViewModel tests use runTest and Turbine for emission sequences.
  - Keypad tests are plain JVM tests that check each key maps to the right
    action, with unique test tags.
  - Compose instrumented tests are optional and not a merge gate.

  Trade-offs

  1. The ViewModel doesn't launch any coroutines. With _uiState updated
     synchronously, nothing uses viewModelScope or Dispatchers.Main. That makes
     MainDispatcherRule unnecessary, and the testutil/ folder with it. I'd drop
     it unless a later section adds a coroutine.
  2. Turbine and kotlinx-coroutines-test stay. CLAUDE.md lists both as the
     project's testing stack. The cost is two test dependencies. Turbine is
     still useful for checking the sequence of uiState emissions after a key
     press.
  3. Deviating from the review-qa skill. The skill says to inject a dispatcher.
     We don't, because there's nothing to inject. This should go in the PR
     description so the reviewer doesn't flag it.

  Over-engineering check
  - The test matrix is the spec, not extra work. Keep it.
  - One gap is not a test problem: the expression line can grow without limit.
    Someone can press + 1 hundreds of times, and the expression grows with every
    key. The engine handles that fine, but the display can't show it. I'd cap
    the expression at a fixed number of tokens (for example 30). Once the cap is
    hit, further operators and digits are ignored. This goes in §3 as a rule,
    and it needs your approval.

  Pending changes (§6)
  - Drop MainDispatcherRule and the testutil/ folder.
  - Keep Turbine and kotlinx-coroutines-test.
  - Update CalculatorKeyTest for the 4-column grid with no spans.

  Two decisions for you:
  - Add an expression-length cap of 30 tokens? (Recommended.)
  - Drop MainDispatcherRule? (Recommended, unless you want the ViewModel to use
    viewModelScope.)

  Reply with your answers, or "section finalized" if both recommendations are
  fine.

✻ Sautéed for 14s · done 4:50 PM
❯ if the presses ± multiple time it just swaps the sign, no?                    

⏺ Yes, pressing ± again flips the sign back, so it alternates. Each press
  toggles the sign of the current entry or the result:

  - 5 → ± → -5 → ± → 5
  - Empty entry → ± → -0 → ± → 0 → ± → -0
  - Result 18.5 → ± → -18.5 → ± → 18.5

  The rule in §3 is a toggle, so this matches the table. The only wrinkle is the
  -0 state, which appears on an empty entry. It evaluates to 0, but the entry
  line shows -0 until you type a digit. Typing 5 then gives -5, as intended.

  Do you want to keep -0 as the entry after an empty ±, or have it show 0 until
  a digit is typed? Either way, repeated presses still alternate.

✻ Worked for 6s · done 4:55 PM

❯ so what will grow?                                                            

⏺ Only the expression line grows, and only when you add new numbers or
  operators. Pressing ± never adds to it.

  - Digits are capped at 15 per number, so a single number can't grow past that.
  - Operators and numbers can keep stacking: 1 + 1 + 1 + … adds one operator and
    one number per pair of presses, with no limit. That's the part that grows.
  - ± changes at most one character of the current number. After 2 + ±, it adds
    one -0 token and then only toggles that token.

  So the cap I suggested (30 tokens) would only limit how many numbers and
  operators can be chained, not the length of any single number. Do you want
  that cap, or should the expression line scroll instead?

✻ Cooked for 3s · done 4:56 PM

❯ both decisions are fine                                                       

⏺ Both decisions are recorded:
  - The expression is capped at 30 tokens. Once it's full, further digits and
    operators are ignored.
  - MainDispatcherRule and the testutil/ folder are dropped.

  Reply "section finalized" to lock section 6 and move on to section 7, build
  and dependencies.

✻ Crunched for 5s · done 4:57 PM

❯ section finalized                                                             

⏺ Section 7: Build and Dependencies

  What it decides
  - Four new libraries, nothing else:
    - lifecycle-runtime-compose, for collectAsStateWithLifecycle().
    - lifecycle-viewmodel-compose, for viewModel { } in Compose.
    - kotlinx-coroutines-test, for runTest.
    - turbine, for checking uiState emissions.
  - One version bump: the existing lifecycleRuntimeKtx is renamed to lifecycle
    and moved to a current stable release. The other version refs stay as they
    are.
  - No new plugins. No Hilt, KSP, Room, Retrofit or Navigation.
  - No icon library. The ⌫ key uses a glyph, or an inline vector drawable if the
    glyph doesn't render.

  Trade-offs
  - Turbine and coroutines-test are test-only. They add test build time, not app
    size. CLAUDE.md names them as the testing stack, so they stay.
  - lifecycle-runtime-compose and lifecycle-viewmodel-compose are the minimum 
    for the Compose pattern we chose. Without them there's no
    collectAsStateWithLifecycle() and no viewModel { } in Compose.
  - Version numbers are not verified yet. I haven't checked which lifecycle and
    Turbine releases sync with AGP 9.5.3 and compileSdk 37. That's the first
    step of T1, and I'll pin only versions that build.

  Over-engineering check: none. Every addition is required by a decision already
  made. Possible cut: if coroutines-test ends up unused once MainDispatcherRule
  is gone, but runTest is still needed for Turbine, so it stays.

  Reply "section finalized" to lock section 7 and move on to section 8, risks
  and open decisions.

✻ Cooked for 12s · done 4:57 PM

❯ section finalized                                                             

⏺ Section 8: Risks and Open Decisions

  I've reviewed the original table against everything we've agreed since. Some
  decisions are settled, some have changed, and three are still open.

  Settled
  - D1 precedence (2 + 3 × 4 = 14): accepted in §3.
  - D2 results carried forward as displayed: accepted in §3.
  - D3 overflow shows an error at 10^15: accepted in §3.
  - D4 no process-death restoration in v1: accepted in §5.
  - D5 ± and %: changed. ± is in, and % is out. The % slot is now ⌫.
  - D6 5 + = gives 5: accepted in §3.
  - D7 operators ignored while an error shows: accepted in §3.
  - Expression cap of 30 tokens: approved.
  - MainDispatcherRule dropped: approved.
  - Landscape: keys size by weight, with a 48 dp minimum, and the keypad scrolls
    rather than shrinking below it.

  Open, and needs your answer
  - N1: ± on an empty entry. Does it start -0, which is what the table says, or
    show 0 until a digit is typed?
  - N2: active-operator highlight. Drop it for v1 (my recommendation), or keep
    it? I can't find an answer to this in our discussion, and the design doesn't
    include it.
  - N3: display font sizing. Pick the font size by character count (my
    recommendation), or use BasicText autoSize?

  Risks
  - R1 library versions: pinned in T1 and checked against the build.
  - R2 auto-sizing: only relevant if N3 keeps autoSize.
  - R3 Double creeping in: the reviewer greps for it in T7.
  - R4 Unicode symbols: −, × and ÷ are for display only. Numbers always use
    ASCII -.
  - R5 landscape height: a short phone may force keypad scrolling. The 48 dp
    minimum is kept.
  - R6 fixed pastel colours break the skill's "no hex in composables" rule. This
    is an intentional design choice, documented in the PR.
  - R7 ⌫ glyph: verified on an emulator in T5, with a vector drawable as the
    fallback.

  Reply with N1, N2 and N3, then "section finalized". After that I'll apply all
  the agreed changes to docs/architecture-plan.md and sync docs/tasks.md to
  match.

✻ Baked for 14s · done 4:58 PM

❯ N1 start -0, N2 drop highlight, N3 char count                                 

⏺ Recorded:
  - N1: ± on an empty entry starts -0.
  - N2: the active-operator highlight is dropped.
  - N3: the display font size is picked by character count.

  Reply "section finalized" to lock section 8. Then I'll apply all the agreed
  changes to docs/architecture-plan.md and sync docs/tasks.md to match.

✻ Sautéed for 2s · done 5:03 PM

❯ Section finalized. Now that all 8 sections are approved, please apply all our 
  agreed updates in one batch:                                                  
  1. Update docs/architecture-plan.md: Add the Mermaid architecture diagram and 
  update all sections (especially Section 4 for the Tactile Pastel Plastic UI   
  design) based on our walkthrough.                                             
  2. Save UI References (docs/references/pastel-ui-reference.md): Save the      
  Compose UI files/snippets I shared with you earlier in this session into      
  docs/references/pastel-ui-reference.md, and reference this file in Section 4  
  so android-dev follows it directly.                                           
  3. Sync docs/tasks.md: Update the task breakdown so it aligns 100% with the   
  finalized architecture and includes a dedicated PR-sized task for the pastel  
  theme and 3D buttons.                                                         
     Let me know once all files are updated and ready for commit.               

⏺ I'll read the two existing docs so I can overwrite them, then write the
  reference file and both updated docs.

  Read 2 files (ctrl+o to expand)

⏺ Now the reference file. I'm building it from the exact contents of your files,
  so nothing gets retyped by hand.

  Ran 1 shell command (ctrl+o to expand)

⏺ The reference file is saved, with both source files copied in verbatim. Next
  is the full architecture plan, rewritten to match every decision.

⏺ Write(docs/architecture-plan.md)
  ⎿  Added 193 lines, removed 170 lines
       1  # Calcajani – Architecture Plan
       2 
       3 -Status: Proposed (awaiting approval) · Owner: android-architect
       3 +Status: Approved (all 8 sections finalized) · Ready for impleme
         +ntation · Owner: android-architect                             
       4  Sources of truth: `.claude/CLAUDE.md`, `.claude/skills/android-
          architecture`, `android-compose-ui`, `android-review-qa`.
       5 +UI reference (design source, verbatim): `docs/references/pastel
         +-ui-reference.md`.                                             
       6 +Task order: `docs/tasks.md`.                                   
       7 
       8  ---
       9 
      10  ## 0. Architecture Diagram
      11 
      12  ### 0.1 Component and dependency map
      11 -Arrows point from the caller to the callee. Each layer may only
         - call the layer below it.                                      
      13 +Arrows point from caller to callee. Each layer only calls the l
         +ayer below it.                                                 
      14 
      15  ```mermaid
      16  flowchart TD
     ...
      19          CS["CalculatorScreen<br/>stateful · collects state"]
      20          CC["CalculatorContent<br/>stateless · Scaffold"]
      21          DS["CalculatorDisplay"]
      20 -        KP["CalculatorKeypad + CalculatorKey<br/>key data → Cal
         -culatorAction"]                                                
      22 +        KP["PlasticKeypad + PlasticKey<br/>emits typed Calculat
         +orAction"]                                                     
      23      end
      24 
      25      subgraph VM["ViewModel layer · ui/calculator"]
      24 -        VMC["CalculatorViewModel<br/>onAction(action) · single 
         -source of truth"]                                              
      26 +        VMC["CalculatorViewModel<br/>onAction(action) · private
         + input + _uiState"]                                            
      27          MAP["toUiState() mapper<br/>CalculatorUiState.kt"]
      28          FLOW[("uiState: StateFlow&lt;CalculatorUiState&gt;")]
      29      end
      30 
      31      subgraph DOM["Domain layer · pure Kotlin, no android.*"]
      30 -        IN["CalculatorInput<br/>immutable editing state machine
         -"]                                                             
      32 +        IN["CalculatorInput<br/>sealed: Editing · Evaluated · F
         +ailed"]                                                        
      33          ENG["CalculatorEngine<br/>BigDecimal evaluation"]
      34          FMT["DisplayFormatter<br/>BigDecimal → String"]
      33 -        TYPES["MathOperator · ExpressionToken<br/>CalculationRe
         -sult · CalculatorError · CalculatorLimits"]                    
      35 +        TYPES["CalculatorTypes.kt<br/>MathOperator · Expression
         +Token · CalculationResult · CalculatorError · limits"]         
      36      end
      37 
      38      MA -->|"setContent"| CS
     ...
      58  ```mermaid
      59  sequenceDiagram
      60      actor User
      59 -    participant KP as CalculatorKeypad                         
      61 +    participant KP as PlasticKeypad                            
      62      participant CS as CalculatorScreen
      63      participant VM as CalculatorViewModel
      64      participant IN as CalculatorInput
      65      participant EN as CalculatorEngine
      66      participant FM as DisplayFormatter
      65 -    participant ST as uiState StateFlow                        
      67 +    participant ST as _uiState StateFlow                       
      68 
      69      User->>KP: taps "="
      70      KP->>CS: onAction(CalculatorAction.Equals)
     ...
       76          EN-->>VM: CalculationResult.Success
       77          VM->>FM: format(value)
       78          FM-->>VM: "18.5"
       77 -        VM->>IN: withResult("18.5")                           
       79 +        VM->>IN: Evaluated(expression, "18.5")                
       80      else Failure(error)
       81          EN-->>VM: CalculationResult.Failure
       80 -        VM->>IN: withError(error)                             
       82 +        VM->>IN: Failed(expression, error)                    
       83      end
       84      VM->>ST: _uiState.update { input.toUiState() }
       85      ST-->>CS: new CalculatorUiState
       86      CS-->>KP: recompose display and keypad
       87  ```
       88 
       87 -Rule of thumb: the ViewModel is the only class that calls the 
          -engine or formatter, the UI only sees `CalculatorUiState` and 
          -`CalculatorAction` (plus the `MathOperator` and `CalculatorErr
          -or` value types they carry), and the domain never calls back u
          -p.                                                            
       89 +Rule of thumb: the ViewModel is the only class that calls the 
          +engine or formatter. The UI sees only `CalculatorUiState` and 
          +`CalculatorAction`, plus the `CalculatorError` value it displa
          +ys. The domain never calls back up.                           
       90 
       91  ---
       92 
       93  ## 1. Scope and Non-Goals
       94 
       95  **In scope**
       94 -- Four operations: `+`, `−`, `×`, `÷` with standard precedence
          - (`2 + 3 × 4 = 14`).                                          
       95 -- Decimal entry, `AC` (clear all), `⌫` (delete last input).   
       96 -- Edge cases: division by zero (incl. `0 ÷ 0`), consecutive op
          -erators, leading zeros, double decimal points, long input, ove
          -rflow.                                                        
       97 -- Single screen, portrait and landscape, light/dark theme.    
       96 +- Four operations: `+`, `−`, `×`, `÷`, with standard precedenc
          +e (`2 + 3 × 4 = 14`).                                         
       97 +- Decimal entry, `C` (clear all), `⌫` (delete last input), and
          + `±` (toggle sign).                                           
       98 +- Edge cases: division by zero (including `0 ÷ 0`), consecutiv
          +e operators, leading zeros, double decimal points, long input,
          + overflow.                                                    
       99 +- Single screen in portrait and landscape, with fixed pastel k
          +eys in light and dark themes.                                 
      100 
      101  **Non-goals (v1)**
      100 -- History, memory keys, `%`, `±`, parentheses, scientific func
          -tions, thousands separators.                                  
      101 -- Navigation, persistence (Room/DataStore), networking, Hilt, 
          -process-death restoration (see decision D4).                  
      102 -- Negative numbers are entered via subtraction (`0 − 5`) or co
          -me from results (`3 − 8 = -5`). No `±` key.                   
      102 +- History, memory keys, `%`, parentheses, scientific functions
          +, thousands separators.                                       
      103 +- Navigation, persistence (Room, DataStore), networking, Hilt,
          + restoring state after the OS kills the process.              
      104 +- Entering negatives by `0 − 5`. Use `±` instead.             
      105 
      106 +**Landscape:** supported. The keypad sizes by weight and scrol
          +ls rather than shrinking any key below 48 dp (§4.3).          
      107 +                                                              
      108  ---
      109 
      106 -## 2. Package Layout                                          
      110 +## 2. Package Layout (flattened)                              
      111 
      112  ```
      113  com.example.calcajani
      114  ├── MainActivity.kt                      // setContent { Calca
           janiTheme { CalculatorScreen() } }
      115  ├── domain/                              // pure Kotlin, ZERO
           android.* / androidx.* imports
      112 -│   ├── model/                                                
      113 -│   │   ├── MathOperator.kt                                   
      114 -│   │   ├── CalculatorError.kt                                
      115 -│   │   ├── CalculationResult.kt                              
      116 -│   │   ├── ExpressionToken.kt                                
      117 -│   │   └── CalculatorLimits.kt                               
      118 -│   ├── engine/CalculatorEngine.kt                            
      119 -│   ├── format/DisplayFormatter.kt                            
      120 -│   └── input/CalculatorInput.kt         // immutable input st
          -ate machine (editing rules)                                   
      116 +│   ├── CalculatorEngine.kt                                   
      117 +│   ├── DisplayFormatter.kt                                   
      118 +│   ├── CalculatorInput.kt               // sealed input state
          + + editing rules                                              
      119 +│   └── CalculatorTypes.kt               // MathOperator, Expr
          +essionToken, CalculationResult,                               
      120 +│                                        // CalculatorError, C
          +alculatorLimits                                               
      121  └── ui/
      122 -    ├── theme/                           // existing          
      122 +    ├── theme/                                                
      123 +    │   ├── Color.kt, Theme.kt, Type.kt  // existing          
      124 +    │   └── CalcColors.kt                // fixed pastel palet
          +te (from design, §4.4)                                        
      125      └── calculator/
      124 -        ├── CalculatorAction.kt                               
      125 -        ├── CalculatorUiState.kt         // + CalculatorInput.
          -toUiState() mapper                                            
      126          ├── CalculatorViewModel.kt
      127 +        ├── CalculatorUiState.kt         // CalculatorUiState,
          + CalculatorAction, toUiState() mapper                         
      128          ├── CalculatorScreen.kt          // stateful Calculato
           rScreen + stateless CalculatorContent
      128 -        └── components/                                       
      129 -            ├── CalculatorDisplay.kt                          
      130 -            ├── CalculatorKeypad.kt                           
      131 -            ├── CalculatorKey.kt         // keypad model (labe
          -l, action, testTag, style)                                    
      132 -            └── CalculatorErrorText.kt   // CalculatorError ->
          - @StringRes                                                   
      129 +        └── CalculatorComponents.kt      // CalculatorDisplay,
          + PlasticKey, PlasticKeypad, KeyStyle                          
      130  ```
      131 
      135 -Tests mirror this under `app/src/test/java/com/example/calcaja
          -ni/` plus `testutil/MainDispatcherRule.kt`.                   
      132 +Tests mirror this structure under `app/src/test/java/com/examp
          +le/calcajani/`. There is no `testutil/` folder (§6).          
      133 +Design reference, not compiled: `docs/references/pastel-ui-ref
          +erence.md`.                                                   
      134 
      135  ---
      136 
      139 -## 3. Domain Model                                            
      137 +## 3. Domain                                                  
      138 
      141 -### 3.1 Types                                                 
      139 +### 3.1 Types (`CalculatorTypes.kt`)                          
      140  ```kotlin
      141  enum class MathOperator(val symbol: String) { Add("+"), Subtra
           ct("−"), Multiply("×"), Divide("÷") }
      142 
      143  sealed interface CalculatorError {
      144      data object DivisionByZero : CalculatorError
      145      data object Overflow : CalculatorError
      148 -    data object InvalidExpression : CalculatorError   // safet
          -y net; should be unreachable via UI                           
      146 +    data object InvalidExpression : CalculatorError   // defen
          +sive; unreachable from the UI                                 
      147  }
      148 
      149  sealed interface CalculationResult {
     ...
      152  }
      153 
      154  sealed interface ExpressionToken {
      157 -    data class Number(val text: String) : ExpressionToken   //
          - raw user text, e.g. "0.", "12.50", "-5" (ASCII '-')          
      155 +    data class Number(val text: String) : ExpressionToken   //
          + raw text: "0.", "12.50", "-0", "-5" (ASCII '-')              
      156      data class Operator(val operator: MathOperator) : Expressi
           onToken
      157  }
      158 
      161 -object CalculatorLimits { const val MAX_DIGITS = 15 }       //
          - digits per operand and per displayed result                  
      159 +object CalculatorLimits {                                     
      160 +    const val MAX_DIGITS = 15     // digits per operand and pe
          +r displayed result                                            
      161 +    const val MAX_TOKENS = 30     // numbers + operators in on
          +e expression                                                  
      162 +}                                                             
      163  ```
      164 +`CalculationResult` is used instead of `Result` because `Resul
          +t` would shadow `kotlin.Result`.                              
      165 
      164 -**Reconciliation of `Result.Failure` vs sealed `CalculatorErro
          -r` (decision):** we do NOT name a type `Result`               
      165 -(it would shadow `kotlin.Result`, which has no `Failure` subty
          -pe and carries a `Throwable`). The QA matrix's                
      166 -`Result.Failure(CalculatorError.DivisionByZero)` is implemente
          -d as                                                          
      167 -`CalculationResult.Failure(CalculatorError.DivisionByZero)`. Q
          -A and reviewer must treat these as equivalent.                
      168 -                                                              
      169 -### 3.2 Engine API                                            
      166 +### 3.2 Engine (`CalculatorEngine.kt`)                        
      167  ```kotlin
      168  class CalculatorEngine(private val mathContext: MathContext =
           MathContext.DECIMAL128) {
      169      fun evaluate(tokens: List<ExpressionToken>): CalculationRe
           sult
      170  }
      171  ```
      175 -- Stateless, pure, never throws. Input must be `Number (Operat
          -or Number)*`; anything else → `Failure(InvalidExpression)`.   
      176 -- Parsing: `BigDecimal(text)` only (never `Double`, never `Big
          -Decimal(double)`); `NumberFormatException` → `InvalidExpressio
          -n`.                                                           
      177 -- Precedence, two passes: (1) fold `×`/`÷` left-to-right into 
          -terms; (2) sum terms with `+`/`−`.                            
      178 -- All ops use `mathContext` (DECIMAL128, 34 digits, HALF_EVEN)
          - so `1 ÷ 3` never throws a non-terminating `ArithmeticExceptio
          -n`.                                                           
      179 -- Division: `divisor.signum() == 0` → `Failure(DivisionByZero)
          -` (covers `5 ÷ 0` and `0 ÷ 0`).                               
      180 -- Overflow: round final value to `MathContext(MAX_DIGITS, HALF
          -_UP)`; if `abs >= 10^15` → `Failure(Overflow)`.               
      181 -- Outer `try/catch (ArithmeticException)` → `InvalidExpression
          -` as a last-resort guard.                                     
      172 +- Pure and stateless. Never throws. Input must have the shape 
          +`Number (Operator Number)*`; anything else returns `Failure(In
          +validExpression)`.                                            
      173 +- Parsing uses `BigDecimal(text)` only. Never `Double`, never 
          +`BigDecimal(double)`.                                         
      174 +- Precedence in two passes: fold `×`/`÷` left to right into te
          +rms, then sum the terms with `+`/`−`.                         
      175 +- All arithmetic uses `mathContext`, so `1 ÷ 3` never throws o
          +n a non-terminating expansion.                                
      176 +- Division by zero (`5 ÷ 0`, `0 ÷ 0`) returns `Failure(Divisio
          +nByZero)`.                                                    
      177 +- The final value is rounded to 15 significant digits. If its 
          +absolute value is `≥ 10^15`, it returns `Failure(Overflow)`.  
      178 
      183 -### 3.3 Display formatting (`DisplayFormatter.format(value: Bi
          -gDecimal): String`)                                           
      184 -1. `signum == 0` → `"0"` (avoids `0E-10` and the old `stripTra
          -ilingZeros()` zero bug).                                      
      185 -2. Round to `MathContext(15, HALF_UP)`.                       
      186 -3. Integer digits `i = max(precision - scale, 1)`; if `scale >
          - 15 - i`, `setScale(15 - i, HALF_UP)`.                        
      187 -4. `stripTrailingZeros()`; if now zero → `"0"`; else `toPlainS
          -tring()` (never `toString()`, no `E` notation).               
      188 -- Max rendered length: 15 digits + optional `-` + optional `.`
          - = 17 chars.                                                  
      189 -- Examples: `4.00`→`4`, `1000`→`1000`, `1/3`→`0.33333333333333
          -3`, `1E-18`→`0`.                                              
      179 +### 3.3 Display formatting (`DisplayFormatter.kt`)            
      180 +`format(value: BigDecimal): String`:                          
      181 +1. `signum == 0` → `"0"`.                                     
      182 +2. Round to 15 significant digits (`HALF_UP`).                
      183 +3. Cap decimal places at 15 (`setScale(15 − integerDigits, HAL
          +F_UP)` when needed). This stops tiny values such as `1E-18` fr
          +om printing too long.                                         
      184 +4. `stripTrailingZeros()`. If the result is zero, return `"0"`
          +. Otherwise return `toPlainString()`. Never `toString()`, so n
          +o `E` notation.                                               
      185 +- Maximum output: 15 digits, plus an optional `-` and `.`, so 
          +at most 17 characters.                                        
      186 +- Examples: `4.00` → `4`, `1000` → `1000`, `1 ÷ 3` → `0.333333
          +333333333`, `1E-18` → `0`.                                    
      187 
      191 -### 3.4 Input model (`CalculatorInput`, immutable, pure)      
      188 +### 3.4 Input state (`CalculatorInput.kt`)                    
      189 +                                                              
      190 +Sealed, so an impossible combination can't be represented:    
      191  ```kotlin
      193 -data class CalculatorInput(                                   
      194 -    val tokens: List<ExpressionToken> = emptyList(),          
      195 -    val evaluatedExpression: List<ExpressionToken>? = null, //
          - non-null right after "=" succeeded or failed                 
      196 -    val error: CalculatorError? = null,                       
      197 -) {                                                           
      198 -    fun appendDigit(digit: Char): CalculatorInput             
      199 -    fun appendDecimal(): CalculatorInput                      
      200 -    fun appendOperator(operator: MathOperator): CalculatorInpu
          -t                                                             
      201 -    fun delete(): CalculatorInput                             
      202 -    fun tokensForEvaluation(): List<ExpressionToken>          
          -  // trailing operator dropped, trailing "." removed          
      203 -    fun withResult(formatted: String): CalculatorInput        
          -   // tokens=[Number(formatted)], evaluatedExpression=old toke
          -ns                                                            
      204 -    fun withError(error: CalculatorError): CalculatorInput    
          -   // tokens=[], error set, evaluatedExpression=old tokens    
      192 +sealed interface CalculatorInput {                            
      193 +    data class Editing(val tokens: List<ExpressionToken> = emp
          +tyList()) : CalculatorInput                                   
      194 +    data class Evaluated(val expression: List<ExpressionToken>
          +, val result: String) : CalculatorInput                       
      195 +    data class Failed(val expression: List<ExpressionToken>, v
          +al error: CalculatorError) : CalculatorInput                  
      196  }
      197  ```
      207 -States: **Editing** (`evaluatedExpression == null && error == 
          -null`), **Evaluated**, **Error**.                             
      198 +Each transition is a pure function on the sealed type: `append
          +Digit`, `appendDecimal`, `appendOperator`, `negate`, `delete`,
          + `equals`, `clear`.                                           
      199 
      209 -**Exact rules**                                               
      200 +**Expression cap (`MAX_TOKENS = 30`):** a key that would *add*
          + a token (a new number or a new operator) is ignored when the 
          +expression already has 30 tokens. Keys that change an existing
          + token still work: digits and `.` on the current number, repla
          +cing an operator, `±` on an existing number, and `⌫`.         
      201 
      211 -| Input | Editing | Evaluated | Error |                       
      202 +**Transition table**                                          
      203 +                                                              
      204 +| Key | Editing | Evaluated | Failed |                        
      205  |---|---|---|---|
      213 -| Digit `d` | last token Number `"0"` → replace with `d`; Numb
          -er with 15 digits → ignore; Number → append; Operator/empty → 
          -new Number(`d`) | fresh input `[d]` | fresh input `[d]` (error
          - cleared) |                                                   
      214 -| `.` | Number already has `.` → ignore; Number → append `.`; 
          -Operator/empty → new Number(`"0."`) | fresh `["0."]` | fresh `
          -["0."]` |                                                     
      215 -| Operator | empty → `["0", op]`; last is Operator → **replace
          -** it; last Number → strip trailing `.` then append op | `[res
          -ult, op]` (continue from result) | ignored |                  
      216 -| `⌫` | last Operator → remove token; last Number → drop last 
          -char, remove token if it becomes `""` or `"-"`; empty → no-op 
          -| reset to initial | reset to initial |                       
      217 -| `=` | empty or single Number already normalized → no-op; els
          -e evaluate `tokensForEvaluation()` | no-op | ignored |        
      218 -| `AC` | reset | reset | reset |                              
      206 +| Digit `d` | Last token is `"0"` or `"-0"`: replace the digit
          +, keep the sign. Number with 15 digits: ignore. Number: append
          +. Operator or empty: add new Number `d` (cap applies). | Start
          + fresh: `Editing([d])` | Start fresh: `Editing([d])` |        
      207 +| `.` | Number already has `.`: ignore. Number: append `.`. Op
          +erator or empty: add new Number `"0."` (cap applies). | `Editi
          +ng(["0."])` | `Editing(["0."])` |                             
      208 +| Operator `op` | Empty: `["0", op]`. Last is Operator: replac
          +e it. Last is Number: strip a trailing `.`, then append (cap a
          +pplies). | `Editing([Number(result), op])` (continue from resu
          +lt) | Ignored |                                               
      209 +| `±` | Last is Number: toggle its leading `-`. Zero stays `"0
          +"` or `"-0"`, and both are allowed. Empty or last is Operator:
          + add new Number `"-0"` (cap applies). | `Evaluated(expression,
          + result)` with the result's sign flipped. A result of `"0"` is
          + unchanged. | Ignored |                                       
      210 +| `⌫` | Last is Operator: remove it. Last is Number: drop its 
          +last character, and remove the token if it becomes `""` or `"-
          +"`. Empty: no-op. | Reset to `Editing()` | Reset to `Editing()
          +` |                                                           
      211 +| `=` | Empty or a single Number: no-op. Otherwise evaluate `t
          +okensForEvaluation()` (drops a trailing operator and a trailin
          +g `.`). Success → `Evaluated`. Failure → `Failed`. | No-op | I
          +gnored |                                                      
      212 +| `C` | Reset | Reset | Reset |                               
      213 
      220 -- Leading zeros: `"0"` + `0` stays `"0"`; `"0."` + `0` → `"0.0
          -"` (fractional zeros allowed).                                
      221 -- Digit cap counts digits only (not `-` or `.`). This makes ov
          -erflow during entry impossible.                               
      222 -- Results are carried forward as the displayed (formatted) str
          -ing: what you see is what you compute (`1 ÷ 3 × 3 = 0.99999999
          -9999999`). See decision D2.                                   
      214 +**Notes**                                                     
      215 +- The digit cap counts digits only, so the sign and `.` don't 
          +count toward the 15 limit.                                    
      216 +- `±` never leaves a bare `"-"` token. An empty entry starts a
          +t `"-0"`, so the display is always a valid number.            
      217 +- Pressing `±` repeatedly alternates the sign, for example `5 
          +→ -5 → 5`, and `-0 → 0 → -0` on an empty entry.               
      218 +- Negating a result changes only its sign text, so the express
          +ion line is unchanged.                                        
      219 +- Results carry forward as displayed (15 digits, not full prec
          +ision). What you see is what gets computed (`1 ÷ 3 × 3 = 0.999
          +999999999999`).                                               
      220 
      221  ---
      222 
      223  ## 4. Presentation
      224 
      228 -### 4.1 State and actions                                     
      225 +### 4.1 State and actions (`CalculatorUiState.kt`)            
      226  ```kotlin
      227  data class CalculatorUiState(
      231 -    val expression: String = "",              // e.g. "12 + 3 
          -×" while editing, "12 + 3 =" after evaluation                 
      228 +    val expression: String = "",              // "12 + 3 ×" wh
          +ile editing, "12 + 3 =" after evaluation                      
      229      val displayValue: String = "0",           // current entry
            or result; last Number token, else "0"
      233 -    val activeOperator: MathOperator? = null, // last token if
          - it is an Operator (key highlight)                            
      234 -    val error: CalculatorError? = null,                       
      230 +    val error: CalculatorError? = null,       // when set, the
          + value line shows the error message instead                   
      231  )
      232 
      233  sealed interface CalculatorAction {
      238 -    data class Digit(val value: Char) : CalculatorAction      
          -  // '0'..'9'; anything else ignored                          
      234 +    data class Digit(val value: Char) : CalculatorAction      
          +// '0'..'9'; anything else is ignored                         
      235      data class Operator(val operator: MathOperator) : Calculat
           orAction
      236      data object Decimal : CalculatorAction
      237 +    data object Negate : CalculatorAction                     
          + // ±                                                         
      238      data object Equals : CalculatorAction
      242 -    data object Delete : CalculatorAction                     
      243 -    data object Clear : CalculatorAction                      
      239 +    data object Delete : CalculatorAction                     
          + // ⌫                                                         
      240 +    data object Clear : CalculatorAction                      
          + // C                                                         
      241  }
      242  ```
      246 -Mapper `CalculatorInput.toUiState(): CalculatorUiState` lives 
          -in `ui/calculator` (pure, unit-testable).                     
      243 +- `CalculatorInput.toUiState()` is a pure mapper in `Calculato
          +rUiState.kt`. It uses Unicode operator symbols for the express
          +ion text.                                                     
      244 +- The active-operator highlight is **dropped** for v1. The des
          +ign doesn't include it, so it isn't part of the state.        
      245 +- There is no `ConsumeError` action. The error stays on the di
          +splay until the next digit, `.`, `±`, `⌫` or `C`, so it isn't 
          +a one-time event.                                             
      246 
      248 -**Deviation from skill:** no `CalculatorAction.ConsumeError`. 
          -Here the error is persistent display state                    
      249 -(shown in the display until the next digit/`.`/`⌫`/`AC`), not 
          -a one-time snackbar event, so a consume action would be dead c
          -ode.                                                          
      250 -                                                              
      251 -### 4.2 ViewModel                                             
      247 +### 4.2 ViewModel (`CalculatorViewModel.kt`)                  
      248  ```kotlin
      249  class CalculatorViewModel(
      250      private val engine: CalculatorEngine = CalculatorEngine(),
      251      private val formatter: DisplayFormatter = DisplayFormatter
           (),
      252  ) : ViewModel() {
      257 -    private var input = CalculatorInput()                     
          -  // source of truth; mutated only in onAction (main thread)  
      253 +    private var input: CalculatorInput = CalculatorInput.Editi
          +ng()   // source of truth; only touched in onAction           
      254      private val _uiState = MutableStateFlow(CalculatorUiState(
           ))
      255      val uiState: StateFlow<CalculatorUiState> = _uiState.asSta
           teFlow()
      260 -    fun onAction(action: CalculatorAction)                    
          -  // single entry point                                       
      256 +                                                              
      257 +    fun onAction(action: CalculatorAction) {                  
      258 +        input = when (action) { /* map to input functions; Equ
          +als runs engine + formatter */ }                              
      259 +        _uiState.update { input.toUiState() }                 
      260 +    }                                                         
      261  }
      262  ```
      263 -- `onAction` → delegate to `CalculatorInput` → on `Equals` cal
          -l `engine.evaluate(...)`, then `withResult(formatter.format(v)
          -)` or `withError(e)` → `_uiState.update { input.toUiState() }`
          -.                                                             
      264 -- No logic in `init {}`, no `Channel`, no `LiveData`. `uiState
          -` is a direct projection of `input`, so there is a single logi
          -cal source of truth.                                          
      263 +- Standard `_uiState` pattern, as agreed. `input` is a private
          + field and `_uiState` is the only published state.            
      264 +- Evaluation runs synchronously in `onAction` on the main thre
          +ad (§6). There are no `init {}` blocks, no `Channel`, no `Live
          +Data`, and no dispatchers.                                    
      265 
      266 -### 4.3 Compose                                               
      267 -- `CalculatorScreen(viewModel: CalculatorViewModel = viewModel
          - { CalculatorViewModel() })`: collects with                   
      268 -  `collectAsStateWithLifecycle()`, calls `CalculatorContent(ui
          -State, viewModel::onAction)`. Never passes the ViewModel down.
      269 -- `CalculatorContent(uiState, onAction, modifier)`: stateless,
          - wraps everything in `Scaffold`, applies `paddingValues`.     
      270 -  Column: `CalculatorDisplay` (weight 1f, bottom-end aligned) 
          -+ `CalculatorKeypad` (weight ~1.6f).                          
      271 -- `MainActivity` drops its template `Scaffold`/`Greeting` and 
          -hosts only `CalculatorScreen()` (avoid nested Scaffold double 
          -insets).                                                      
      272 -- Display: expression line (`bodyLarge`, `onSurfaceVariant`) +
          - value line (`displayLarge`). Both `maxLines = 1`,            
      273 -  `softWrap = false`; value uses `BasicText(autoSize = TextAut
          -oSize.StepBased(...))` (fallback: `horizontalScroll`).        
      274 -  When `error != null`, the value line shows `stringResource(e
          -rror.toMessageRes())` in `colorScheme.error`.                 
      275 -- Keypad (4 columns, 5 rows, all `Modifier.weight(1f)`; double
          --width keys use `weight(2f)`):                                
      276 -  ```                                                         
      277 -  [   AC   ] [ ⌫ ] [ ÷ ]                                      
      278 -  [ 7 ] [ 8 ] [ 9 ] [ × ]                                     
      279 -  [ 4 ] [ 5 ] [ 6 ] [ − ]                                     
      280 -  [ 1 ] [ 2 ] [ 3 ] [ + ]                                     
      281 -  [   0    ] [ . ] [ = ]                                      
      282 -  ```                                                         
      283 -  Keys defined once as data in `CalculatorKey.kt` (`label`, `a
          -ction`, `testTag`, `style`, `span`), rendered by `CalculatorKe
          -ypad`.                                                        
      284 -- Colors only from `MaterialTheme.colorScheme` (digits: `surfa
          -ceVariant`; operators: `secondaryContainer`, active operator: 
          -`secondary`;                                                  
      285 -  `=`: `primary`; AC/⌫: `tertiaryContainer`). `⌫` has `content
          -Description`.                                                 
      286 -- Test tags: `btn_0`..`btn_9`, `btn_decimal`, `btn_add`, `btn_
          -subtract`, `btn_multiply`, `btn_divide`, `btn_equals`,        
      287 -  `btn_clear`, `btn_delete`, `display_expression`, `display_va
          -lue`.                                                         
      288 -- Strings in `res/values/strings.xml`: `error_division_by_zero
          -` ("Can't divide by zero"), `error_overflow` ("Number too larg
          -e"),                                                          
      289 -  `error_invalid` ("Invalid expression"), `cd_delete` ("Delete
          -").                                                           
      290 -- `@Preview` light + dark for `CalculatorContent` (initial, mi
          -d-expression, long number, error).                            
      266 +### 4.3 Compose and keypad layout                             
      267 
      268 +**Screen**                                                    
      269 +- `CalculatorScreen(viewModel: CalculatorViewModel = viewModel
          + { CalculatorViewModel() })` collects state with `collectAsSta
          +teWithLifecycle()` and renders `CalculatorContent(uiState, vie
          +wModel::onAction)`. The ViewModel is never passed to children.
      270 +- `CalculatorContent` is stateless and wrapped in `Scaffold`. 
          +It applies `paddingValues` to its root.                       
      271 +- `MainActivity` hosts only `CalculatorScreen()`, with no nest
          +ed `Scaffold`.                                                
      272 +                                                              
      273 +**Display (`CalculatorDisplay`, in `CalculatorComponents.kt`)*
          +*                                                             
      274 +- Expression line: `bodyLarge`, `onSurfaceVariant`, `maxLines 
          += 1`, `softWrap = false`.                                     
      275 +- Value line: `displayLarge`, `maxLines = 1`, `softWrap = fals
          +e`. It is a polite live region (`Modifier.semantics { liveRegi
          +on = LiveRegionMode.Polite }`), so TalkBack announces results.
      276 +- Font size is picked by the value's character count, with no 
          +`autoSize`. Starting thresholds (tune on device): up to 9 char
          +acters at 56 sp, up to 13 at 40 sp, and anything longer at 28 
          +sp. The maximum is 17 characters.                             
      277 +- When `error` is set, the value line shows the error message 
          +in `colorScheme.error`.                                       
      278 +                                                              
      279 +**Keypad (`PlasticKeypad`, in `CalculatorComponents.kt`)**    
      280 +```                                                           
      281 +[ C ] [ ± ] [ ⌫ ] [ ÷ ]                                       
      282 +[ 7 ] [ 8 ] [ 9 ] [ × ]                                       
      283 +[ 4 ] [ 5 ] [ 6 ] [ − ]                                       
      284 +[ 1 ] [ 2 ] [ 3 ] [ + ]                                       
      285 +[   0   ] [ . ] [ = ]        (0 spans 2 columns)              
      286 +```                                                           
      287 +- 19 keys in a 4-column grid with 12 dp gaps. Each key carries
          + its `CalculatorAction`, and the keypad's only callback is `on
          +Action: (CalculatorAction) -> Unit`. There is no string-to-act
          +ion mapping.                                                  
      288 +- **Sizing:** rows and columns use `weight`, so the keypad fil
          +ls the space under the display. Each key is at least 48 dp in 
          +both directions. Portrait has room for this. In landscape, if 
          +the rows would fall below 48 dp, the keypad scrolls rather tha
          +n shrinking any key. This replaces the fixed 65 dp key height 
          +in the design.                                                
      289 +- Key colours by role: digits cream, operators lavender, utili
          +ty keys (`C`, `±`, `⌫`) peach, `=` mint. Colours don't change 
          +between light and dark themes.                                
      290 +                                                              
      291 +**Keys (pastel 3D, from the design)**                         
      292 +- Custom `Box` + `clickable`, with `indication = null` and `Ro
          +le.Button`. Do not use Material `Button`, `FilledTonalButton` 
          +or `IconButton`.                                              
      293 +- Face sinks 4 dp in 60 ms on press, then springs back with `S
          +pring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow
          +`.                                                            
      294 +- A 5 dp tinted plate under each face, coloured from `KeyStyle
          +.edge`. The 5 dp is part of the key's height, so the face is t
          +he key height minus 5 dp.                                     
      295 +- Labels are `#1E2630`, 26 sp, `FontWeight.Medium`, set explic
          +itly and never white.                                         
      296 +- `TextHandleMove` haptic on each press.                      
      297 +- Each key has an explicit `contentDescription`: `⌫` is "Delet
          +e", `±` is "Negate", `C` is "Clear", `=` is "Equals", and the 
          +operators and digits use their names.                         
      298 +- Test tags: `btn_0`–`btn_9`, `btn_decimal`, `btn_add`, `btn_s
          +ubtract`, `btn_multiply`, `btn_divide`, `btn_equals`, `btn_cle
          +ar`, `btn_delete`, `btn_negate`, plus `display_expression` and
          + `display_value`.                                             
      299 +                                                              
      300 +**Strings** (`res/values/strings.xml`): `error_division_by_zer
          +o` ("Can't divide by zero"), `error_overflow` ("Number too lar
          +ge"), `error_invalid` ("Invalid expression"), and content desc
          +riptions for the keys.                                        
      301 +                                                              
      302 +**Previews:** `@Preview` in light and dark for `CalculatorCont
          +ent` (initial, mid-expression, a 17-character number, an error
          +) and for `PlasticKeypad`.                                    
      303 +                                                              
      304 +### 4.4 Pastel palette and 3D keys (source: `docs/references/p
          +astel-ui-reference.md`)                                       
      305 +- `CalcColors` (`ui/theme/CalcColors.kt`) and `PlasticKey` / `
          +PlasticKeypad` (`CalculatorComponents.kt`) are taken from the 
          +design files, adapted as §4.3 describes.                      
      306 +- **Documented exception to the architecture skill:** the skil
          +l forbids hardcoded hex colours in composables. This design ne
          +eds fixed pastel colours in every theme, so the hex values liv
          +e only in `CalcColors.kt`, and the key composables reference t
          +hose tokens. This goes in the PR description.                 
      307 +- The reference file is the design source. android-dev follows
          + it directly, and the reviewer checks the rules listed there. 
      308 +                                                              
      309  ---
      310 
      311  ## 5. Dependency Injection
      312 
      296 -**Decision: no Hilt.** Plain constructor injection with defaul
          -t arguments plus the                                          
      297 -`viewModel { CalculatorViewModel() }` initializer from `lifecy
          -cle-viewmodel-compose`.                                       
      298 -Why: the object graph has two stateless, pure collaborators wi
          -th no Android dependencies, no scopes, and no                 
      299 -qualifiers to manage. Hilt would add a KSP plugin, an `Applica
          -tion` class, and annotations for zero                         
      300 -testability gain (tests already pass collaborators through the
          - constructor). Revisit if a repository or                     
      301 -persistence layer is ever added.                              
      313 +**Decision: no Hilt.** Plain constructor injection with defaul
          +t arguments, plus `viewModel { CalculatorViewModel() }` from `
          +lifecycle-viewmodel-compose`.                                 
      314 +Why: the object graph has two stateless, pure collaborators wi
          +th no Android dependencies and no scopes or qualifiers. Hilt w
          +ould add a KSP plugin, an `Application` class and annotations 
          +for no testability gain.                                      
      315 +Process-death restoration (D4) would add a `SavedStateHandle` 
          +parameter to the factory. It isn't in v1.                     
      316 +Revisit if a repository or persistence layer is ever added.   
      317 
      318  ---
      319 
      320  ## 6. Dispatchers and Testing
      321 
      307 -**Decision: evaluation runs synchronously inside `onAction` on
          - the main thread; no injected dispatcher.**                   
      308 -Why: operands are capped at 15 digits and math is DECIMAL128, 
          -so evaluation costs microseconds. Moving it to                
      309 -`withContext(defaultDispatcher)` would open an ordering race (
          -a digit tapped while `=` is in flight) and require            
      310 -extra state for zero benefit. This deliberately deviates from 
          -the skill's `performCalculation` sample. If async             
      311 -work is ever added, inject `defaultDispatcher: CoroutineDispat
          -cher` through the constructor (never hardcode).               
      322 +**Decision: evaluation runs synchronously in `onAction` on the
          + main thread, with no injected dispatcher.**                  
      323 +Why: operands are capped at 15 digits, expressions at 30 token
          +s, and math uses DECIMAL128, so evaluation costs microseconds.
          + Moving it to a background dispatcher would open an ordering r
          +ace, where a digit tapped during `=` could overtake it.       
      324 +Since the ViewModel launches no coroutines, `MainDispatcherRul
          +e` and the `testutil/` folder are dropped.                    
      325 
      313 -Testing:                                                      
      326 +**Testing**                                                   
      327  - **Domain** (`CalculatorEngineTest`, `DisplayFormatterTest`,
           `CalculatorInputTest`): plain JUnit4, no coroutines.
      328  - **Mapper** (`CalculatorUiStateMapperTest`): plain JUnit4.
      316 -- **ViewModel** (`CalculatorViewModelTest`): `MainDispatcherRu
          -le` (sets `Dispatchers.Main` to `StandardTestDispatcher`),    
      317 -  `runTest`, Turbine `viewModel.uiState.test { ... }` for emis
          -sion sequences.                                               
      318 -  Note: `StateFlow` does not re-emit equal values. For "ignore
          -d input" cases assert `viewModel.uiState.value`               
      319 -  or `expectNoEvents()`, never `awaitItem()`.                 
      320 -- **UI**: `CalculatorKeyTest` (JVM) verifies the keypad model 
          -maps every key to the right action and unique test tag.       
      321 -  Compose instrumented tests are optional (`connectedAndroidTe
          -st` is not a gate).                                           
      329 +- **ViewModel** (`CalculatorViewModelTest`): `runTest` and Tur
          +bine for emission sequences. For ignored inputs, assert `uiSta
          +te.value` or `expectNoEvents()`, not `awaitItem()`, since `Sta
          +teFlow` doesn't re-emit equal values.                         
      330 +- **Keypad model** (`CalculatorKeyTest`, JVM): each of the 19 
          +keys maps to the right `CalculatorAction`, test tags are uniqu
          +e, and the grid has 4 columns with `0` spanning 2.            
      331 +- Compose instrumented tests are optional and are not a merge 
          +gate.                                                         
      332  - Test names use backticks and Arrange–Act–Assert, per the rev
           iew-qa skill.
      323 -- Gate for every PR: `./gradlew assembleDebug` and `./gradlew 
          -testDebugUnitTest` green.                                     
      333 +- Required cases beyond the review-qa matrix: `±` alternation 
          +(`5 → -5 → 5`, and empty → `-0` → `0`), `±` on a result, the 3
          +0-token cap (a new operator is ignored, while `⌫` and digits o
          +n the current number still work), and `=` on a trailing operat
          +or.                                                           
      334 +- Gate for every PR: `./gradlew assembleDebug` and `./gradlew 
          +testDebugUnitTest` both green.                                
      335 
      336  ---
      337 
      338  ## 7. Build and Dependency Changes
      339 
      340  `gradle/libs.versions.toml`:
      330 -- `[versions]`: rename `lifecycleRuntimeKtx` to `lifecycle` an
          -d bump it to the latest stable 2.9.x/2.10.x that syncs with AG
          -P 9.5.3 (minimum 2.6.0 for `collectAsStateWithLifecycle`); add
          - `coroutines` (latest stable 1.10.x, matching the coroutines v
          -ersion pulled transitively) and `turbine` (latest stable 1.2.x
          -).                                                            
      331 -- `[libraries]`:                                              
      332 -  - `androidx-lifecycle-runtime-ktx` → `version.ref = "lifecyc
          -le"`                                                          
      333 -  - `androidx-lifecycle-runtime-compose = { group = "androidx.
          -lifecycle", name = "lifecycle-runtime-compose", version.ref = 
          -"lifecycle" }`                                                
      334 -  - `androidx-lifecycle-viewmodel-compose = { group = "android
          -x.lifecycle", name = "lifecycle-viewmodel-compose", version.re
          -f = "lifecycle" }`                                            
      335 -  - `kotlinx-coroutines-test = { group = "org.jetbrains.kotlin
          -x", name = "kotlinx-coroutines-test", version.ref = "coroutine
          -s" }`                                                         
      336 -  - `turbine = { group = "app.cash.turbine", name = "turbine",
          - version.ref = "turbine" }`                                   
      341 +- `[versions]`: rename `lifecycleRuntimeKtx` to `lifecycle` an
          +d move it to the latest stable release that syncs with AGP 9.5
          +.3. Add `coroutines` (latest stable 1.10.x) and `turbine` (lat
          +est stable 1.2.x). Versions are pinned in T1 and checked by a 
          +successful build.                                             
      342 +- `[libraries]`: `androidx-lifecycle-runtime-ktx` uses `lifecy
          +cle`. Add `androidx-lifecycle-runtime-compose`, `androidx-life
          +cycle-viewmodel-compose`, `kotlinx-coroutines-test` and `turbi
          +ne`.                                                          
      343 
      338 -`app/build.gradle.kts` `dependencies {}`:                     
      344 +`app/build.gradle.kts`:                                       
      345  - `implementation(libs.androidx.lifecycle.runtime.compose)`
      346  - `implementation(libs.androidx.lifecycle.viewmodel.compose)`
      347  - `testImplementation(libs.kotlinx.coroutines.test)`
      348  - `testImplementation(libs.turbine)`
      349 
      344 -No new plugins, no Hilt/KSP, no Room/Retrofit/Navigation. No m
          -aterial-icons dependency (use the `⌫` glyph or a vector drawab
          -le for Delete).                                               
      350 +No new plugins, no Hilt or KSP, no Room, Retrofit or Navigatio
          +n, and no icon library. The `⌫` key uses a glyph, or an inline
          + vector drawable if the glyph doesn't render.                 
      351 
      352  ---
      353 
      348 -## 8. Risks and Open Decisions (recommended default in **bold*
          -*)                                                            
      354 +## 8. Risks and Decisions                                     
      355 
      350 -| # | Topic | Options | Default |                             
      351 -|---|---|---|---|                                             
      352 -| D1 | Evaluation order | Precedence (`2+3×4=14`) vs immediate
          - (`=20`) | **Precedence**, matching modern phone calculators |
      353 -| D2 | Result precision carried forward | WYSIWYG (15 digits) 
          -vs hidden full precision | **WYSIWYG**: simpler and predictabl
          -e; `1÷3×3 = 0.999999999999999` |                              
      354 -| D3 | Overflow behavior | `Overflow` error at `≥ 10^15` vs de
          -liberate scientific notation | **Overflow error**: no E-notati
          -on anywhere |                                                 
      355 -| D4 | Process-death restoration | `SavedStateHandle` vs none 
          -| **None in v1** (rotation is covered by the ViewModel); later
          -, serialize tokens to `SavedStateHandle` |                    
      356 -| D5 | `±` and `%` keys | Add vs omit | **Omit** (out of spec)
          - |                                                            
      357 -| D6 | `=` after trailing operator (`5 + =`) | Drop operator v
          -s repeat operand | **Drop operator** → `5` |                  
      358 -| D7 | Operator while in Error | Ignore vs start `0 op` | **Ig
          -nore** |                                                      
      359 -| R1 | Library versions vs AGP 9.5.3 / compileSdk 37 | | Pin v
          -ersions in T1 only and verify with `assembleDebug` before othe
          -r work merges |                                               
      360 -| R2 | `BasicText` autoSize availability in BOM 2026.02.01 | |
          - Expected available; fallback is `horizontalScroll` + `maxLine
          -s = 1` |                                                      
      361 -| R3 | `Double` creeping in via `toDouble()`/literals | | Revi
          -ewer greps for `Double`, `toDouble`, `BigDecimal(` with non-st
          -ring args |                                                   
      362 -| R4 | Unicode `−` vs ASCII `-` | | Unicode `−`/`×`/`÷` only i
          -n `MathOperator.symbol` for display; numbers always use ASCII 
          -`-` so `BigDecimal(text)` parses |                            
      356 +### 8.1 Decisions (final)                                     
      357 +                                                              
      358 +| # | Topic | Decision |                                      
      359 +|---|---|---|                                                 
      360 +| D1 | Evaluation order | Precedence (`2 + 3 × 4 = 14`) |     
      361 +| D2 | Result precision | Carried forward as displayed, at 15 
          +digits |                                                      
      362 +| D3 | Overflow | Error at `≥ 10^15`. No E-notation anywhere |
      363 +| D4 | Process death | Not restored in v1 |                   
      364 +| D5 | `±` and `%` | `±` added (toggles sign). `%` omitted |  
      365 +| D6 | `5 + =` | Gives `5` (trailing operator dropped) |      
      366 +| D7 | Operator while in error | Ignored |                    
      367 +| D8 | Expression length | Capped at 30 tokens. Further additi
          +ons ignored |                                                 
      368 +| D9 | `±` on empty entry | Starts `-0` |                     
      369 +| D10 | Active-operator highlight | Dropped for v1 |          
      370 +| D11 | Display font sizing | By character count (thresholds i
          +n §4.3), not `autoSize` |                                     
      371 +| D12 | Keypad | Design grid with `⌫` in the `%` slot. Typed `
          +CalculatorAction`s. Weighted sizing with a 48 dp minimum, and 
          +scroll when needed |                                          
      372 +| D13 | DI | No Hilt. Constructor defaults |                  
      373 +| D14 | Dispatchers | Synchronous on main. No `MainDispatcherR
          +ule` |                                                        
      374 +                                                              
      375 +### 8.2 Risks                                                 
      376 +                                                              
      377 +| # | Risk | Mitigation |                                     
      378 +|---|---|---|                                                 
      379 +| R1 | Library versions vs AGP 9.5.3 / compileSdk 37 | Pin in 
          +T1 and verify with `assembleDebug` before other work merges | 
      380 +| R2 | `Double` creeping in via `toDouble()` or literals | Rev
          +iewer greps for `Double`, `toDouble`, `Float`, and `BigDecimal
          +(` with non-string args (T8) |                                
      381 +| R3 | Unicode `−`, `×`, `÷` leaking into numbers | Unicode sy
          +mbols are display-only (`MathOperator.symbol`). Numbers always
          + use ASCII `-` |                                              
      382 +| R4 | Landscape height with a 48 dp minimum per key | Keypad 
          +scrolls instead of shrinking keys. Verified on a landscape emu
          +lator in T7 |                                                 
      383 +| R5 | `⌫` glyph missing from the system font | Check on an em
          +ulator in T6. Fall back to an inline vector drawable |        
      384 +| R6 | Fixed pastel colours vs the skill's "no hex in composab
          +les" rule | Hex limited to `CalcColors.kt`. Documented excepti
          +on (§4.4) |                                                   
      385 +| R7 | `-0` entry shown on the display | Intended. It evaluate
          +s to `0`, and typing a digit replaces the zero |              

⏺ The plan is written. Next I'll sync the task list to it.

⏺ Write(docs/tasks.md)
  ⎿  Added 81 lines, removed 39 lines
        1  # Calcajani – Task Breakdown
        2 
        3 -Spec: `docs/architecture-plan.md`. One task = one PR = one bra
          -nch off `main`.                                               
        4 -Pipeline per task (CLAUDE.md): android-dev implements → androi
          -d-qa writes/runs tests → android-reviewer reviews.            
        3 +Spec: `docs/architecture-plan.md` (approved). UI design source
          +: `docs/references/pastel-ui-reference.md`.                   
        4 +One task = one PR = one branch off `main`.                    
        5 +Pipeline per task (CLAUDE.md): android-dev implements → androi
          +d-qa writes and runs tests → android-reviewer reviews.        
        6  Every task must leave `./gradlew assembleDebug` and `./gradlew
            testDebugUnitTest` green.
        6 -Paths below are relative to `app/src/{main,test}/java/com/exam
          -ple/calcajani/` unless they start with `app/` or `gradle/`.   
        7 +Paths are relative to `app/src/{main,test}/java/com/example/ca
          +lcajani/` unless they start with `app/`, `gradle/` or `docs/`.
        8 
        8 -Dependency graph: `T1` and `T2` can start in parallel → `T3` (
          -needs T2) → `T4` (needs T1, T3) → `T5` → `T6` → `T7`.         
        9 +**Dependency graph:** `T1` and `T2` start in parallel → `T3` (
          +needs T2) → `T4` (needs T1, T3) → `T5` (needs T4) → `T6` (need
          +s T5) → `T7` (needs T6) → `T8`.                               
       10 
       11  ---
       12 
       13  - [ ] **T1 – Build and test dependencies**
       14    - Branch: `feat/build-deps`
       15    - Touches: `gradle/libs.versions.toml`, `app/build.gradle.kt
           s`
       15 -  - Creates: `testutil/MainDispatcherRule.kt` (test source set
          -)                                                             
       16    - Depends on: none
       17 -  - Work: unify lifecycle artifacts on one `lifecycle` version
          - ref (≥ 2.6.0, latest stable that syncs); add `lifecycle-runti
          -me-compose`, `lifecycle-viewmodel-compose`, `kotlinx-coroutine
          -s-test`, `turbine` exactly as in plan §7. No other dependencie
          -s or plugins.                                                 
       18 -  - Acceptance: Gradle sync and `assembleDebug` succeed; no Hi
          -lt/KSP/Room/Retrofit/Navigation added; existing app still laun
          -ches.                                                         
       19 -  - Tests: `MainDispatcherRuleTest` (one test proving `Dispatc
          -hers.Main` is the test dispatcher inside the rule). Template `
          -ExampleUnitTest` still passes.                                
       17 +  - Work: rename `lifecycleRuntimeKtx` to `lifecycle` and pin 
          +the latest stable release that syncs with AGP 9.5.3. Add `coro
          +utines` and `turbine` version refs. Add `lifecycle-runtime-com
          +pose`, `lifecycle-viewmodel-compose`, `kotlinx-coroutines-test
          +` and `turbine` exactly as in plan §7. Nothing else.          
       18 +  - Acceptance: Gradle sync and `assembleDebug` succeed. No Hi
          +lt, KSP, Room, Retrofit or Navigation added. The template app 
          +still launches.                                               
       19 +  - Tests: the template `ExampleUnitTest` still passes. No new
          + tests.                                                       
       20 
       21 -- [ ] **T2 – Domain model, engine, and formatter**            
       21 +- [ ] **T2 – Domain types, engine and formatter**             
       22    - Branch: `feat/calculator-domain`
       23 -  - Creates: `domain/model/{MathOperator,CalculatorError,Calcu
          -lationResult,ExpressionToken,CalculatorLimits}.kt`, `domain/en
          -gine/CalculatorEngine.kt`, `domain/format/DisplayFormatter.kt`
       24 -  - Depends on: none (JUnit4 already present)                 
       25 -  - Acceptance: zero `android.*`/`androidx.*` imports under `d
          -omain/`; no `Double`/`Float`/`toDouble`/`BigDecimal(double)`; 
          -engine never throws; precedence evaluation; DECIMAL128 math; `
          -DivisionByZero` and `Overflow` per plan §3.2; formatter rules 
          -per plan §3.3 (never `E` notation).                           
       23 +  - Creates: `domain/CalculatorTypes.kt`, `domain/CalculatorEn
          +gine.kt`, `domain/DisplayFormatter.kt`                        
       24 +  - Depends on: none                                          
       25 +  - Acceptance: zero `android.*` or `androidx.*` imports under
          + `domain/`. No `Double`, `Float`, `toDouble` or `BigDecimal(do
          +uble)`. The engine never throws. Precedence is `×`/`÷` before 
          +`+`/`−`. Math uses `DECIMAL128`. `CalculatorLimits.MAX_DIGITS 
          += 15` and `MAX_TOKENS = 30` are defined here. The formatter ne
          +ver outputs `E` notation (plan §3.3).                         
       26    - Tests:
       27 -    - `CalculatorEngineTest`: review-qa matrix A1–A6. Basic op
          -s; `0.1 + 0.2 = 0.3`; `1.005 × 2 = 2.01`; `3 − 8 = -5`; negati
          -ve × negative; `0 + 5`, `0 × 99`, `0 ÷ 5`; `5 ÷ 0` and `0 ÷ 0`
          - → `CalculationResult.Failure(CalculatorError.DivisionByZero)`
          -; `999999999999999 × 999999999999999` → `Failure(Overflow)`; p
          -recedence `2 + 3 × 4 = 14`; `1 ÷ 3` does not throw; malformed 
          -tokens (`[]`, `[op]`, `[n, op]`, `["1..2"]`) → `Failure(Invali
          -dExpression)`.                                                
       28 -    - `DisplayFormatterTest`: `4.00`→`"4"`, `1000`→`"1000"` (n
          -o `1E+3`), zero with scale→`"0"`, `1/3`→15 digits, `1E-18`→`"0
          -"`, negatives, 15-digit integer unchanged.                    
       27 +    - `CalculatorEngineTest`: review-qa matrix A1–A6. Basic op
          +s. `0.1 + 0.2 = 0.3`. `1.005 × 2 = 2.01`. `3 − 8 = -5`. Negati
          +ve × negative. `0 + 5`, `0 × 99`, `0 ÷ 5`. `5 ÷ 0` and `0 ÷ 0`
          + → `CalculationResult.Failure(CalculatorError.DivisionByZero)`
          +. `999999999999999 × 999999999999999` → `Failure(Overflow)`. `
          +2 + 3 × 4 = 14`. `1 ÷ 3` does not throw. Malformed token lists
          + → `Failure(InvalidExpression)`.                              
       28 +    - `DisplayFormatterTest`: `4.00` → `"4"`. `1000` → `"1000"
          +`. Zero with a scale → `"0"`. `1 ÷ 3` → 15 digits. `1E-18` → `
          +"0"`. Negatives. A 15-digit integer is unchanged.             
       29 
       30  - [ ] **T3 – Input state machine**
       31    - Branch: `feat/calculator-input`
       32 -  - Creates: `domain/input/CalculatorInput.kt`                
       32 +  - Creates: `domain/CalculatorInput.kt`                      
       33    - Depends on: T2
       34 -  - Acceptance: implements every cell of the rules table in pl
          -an §3.4; immutable (every method returns a new instance); pure
          - Kotlin; digit cap of 15 digits per operand.                  
       35 -  - Tests: `CalculatorInputTest`: leading zeros (`0`,`0`→`"0"`
          -; `0`,`5`→`"5"`); `.` on empty→`"0."`; second `.` ignored; ope
          -rator replacement (`+` then `−`); operator on empty→`["0", op]
          -`; trailing `.` stripped on operator; 16th digit ignored; dele
          -te in each state (operator, multi-char number, last digit → em
          -pty, `"-5"` → empty); `tokensForEvaluation` drops trailing ope
          -rator; Evaluated/Error state transitions for digit, `.`, opera
          -tor, delete, equals.                                          
       34 +  - Acceptance: a sealed `CalculatorInput` with `Editing`, `Ev
          +aluated` and `Failed`. Implements every cell of the plan §3.4 
          +table, including `±`, `C`, and the `MAX_TOKENS` cap. Pure Kotl
          +in and immutable: every transition returns a new value.       
       35 +  - Tests: `CalculatorInputTest`.                             
       36 +    - Leading zeros: `0`, `0` → `"0"`. `0`, `5` → `"5"`. `"0"`
          +, `5` → `"5"`.                                                
       37 +    - `.` on empty → `"0."`. A second `.` is ignored.         
       38 +    - Operator replacement (`+` then `−`). An operator on empt
          +y → `["0", op]`. A trailing `.` is stripped when an operator i
          +s added.                                                      
       39 +    - 16th digit ignored.                                     
       40 +    - `±`: `5` → `-5` → `5`. Empty → `-0` → `0` → `-0`. On an 
          +operator → adds `-0`. On `Evaluated` → flips the result, and `
          +"0"` is unchanged.                                            
       41 +    - `⌫` in each state, including `"-5"` → `"-"` removes the 
          +token, and `"-0"` → `"-"` removes the token.                  
       42 +    - `=` with a trailing operator → evaluates the rest (`5 +`
          + → `5`). `=` on a single number → no-op.                      
       43 +    - Cap: at 30 tokens, a new operator, a new number or a `±`
          + that adds a token is ignored. A digit on the current number, 
          +`⌫`, and replacing an operator still work.                    
       44 +    - Evaluated and Failed transitions for each key.          
       45 
       37 -- [ ] **T4 – ViewModel, UiState, actions**                    
       46 +- [ ] **T4 – UI state, actions and ViewModel**                
       47    - Branch: `feat/calculator-viewmodel`
       39 -  - Creates: `ui/calculator/{CalculatorAction,CalculatorUiStat
          -e,CalculatorViewModel}.kt` (mapper `CalculatorInput.toUiState(
          -)` in `CalculatorUiState.kt`)                                 
       48 +  - Creates: `ui/calculator/CalculatorUiState.kt` (`Calculator
          +UiState`, `CalculatorAction`, `CalculatorInput.toUiState()`), 
          +`ui/calculator/CalculatorViewModel.kt`                        
       49    - Depends on: T1, T3
       41 -  - Acceptance: single `onAction` entry point; private `Mutabl
          -eStateFlow` exposed via `asStateFlow()`; updates through `_uiS
          -tate.update {}`; no `init {}` work, no `Channel`, no `LiveData
          -`, no hardcoded dispatchers; constructor defaults `CalculatorE
          -ngine()` / `DisplayFormatter()`; non-digit `Char` in `Digit` i
          -gnored.                                                       
       50 +  - Acceptance: `CalculatorAction` includes `Digit`, `Operator
          +`, `Decimal`, `Negate`, `Equals`, `Delete` and `Clear`. `Calcu
          +latorUiState` has `expression`, `displayValue` and `error`, wi
          +th no active-operator field. The ViewModel keeps `input` as a 
          +private var and publishes through private `_uiState` with `upd
          +ate { }` and `asStateFlow()`. There's a single `onAction` entr
          +y point. There is no logic in `init {}`, no `Channel`, no `Liv
          +eData`, and no dispatchers. Non-digit `Char` in `Digit` is ign
          +ored.                                                         
       51    - Tests:
       43 -    - `CalculatorUiStateMapperTest`: expression text with Unic
          -ode symbols, `" ="` suffix after evaluation, `displayValue` fa
          -llback to previous operand / `"0"`, `activeOperator`, error pa
          -ssthrough.                                                    
       44 -    - `CalculatorViewModelTest` (MainDispatcherRule + `runTest
          -` + Turbine): review-qa matrix B1–B6. Initial state; leading z
          -eros; decimal edge cases; operator replacement; chained `2 + 3
          - × 4 = 14`; delete to `"0"`; `AC` resets everything; `5 ÷ 0 =`
          - sets `DivisionByZero`, then digit clears error and starts fre
          -sh; continue from result (`2 + 3 = + 1 =` → `6`). Ignored inpu
          -ts asserted with `uiState.value` / `expectNoEvents()`.        
       52 +    - `CalculatorUiStateMapperTest`: Unicode symbols in the ex
          +pression text, `" ="` suffix after evaluation, `displayValue` 
          +falls back to `"0"`, and error passthrough.                   
       53 +    - `CalculatorViewModelTest` (`runTest` + Turbine, no `Main
          +DispatcherRule`): review-qa matrix B1–B6. Initial state. Leadi
          +ng zeros. Decimal edge cases. Operator replacement. `2 + 3 × 4
          + = 14`. `C` resets everything. `5 ÷ 0 =` → error, then a digit
          + clears it and starts fresh. `2 + 3 = + 1 =` → `6`. `±` altern
          +ation and `±` on a result. The 30-token cap. Ignored inputs ar
          +e asserted with `uiState.value` or `expectNoEvents()`.        
       54 
       46 -- [ ] **T5 – Stateless Compose UI**                           
       47 -  - Branch: `feat/calculator-ui`                              
       48 -  - Creates: `ui/calculator/components/{CalculatorDisplay,Calc
          -ulatorKeypad,CalculatorKey,CalculatorErrorText}.kt`, `Calculat
          -orContent` in `ui/calculator/CalculatorScreen.kt`             
       49 -  - Touches: `app/src/main/res/values/strings.xml`            
       55 +- [ ] **T5 – Pastel theme and 3D keys**                       
       56 +  - Branch: `feat/pastel-keys`                                
       57 +  - Creates: `ui/theme/CalcColors.kt`, `ui/calculator/Calculat
          +orComponents.kt` (`KeyStyle`, `PlasticKeyStyles`, `PlasticKey`
          +, `PlasticKeypad`)                                            
       58 +  - Touches: `app/src/main/res/values/strings.xml` (key conten
          +t descriptions)                                               
       59    - Depends on: T4
       51 -  - Acceptance: `CalculatorContent(uiState, onAction, modifier
          -)` is stateless, wrapped in `Scaffold` with `paddingValues` ap
          -plied; keypad layout and test tags exactly per plan §4.3; only
          - `Modifier.weight` sizing (no fixed key heights); only `Materi
          -alTheme` colors/typography (no hex colors); display `maxLines 
          -= 1`, `softWrap = false`, autoSize or horizontal scroll; error
          - rendered via string resources; `⌫` has `contentDescription`; 
          -`@Preview` light + dark for initial, mid-expression, 17-char n
          -umber, and error states.                                      
       52 -  - Tests: `CalculatorKeyTest` (JVM): 19 keys; each digit `0`–
          -`9` maps to `Digit(c)`; each operator maps to the right `MathO
          -perator`; test tags unique and match plan; each row's spans su
          -m to 4.                                                       
       60 +  - Source: `docs/references/pastel-ui-reference.md` (follow i
          +ts design rules).                                             
       61 +  - Acceptance:                                               
       62 +    - `CalcColors` uses the design palette. Hex values appear 
          +only in `CalcColors.kt`.                                      
       63 +    - `PlasticKeypad(onAction: (CalculatorAction) -> Unit)` is
          + the only callback, and each key carries its `CalculatorAction
          +`.                                                            
       64 +    - The layout is `[C][±][⌫][÷]` / `[7][8][9][×]` / `[4][5][
          +6][−]` / `[1][2][3][+]` / `[0 (2 cols)][.][=]`, in a 4-column 
          +grid with 12 dp gaps.                                         
       65 +    - Rows size by `weight`, and each key is at least 48 dp. T
          +he keypad scrolls when it doesn't fit.                        
       66 +    - Custom `Box` + `clickable`, `indication = null`, `Role.B
          +utton`. No Material `Button`.                                 
       67 +    - The press sink and spring match the design. The 5 dp edg
          +e is part of the key's height.                                
       68 +    - Labels are `#1E2630`, 26 sp, `FontWeight.Medium`, never 
          +white.                                                        
       69 +    - `TextHandleMove` haptic on press.                       
       70 +    - Explicit `contentDescription` on every key.             
       71 +    - Test tags exactly as in plan §4.3.                      
       72 +  - Tests:                                                    
       73 +    - `CalculatorKeyTest` (JVM): 19 keys. Each digit maps to `
          +Digit(c)`. Each operator maps to the right `MathOperator`. `±`
          +, `C`, `⌫`, `=` and `.` map correctly. Test tags are unique. T
          +he grid is 4 columns, and `0` spans 2.                        
       74 +    - `@Preview` for `PlasticKeypad` in light and dark, to che
          +ck that labels are readable and no grey outline appears.      
       75 
       54 -- [ ] **T6 – Screen wiring and MainActivity**                 
       55 -  - Branch: `feat/calculator-screen`                          
       56 -  - Touches: `ui/calculator/CalculatorScreen.kt` (add stateful
          - `CalculatorScreen`), `MainActivity.kt`                       
       76 +- [ ] **T6 – Display and stateless content**                  
       77 +  - Branch: `feat/calculator-content`                         
       78 +  - Creates: `CalculatorDisplay` in `ui/calculator/CalculatorC
          +omponents.kt`, `CalculatorContent` in `ui/calculator/Calculato
          +rScreen.kt`                                                   
       79 +  - Touches: `app/src/main/res/values/strings.xml` (error mess
          +ages)                                                         
       80    - Depends on: T5
       58 -  - Acceptance: `CalculatorScreen` obtains the VM via `viewMod
          -el { CalculatorViewModel() }`, collects with `collectAsStateWi
          -thLifecycle()` (never `collectAsState()`), passes `viewModel::
          -onAction` (ViewModel never passed to children); `MainActivity`
          - keeps `enableEdgeToEdge()`, removes template `Scaffold`/`Gree
          -ting`/`GreetingPreview` and hosts `CalcajaniTheme { Calculator
          -Screen() }`; state survives rotation; manual smoke test on emu
          -lator (`12.5 + 3 × 2 = 18.5`, `5 ÷ 0`, long input).           
       59 -  - Tests: all existing unit tests green. Optional (not a gate
          -): `CalculatorScreenTest` instrumented test using the test tag
          -s for a `2 + 3 =` flow.                                       
       81 +  - Acceptance:                                               
       82 +    - `CalculatorContent(uiState, onAction, modifier)` is stat
          +eless, wrapped in `Scaffold`, and applies `paddingValues` to i
          +ts root.                                                      
       83 +    - The display has an expression line and a value line. Bot
          +h are `maxLines = 1` and `softWrap = false`.                  
       84 +    - The value line is a polite live region.                 
       85 +    - Font size comes from a pure function of the character co
          +unt (thresholds in plan §4.3): up to 9 characters at 56 sp, up
          + to 13 at 40 sp, longer at 28 sp.                             
       86 +    - When `error` is set, the value line shows the error mess
          +age in `colorScheme.error`.                                   
       87 +    - Only `MaterialTheme` tokens are used, apart from the pas
          +tel palette.                                                  
       88 +  - Tests:                                                    
       89 +    - `DisplayTextSizeTest` (JVM): the size thresholds, includ
          +ing the boundaries at 9 and 13 characters.                    
       90 +    - `@Preview` for `CalculatorContent` in light and dark: in
          +itial, mid-expression, a 17-character number, and an error.   
       91 
       61 -- [ ] **T7 – Final review pass and fixes**                    
       92 +- [ ] **T7 – Screen wiring and MainActivity**                 
       93 +  - Branch: `feat/calculator-screen`                          
       94 +  - Touches: `ui/calculator/CalculatorScreen.kt` (adds the sta
          +teful `CalculatorScreen`), `MainActivity.kt`                  
       95 +  - Depends on: T6                                            
       96 +  - Acceptance:                                               
       97 +    - `CalculatorScreen(viewModel = viewModel { CalculatorView
          +Model() })` collects with `collectAsStateWithLifecycle()`, nev
          +er `collectAsState()`, and passes `viewModel::onAction` to `Ca
          +lculatorContent`.                                             
       98 +    - `MainActivity` keeps `enableEdgeToEdge()`, removes the t
          +emplate `Scaffold`, `Greeting` and `GreetingPreview`, and host
          +s `CalcajaniTheme { CalculatorScreen() }`.                    
       99 +    - State survives rotation.                                
      100 +    - Manual check on a phone emulator, portrait and landscape
          +: `12.5 + 3 × 2 = 18.5`, `5 ÷ 0`, `±` on a result, a 30-token 
          +expression, and that keys stay at least 48 dp with the keypad 
          +scrolling in landscape.                                       
      101 +    - The `⌫` glyph renders. If it doesn't, switch to an inlin
          +e vector drawable.                                            
      102 +  - Tests: all existing unit tests pass. Optional, not a gate:
          + a `CalculatorScreenTest` instrumented test for `2 + 3 =`, usi
          +ng the test tags.                                             
      103 +                                                              
      104 +- [ ] **T8 – Final review and fixes**                         
      105    - Branch: `feat/review-fixes`
       63 -  - Touches: only files flagged by the review                 
       64 -  - Depends on: T1–T6 merged                                  
       65 -  - Work: android-reviewer does a read-only audit of `main` ag
          -ainst review-qa §1 and §3 (grep for `Double`, `toDouble`, `Flo
          -at`, `BigDecimal(` with non-string args, `android.` under `dom
          -ain/`, `collectAsState(`, `Channel`, hex `Color(0x`); android-
          -dev fixes every CRITICAL/MAJOR finding; android-qa adds tests 
          -for any gap found.                                            
       66 -  - Acceptance: zero CRITICAL/MAJOR findings open; `assembleDe
          -bug` and `testDebugUnitTest` green with zero failures; session
          - log exported to `docs/logs/`.                                
       67 -  - Tests: regression tests for every fixed finding.          
      106 +  - Touches: only the files flagged by review                 
      107 +  - Depends on: T1–T7 merged                                  
      108 +  - Work: android-reviewer audits `main` read-only against rev
          +iew-qa §1 and §3. Grep for `Double`, `toDouble`, `Float`, `Big
          +Decimal(` with non-string arguments, `android.` under `domain/
          +`, `collectAsState(`, `Channel`, and hex colours outside `Calc
          +Colors.kt`. android-dev fixes every CRITICAL and MAJOR finding
          +. android-qa adds regression tests for each fix. Record the sk
          +ill deviations in the PR descriptions (constructor DI instead 
          +of Hilt, no dispatcher, fixed pastel hex values).             
      109 +  - Acceptance: zero open CRITICAL or MAJOR findings. `assembl
          +eDebug` and `testDebugUnitTest` pass with zero failures. Sessi
          +on log exported to `docs/logs/`.                              

⏺ One inconsistency to fix: the glyph risk in the plan says T6, but the ⌫ key
  lives in the keypad, which is T5.

⏺ Update(docs/architecture-plan.md)
  ⎿  Added 1 line, removed 1 line
      380  | R2 | `Double` creeping in via `toDouble()` or literals | Rev
           iewer greps for `Double`, `toDouble`, `Float`, and `BigDecimal
           (` with non-string args (T8) |
      381  | R3 | Unicode `−`, `×`, `÷` leaking into numbers | Unicode sy
           mbols are display-only (`MathOperator.symbol`). Numbers always
            use ASCII `-` |
      382  | R4 | Landscape height with a 48 dp minimum per key | Keypad
           scrolls instead of shrinking keys. Verified on a landscape emu
           lator in T7 |
      383 -| R5 | `⌫` glyph missing from the system font | Check on an em
          -ulator in T6. Fall back to an inline vector drawable |        
      383 +| R5 | `⌫` glyph missing from the system font | Check on an em
          +ulator in T5 (keypad) and T7 (final check). Fall back to an in
          +line vector drawable |                                        
      384  | R6 | Fixed pastel colours vs the skill's "no hex in composab
           les" rule | Hex limited to `CalcColors.kt`. Documented excepti
           on (§4.4) |
      385  | R7 | `-0` entry shown on the display | Intended. It evaluate
           s to `0`, and typing a digit replaces the zero |

  Ran 1 shell command (ctrl+o to expand)

⏺ All three files are updated and ready for review. Nothing is committed yet,
  and no production code has been touched.

  1. docs/architecture-plan.md
  - The Mermaid diagrams (component map and = data flow) are in section 0.
  - Every section reflects the review. The main changes:
    - ± is in and % is out. The keypad uses ⌫ in the % slot.
    - Typed CalculatorActions, with no string mapping.
    - Keys size by weight with a 48 dp minimum, and the keypad scrolls when
      needed.
    - Pastel 3D keys follow the design, with the exception to the skill's hex
      rule documented.
    - The sealed input state, the 30-token cap, and the -0 start for ±.
    - Active-operator highlight dropped. Display font sizes picked by character
      count.
  - Section 8 lists the 14 final decisions and 7 risks.

  2. docs/references/pastel-ui-reference.md
  - Contains your Colors.kt and PlasticKeys.kt, copied from the files by script
    rather than retyped. The design rules from your prompt are included too.
  - The header lists the changes for our app: the package names, typed actions,
    weight sizing, and the ⌫ key.

  3. docs/tasks.md
  - Eight PR-sized tasks, in dependency order:
    a. Build deps
    b. Domain types, engine and formatter
    c. Input state machine
    d. UI state, actions and ViewModel
    e. Pastel theme and 3D buttons
    f. Display and stateless content
    g. Screen wiring and MainActivity
    h. Final review and fixes
  - Each task lists its files, dependencies, acceptance criteria and tests.

  Choices I made that you didn't explicitly approve
  - Accessibility: the value line is a polite live region, so TalkBack reads out
    results.
  - Font thresholds: 9 and 13 characters, with sizes of 56, 40 and 28 sp. These
    are starting points to tune on a device.
  - Landscape: keys stay at least 48 dp and the keypad scrolls. I didn't add a
    portrait lock.

  Tell me if you want any of these changed. Once you're happy, I can commit the
  docs to a branch.
✻ Brewed for 1m 32s · done 5:04 PM