# d-Prolog Web

A browser-based implementation of Donald Nute's **d-Prolog** defeasible inference engine.

## About d-Prolog

d-Prolog is a nonmonotonic extension of Prolog that implements *defeasible logic* — a system of reasoning where rules can have exceptions and conflicting rules are resolved through specificity, explicit superiority, and preemption. It was developed by Donald Nute at the University of Georgia and described in:

> Donald Nute, "Defeasible Prolog," Research Report AI-1993-04, Artificial Intelligence Programs, The University of Georgia, 1993. [(PDF)](ai199304.pdf)

The system extends standard Prolog with three new rule types:

- **Defeasible rules** (`head := body`) — rules that typically hold but can be defeated
- **Undercutting defeaters** (`head :^ body`) — rules that block a conclusion without supporting the opposite
- **Strong negation** (`neg goal`) — explicit negation distinct from Prolog's negation-by-failure

d-Prolog supports two query modes: `@ Goal` tests whether a goal is defeasibly derivable, and `@@ Goal` provides an exhaustive report ("definitely yes," "presumably yes," "presumably no," "definitely no," or "can draw no conclusion"). The `whynot` facility explains why a goal fails by identifying which rules are obstructed by which defeaters.

The Prolog source code is from *Prolog Programming in Depth* by Michael A. Covington, Donald Nute, and Andre Vellino (Prentice Hall, 1997).

## Architecture

The application runs entirely in the browser with no server-side component:

- **[SWI-Prolog](https://www.swi-prolog.org/)** compiled to WebAssembly via [swipl-wasm](https://github.com/SWI-Prolog/npm-swipl-wasm) executes the d-Prolog inference engine natively in the browser
- **ClojureScript** with [Reagent](https://reagent-project.github.io/) provides the reactive UI
- **[shadow-cljs](https://github.com/thheller/shadow-cljs)** handles the build toolchain

The original `dprolog.pl` and `dputils.pl` have been lightly patched for SWI-Prolog WASM compatibility (operator declarations, I/O adjustments, dynamic predicate management). User programs entered in the editor are loaded into the Prolog knowledge base via `load_string`, and query results — including `write`/`nl` output from `@@` and `whynot` — are captured through Emscripten's print callback.

## Running

```bash
npm install
npx shadow-cljs watch app
```

Then open [http://localhost:8080](http://localhost:8080).

The first load downloads the SWI-Prolog WASM runtime (~4 MB). Once the status indicator shows "Engine Ready," select an example from the dropdown or write your own d-Prolog program, then run queries using the suggested query buttons or the input bar.

## Examples

The application includes examples from the Nute paper and beyond:

| Example | Demonstrates |
|---------|-------------|
| Tweety / Penguin | Specificity — penguin rule is more specific than bird rule |
| Nixon Diamond | Mutual defeat — neither rule is superior, "can't tell" |
| Undercutting Defeaters | Pure defeaters (`:^`) that block without supporting the contrary |
| Incompatibility & Superiority | `incompatible/2` and `sup/2` declarations |
| Preemption | Defeater preemption by superior rules (toggle preemption to see effect) |
| Born-In / Citizenship | Specificity with strict rules and naturalized citizens |
| Capitalist / Marxist | Incompatibility between non-complement predicates |
| Altered Penguin | Defeater undercuts penguin rule without supporting flight |
| Southern Democrat | Preemption with multiple Tweety Triangles |
| College Student | Specificity fails to distinguish — "can't tell" |
| Yale Shooting Problem | Situation calculus with frame axiom and causal rules |
| Pharmacovigilance | Warfarin-fluconazole drug interaction modeled as situation calculus |

## License

The ClojureScript source, HTML, and CSS are licensed under the [BSD 2-Clause License](LICENSE).

The Prolog inference engine (`dprolog.pl`, `dputils.pl`, and their derivatives in `public/prolog/`) is Copyright 1997 Prentice-Hall, Inc. and is made available **for educational use only**. See the original source files for details.
