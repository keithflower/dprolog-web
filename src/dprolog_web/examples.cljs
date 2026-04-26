(ns dprolog-web.examples)

(def examples
  [["Tweety / Penguin"
    {:program
     "% Classic Tweety Triangle example
% Birds typically fly, but penguins don't.

bird(tweety).
penguin(tweety).
bird(opus).

bird(X) :- penguin(X).

flies(X) := bird(X).
neg flies(X) := penguin(X)."
     :queries ["@ flies(opus)"
               "@ flies(tweety)"
               "@@ flies(tweety)"
               "@@ flies(opus)"
               "whynot(flies(tweety))"]}]

   ["Nixon Diamond"
    {:program
     "% Nixon Diamond: Quakers are typically pacifists,
% Republicans are typically not. Nixon is both.

quaker(nixon).
republican(nixon).

pacifist(X) := quaker(X).
neg pacifist(X) := republican(X)."
     :queries ["@@ pacifist(nixon)"
               "@ pacifist(nixon)"
               "@ neg pacifist(nixon)"
               "whynot(pacifist(nixon))"]}]

   ["Undercutting Defeaters"
    {:program
     "% Birds typically fly, but an injured wing
% is an undercutting defeater (not a rebuttal).

bird(robbie).
bird(sam).
injured_wing(robbie).

flies(X) := bird(X).
neg flies(X) :^ injured_wing(X)."
     :queries ["@ flies(sam)"
               "@ flies(robbie)"
               "@@ flies(robbie)"
               "whynot(flies(robbie))"]}]

   ["Incompatibility & Superiority"
    {:program
     "% Adults and minors are incompatible categories.
% Being young makes you a minor, which is superior
% to the default of being an adult.

person(sam).
young(sam).
person(mary).

adult(X) := person(X).
minor(X) := young(X).

incompatible(adult(X), minor(X)).

sup((minor(X) := young(X)), (adult(X) := person(X)))."
     :queries ["@@ adult(sam)"
               "@@ minor(sam)"
               "@@ adult(mary)"
               "whynot(adult(sam))"
               "dictionary"
               "contradictions"]}]

   ["Preemption Example"
    {:program
     "% With preemption enabled, a defeater can itself be
% defeated if there is a superior rule supporting
% the original conclusion.

bird(polly).
trained(polly).
parrot(polly).
bird(X) :- parrot(X).

flies(X) := bird(X).
neg flies(X) := parrot(X).
flies(X) := trained(X).

sup((flies(X) := trained(X)), (neg flies(X) := parrot(X)))."
     :queries ["@@ flies(polly)"
               "@ flies(polly)"
               "whynot(flies(polly))"]}]

   ["Born-In / Citizenship"
    {:program
     "% Americans are typically born in the US,
% but naturalized citizens typically were not.
% Naturalized citizens are a more specific class.

american(jose).
neg native_born(jose).

naturalized_citizen(X) :- american(X), neg native_born(X).

born_in(X, us) := american(X).
neg born_in(X, us) := naturalized_citizen(X)."
     :queries ["@@ born_in(jose, us)"
               "@@ neg born_in(jose, us)"
               "whynot(born_in(jose, us))"]}]

   ["Capitalist / Marxist"
    {:program
     "% One cannot be both a capitalist and a Marxist.
% Ping was born in China and owns a restaurant.
% The incompatible predicate makes the two rules
% competitors even though their heads are not
% complements.

capitalist(X) := owns_restaurant(X).
marxist(X) := born_in(X, china).

incompatible(capitalist(X), marxist(X)).

owns_restaurant(ping).
born_in(ping, china)."
     :queries ["@@ capitalist(ping)"
               "@@ marxist(ping)"
               "whynot(capitalist(ping))"
               "contradictions"]}]

   ["Altered Penguin"
    {:program
     "% Penguins that have been genetically altered to
% have large wings and flight muscles. The defeater
% for altered penguins undercuts the rule for penguins,
% but since defeaters don't support their consequents,
% the other rules are neither rebutted nor undercut.

flies(X) := bird(X).
neg flies(X) := penguin(X).
flies(X) :^ altered_penguin(X).
bird(X) :- penguin(X).
penguin(X) :- altered_penguin(X).
altered_penguin(chirpy)."
     :queries ["@@ flies(chirpy)"
               "@ flies(chirpy)"
               "@ neg flies(chirpy)"
               "whynot(flies(chirpy))"]}]

   ["Southern Democrat"
    {:program
     "% Southerners are typically Democrats and typically
% conservative. Democrats are typically not conservative.
% These three rules form a Tweety Triangle where the rule
% for southerners is more specific.
%
% Adding theatrical agents and businessmen creates a
% preemption scenario. Enable preemption to see Taylor
% correctly classified as a Democrat.

democrat(X) := southerner(X).
neg democrat(X) := conservative(X).
conservative(X) := southerner(X).

democrat(X) := theatrical_agent(X).
neg democrat(X) := businessman(X).
businessman(X) := theatrical_agent(X).

southern(taylor).
tv_network_owner(taylor).
theatrical_agent(X) :- tv_network_owner(X)."
     :queries ["@@ democrat(taylor)"
               "@ democrat(taylor)"
               "whynot(democrat(taylor))"]}]

   ["College Student"
    {:program
     "% College students are normally adults, and adults
% are normally employed. But college students are
% normally not employed. Employed persons are typically
% self-supporting; college students typically are not.
% Jane is a college student who is employed.
% Is Jane self-supporting?
%
% Neither rule is more specific than the other,
% so d-Prolog reports 'can't tell'.

adult(X) := college_student(X).
neg employed(X) := college_student(X).
neg self_supporting(X) := college_student(X).
employed(X) := adult(X).
self_supporting(X) := employed(X).
college_student(jane).
employed(jane)."
     :queries ["@@ self_supporting(jane)"
               "@@ employed(jane)"
               "@@ adult(jane)"
               "whynot(self_supporting(jane))"]}]

   ["Yale Shooting Problem"
    {:program
     "% The Yale Shooting Problem (Hanks & McDermott 1987).
% An assassin waits with a loaded pistol. When she
% arrives, she points the gun and pulls the trigger.
%
% The situation calculus represents states with nested
% result terms. A frame axiom (persistence) says facts
% tend to persist. The causal rule says shooting a
% loaded gun at someone causes death.
%
% Defeasible logic handles the frame problem correctly:
% in the scenario where the gun is fired, the victim dies.

true(alive(victim), s).
true(loaded(gun), s).

true(F, result(E,S)) := true(F, S).

true(dead(X), result(shoot_at(gun,X,S), S)) :=
    true(loaded(gun), S),
    true(alive(X), S).

incompatible(true(alive(X),S), true(dead(X),S))."
     :queries ["@ true(dead(victim), result(shoot_at(gun,victim,s), s))"
               "@ true(alive(victim), result(shoot_at(gun,victim,s), s))"
               "@@ true(dead(victim), result(shoot_at(gun,victim,s), s))"
               "@@ true(alive(victim), result(shoot_at(gun,victim,s), s))"]}]

   ["Pharmacovigilance"
    {:program
     "% Pharmacovigilance: Warfarin-Fluconazole Drug Interaction
%
% This example parallels the Yale Shooting Problem but in
% a clinically significant pharmacovigilance scenario.
%
% A patient is on warfarin (a blood thinner) and has a
% therapeutic INR -- safe clotting levels. The patient
% develops a fungal infection and is prescribed fluconazole.
% Fluconazole inhibits the CYP2C9 enzyme that metabolizes
% warfarin, causing dangerously elevated INR and
% hemorrhage risk.
%
% The frame problem parallel:
%   Yale: victim is alive, gun is loaded
%         -> shooting defeats persistence of 'alive'
%   Pharma: patient has therapeutic INR, is on warfarin
%         -> adding fluconazole defeats persistence of
%            'therapeutic INR'
%
% The situation calculus represents clinical states with
% nested result terms. The frame axiom (persistence) says
% clinical conditions tend to persist across interventions.
% The causal rule says adding a CYP2C9 inhibitor while on
% warfarin causes supratherapeutic INR (hemorrhage risk).
%
% Defeasible logic handles this correctly: the more specific
% causal drug interaction rule defeats the general persistence
% of therapeutic INR, just as the shooting rule defeats the
% persistence of being alive in the Yale Shooting Problem.

% Initial situation s: patient on warfarin with safe INR
true(therapeutic_inr(patient), s).
true(on_warfarin(patient), s).

% Frame axiom: clinical conditions tend to persist (defeasible)
true(F, result(E, S)) := true(F, S).

% Causal rule: adding a CYP2C9 inhibitor while on warfarin
% causes supratherapeutic INR (hemorrhage risk)
true(supratherapeutic_inr(X), result(prescribe_cyp2c9_inhibitor(X, S), S)) :=
    true(on_warfarin(X), S),
    true(therapeutic_inr(X), S).

% A patient cannot have both therapeutic and supratherapeutic INR
incompatible(true(therapeutic_inr(X), S), true(supratherapeutic_inr(X), S))."
     :queries ["@ true(supratherapeutic_inr(patient), result(prescribe_cyp2c9_inhibitor(patient, s), s))"
               "@ true(therapeutic_inr(patient), result(prescribe_cyp2c9_inhibitor(patient, s), s))"
               "@@ true(supratherapeutic_inr(patient), result(prescribe_cyp2c9_inhibitor(patient, s), s))"
               "@@ true(therapeutic_inr(patient), result(prescribe_cyp2c9_inhibitor(patient, s), s))"]}]])

(def example-names (mapv first examples))

(defn get-example [name]
  (second (first (filter #(= (first %) name) examples))))
