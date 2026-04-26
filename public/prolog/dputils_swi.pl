% DPUTILS_SWI.PL
%
% Utilities for d-Prolog.
% Patched for SWI-Prolog (WASM) compatibility.
%
% Originally from the book
% PROLOG PROGRAMMING IN DEPTH
% by Michael A. Covington, Donald Nute, and Andre Vellino
% (Prentice Hall, 1997).
% Copyright 1997 Prentice-Hall, Inc.
% For educational use only

:- op(1100,fx,@@).

:- dynamic have_seen_predicate_before/2.
:- dynamic dPrologDictionary/2.
:- dynamic contradictory_pair/2.

%
% @@(+Goal)
%   Tests to see if Goal is strictly or defeasibly
%   derivable from the d-Prolog knowledge base. Goal
%   may not contain an uninstantiated variable.
%

@@ Goal :-
        Goal =.. [_|ArgumentList],
        member(Argument,ArgumentList),
        var(Argument),
        write('Improper argument for @@.'), nl,
        write('Argument contains an uninstantiated variable.'),
        nl,
        !,
        fail.

@@ Goal :-
        strict_der(root,Goal),
        contrary(Goal,Contrary),
        Contrary,
        !,
        write('definitely, yes -'), nl,
        write('and definitely, no - contradictory.'), nl.

@@ Goal :-
        strict_der(root,Goal),
        !,
        write('definitely, yes.'), nl.

@@ Goal :-
        contrary(Goal,Contrary),
        Contrary,
        !,
        write('definitely, no.'), nl.

@@ Goal :-
        def_der(root,Goal),
        !,
        write('presumably, yes.'), nl.

@@ Goal :-
        contrary(Goal,Contrary),
        def_der(root,Contrary),
        !,
        write('presumably, no.'), nl.

@@ _ :-
        write('can draw no conclusion.'), nl.

%
% dlisting(+Predicate)
%   Lists all ordinary Prolog clauses, defeasible rules, and
%   defeaters in memory which have heads of the form
%   Predicate(...Arguments...) or of the form
%   neg Predicate(...Arguments...).
%

dlisting(Predicate) :-
        listing(Predicate),
        fail.

dlisting(Predicate) :-
        clause(neg Head,Body),
        functor(Head,Predicate,_),
        pprint(neg Head,' :-',Body),
        fail.

dlisting(Predicate) :-
        (Head := Body),
        dfunctor(Head,Predicate,_),
        pprint(Head,' :=',Body),
        fail.

dlisting(Predicate) :-
        (Head :^ Body),
        dfunctor(Head,Predicate,_),
        pprint(Head,' :^',Body),
        fail.

dlisting(Predicate) :-
        clause(incompatible(Clause1,Clause2),Body),
        dfunctor(Clause1,Predicate,_),
        pprint(incompatible(Clause1,Clause2),' :-',Body),
        fail.

dlisting(Predicate) :-
        clause(incompatible(Clause1,Clause2),Body),
        dfunctor(Clause2,Predicate,_),
        pprint(incompatible(Clause1,Clause2),' :-',Body),
        fail.

dlisting(Predicate) :-
        clause(sup(Clause1,Clause2),Body),
        rule_functor(Clause1,Predicate,_),
        pprint(sup(Clause1,Clause2),' :-',Body),
        fail.

dlisting(Predicate) :-
        clause(sup(Clause1,Clause2),Body),
        rule_functor(Clause2,Predicate,_),
        pprint(sup(Clause1,Clause2),' :-',Body),
        fail.

dlisting(_).

%
% dlist
%   dlists all predicates in the d-Prolog dictionary.
%

dlist :-
        dPrologDictionary(Predicate,_),
        dlisting(Predicate),
        fail.

dlist.

%
% dfunctor(+Clause,-Predicate,-Arity)
%   Returns the d-Prolog Predicate of Clause
%   together with its Arity.
%

dfunctor(neg Clause,Predicate,Arity) :-
        functor(Clause,Predicate,Arity),
        !.

dfunctor(Clause,Predicate,Arity):-
        functor(Clause,Predicate,Arity).

%
% rule_functor(+Rule,-Predicate,-Arity)
%   Returns the d-Prolog Predicate of the head of
%   the Rule together with its Arity.
%

rule_functor((Head :- _),Predicate,Arity) :-
        dfunctor(Head,Predicate,Arity),
        !.

rule_functor((Head := _),Predicate,Arity) :-
        dfunctor(Head,Predicate,Arity),
        !.

rule_functor((Head :^ _),Predicate,Arity) :-
        dfunctor(Head,Predicate,Arity),
        !.

%
% pprint(+Head,+Operator,+Body)
%   A formatting routine for printing ordinary Prolog clauses,
%   defeasible rules, and defeaters.
%

pprint(Head,' :-',true) :-
        !,
        write(Head), write('.'), nl.

pprint(Head,Operator,Clause) :-
        write(Head), write(Operator), nl,
        pprint(Clause).

pprint((First,Rest)) :-
        !,
        write('    '), write(First), write(','), nl,
        pprint(Rest).

pprint(Clause) :-
        write('    '), write(Clause), write('.'), nl.

%
% rescind(+Predicate/+Arity)
%   Removes all ordinary Prolog clauses, defeasible rules,
%   or defeaters whose heads are of the form
%   Predicate(...Arguments...) or of the form
%   neg Predicates(...Argument...).
%

rescind(Predicate/Arity) :-
        functor(Clause,Predicate,Arity),
        retractall(Clause),
        retractall(neg Clause),
        retractall((Clause := _)),
        retractall((neg Clause := _)),
        retractall((Clause :^ _)),
        retractall((neg Clause :^ _)),
        retractall(incompatible(Clause,_)),
        retractall(incompatible(_,Clause)),
        retractall(incompatible(neg Clause,_)),
        retractall(incompatible(_,neg Clause)),
        retractall(sup((Clause := _),_)),
        retractall(sup(_,(Clause := _))),
        retractall(sup((neg Clause := _),_)),
        retractall(sup(_,(neg Clause := _))),
        retractall(sup((Clause :^ _),_)),
        retractall(sup(_,(Clause :^ _))),
        retractall(sup((neg Clause :^ _),_)),
        retractall(sup(_,(neg Clause :^ _))),
        retractall(dPrologDictionary(Predicate,Arity)).

%
% rescindall
%   Removes from memory the entire d-Prolog knowledge base,
%   provided it was loaded into memory using reload or
%   rebuild_dictionary.
%

rescindall :-
        dPrologDictionary(Predicate,Arity),
        rescind(Predicate/Arity),
        fail.

rescindall.

%
% dfunctor helpers for dictionary management
%

remember_predicate((:- _)) :- !.

remember_predicate(end_of_term) :- !.

remember_predicate(Rule) :-
        rule_functor(Rule,Predicate,Arity),
        add_to_dictionary(Predicate,Arity),
        !.

remember_predicate(sup(Rule1,Rule2)) :-
        rule_functor(Rule1,Predicate1,Arity1),
        add_to_dictionary(Predicate1,Arity1),
        rule_functor(Rule2,Predicate2,Arity2),
        add_to_dictionary(Predicate2,Arity2),
        !.

remember_predicate(incompatible(Goal1,Goal2)) :-
        dfunctor(Goal1,Predicate1,Arity1),
        add_to_dictionary(Predicate1,Arity1),
        dfunctor(Goal2,Predicate2,Arity2),
        add_to_dictionary(Predicate2,Arity2),
        !.

remember_predicate(Goal) :-
        dfunctor(Goal,Predicate,Arity),
        add_to_dictionary(Predicate,Arity).

%
% add_to_dictionary(+Predicate,+Arity)
%   Adds a clause to dPrologDictionary/2 for
%   Predicate and Arity if one is not already
%   present.
%

add_to_dictionary(Predicate,Arity) :-
        \+ dPrologDictionary(Predicate,Arity),
        assert(dPrologDictionary(Predicate,Arity)),
        !.

add_to_dictionary(_,_).

%
% rebuild_dictionary
%   Scans all dynamic d-Prolog predicates and rebuilds
%   the dPrologDictionary. Used after loading user programs
%   via load_string in the WASM environment.
%

rebuild_dictionary :-
        retractall(dPrologDictionary(_,_)),
        rebuild_dict_defeasible,
        rebuild_dict_defeaters,
        rebuild_dict_negated,
        rebuild_dict_incompatible,
        rebuild_dict_sup,
        rebuild_dict_facts.

rebuild_dict_defeasible :-
        forall(
            (Head := _Body),
            (dfunctor(Head, P, A), add_to_dictionary(P, A))
        ).

rebuild_dict_defeaters :-
        forall(
            (Head :^ _Body),
            (dfunctor(Head, P, A), add_to_dictionary(P, A))
        ).

rebuild_dict_negated :-
        forall(
            (clause(neg Head, _), \+ predicate_property(neg Head, built_in)),
            (functor(Head, P, A), add_to_dictionary(P, A))
        ).

rebuild_dict_incompatible :-
        forall(
            incompatible(G1, G2),
            (dfunctor(G1, P1, A1), add_to_dictionary(P1, A1),
             dfunctor(G2, P2, A2), add_to_dictionary(P2, A2))
        ).

rebuild_dict_sup :-
        forall(
            sup(R1, R2),
            (ignore((rule_functor(R1, P1, A1), add_to_dictionary(P1, A1))),
             ignore((rule_functor(R2, P2, A2), add_to_dictionary(P2, A2))))
        ).

rebuild_dict_facts :-
        forall(
            (dPrologDictionary(_, _) -> true ; true),
            true
        ).

%
% clear_user_program
%   Clears all user-asserted clauses from the knowledge base.
%

clear_user_program :-
        rescindall,
        retractall(contradictory_pair(_,_)).

%
% dictionary
%   Prints a list of all predicates and their arities that
%   occur in a d-Prolog knowledge base.
%

dictionary :-
        dPrologDictionary(Predicate,Arity),
        write(Predicate),
        write('/'),
        write(Arity),
        nl,
        fail.

dictionary.

%
% contradictions
%   Finds all contradictory goals for the d-Prolog knowledge
%   base that succeed, displays them, and stores them as
%   clauses for the predicate contradictory_pair/2.
%

contradictions :-
        retractall(contradictory_pair(_,_)),
        fail.

contradictions :-
        dPrologDictionary(Predicate,Arity),
        functor(Clause1,Predicate,Arity),
        clause(Clause1,_),
        contrary(Clause1,Clause2),
        contradictions_aux(Clause1,Clause2),
        assert(contradictory_pair(Clause1,Clause2)),
        write(Clause1), write(' - '), write(Clause2), nl,
        fail.

contradictions.

contradictions_aux(X,Y) :-
        \+ contradictory_pair(X,Y),
        \+ contradictory_pair(Y,X),
        X,
        Y,
        !.

%
% whynot(+Goal)
%   Explains why Goal is not defeasibly derivable.
%

whynot(Goal) :-
        Goal, nl,
        write('Why not indeed!'), nl,
        write(Goal),
        write(' is strictly derivable!'), nl.

whynot(Goal) :-
        (@ Goal), nl,
        write('Why not indeed!'), nl,
        write(Goal),
        write(' is defeasibly derivable!'), nl.

whynot(Goal) :-
        \+ initial_evidence(Goal), nl,
        write('There are no rules in the database for '), nl,
        write(Goal), nl,
        write('whose antecedent is defeasibly derivable.'), nl,
        fail.

whynot(Goal) :-
        setof(pair(Rule,Defeater),
              obstruct(Goal,Rule,Defeater),
              List),
        say_why_not(List).

obstruct(Goal,(Goal :- Body),Opposite) :-
        clause(Goal,Body),
        (@ Body),
        contrary(Goal,Opposite),
        Opposite.

obstruct(Goal,(Goal :- Body),Opposite) :-
        clause(Goal,Body),
        (@ Body),
        contrary(Goal,Opposite),
        \+ Opposite,
        clause(Opposite,Tail),
        (@ Tail).

obstruct(Goal,(Goal := Body),Opposite) :-
        def_rule(root,(Goal := Body)),
        (@ Body),
        contrary(Goal,Opposite),
        Opposite.

obstruct(Goal,(Goal := Body),(Opposite :- Tail)) :-
        def_rule(root,(Goal := Body)),
        (@ Body),
        contrary(Goal,Opposite),
        clause(Opposite,Tail),
        \+ Opposite,
        (@ Tail).

obstruct(Goal,(Goal := Body),(Opposite := Tail)) :-
        def_rule(root,(Goal := Body)),
        (@ Body),
        contrary(Goal,Opposite),
        def_rule(root,(Opposite := Tail)),
        (@ Tail),
        \+ sup_rule((Goal := Body),(Opposite := Tail)).

obstruct(Goal,(Goal := Body),(Opposite :^ Tail)) :-
        def_rule(root,(Goal := Body)),
        (@ Body),
        contrary(Goal,Opposite),
        (Opposite :^ Tail),
        (@ Tail),
        \+ sup_rule((Goal := Body),(Opposite :^ Tail)).

%
% say_why_not(+List)
%   displays a list of rules and defeaters for a failed
%   goal.
%

say_why_not([]).

say_why_not([pair((Goal :- Body),(Opposite :- Tail))|Rest]) :-
        !,
        write('The antecedent of the strict rule'), nl, nl,
        pprint(Goal,' := ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but the condition of the strict rule'), nl, nl,
        pprint(Opposite,' :- ',Tail), nl,
        write('is also defeasibly derivable.'), nl, nl,
        say_why_not(Rest).

say_why_not([pair((Goal :- Body),Opposite)|Rest]) :-
        !,
        write('The antecedent of the strict rule'), nl, nl,
        pprint(Goal,' :- ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but'), nl, nl,
        pprint(Opposite), nl,
        write('is also strictly derivable.'), nl, nl,
        say_why_not(Rest).

say_why_not([pair((Goal := Body),(Opposite :- Tail))|Rest]) :-
        !,
        write('The antecedent of the defeasible rule'), nl, nl,
        pprint(Goal,' := ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but the condition of the strict rule'), nl, nl,
        pprint(Opposite,' :- ',Tail), nl,
        write('is also defeasibly derivable.'), nl, nl,
        say_why_not(Rest).

say_why_not([pair((Goal := Body),(Opposite := Tail))|Rest]) :-
        !,
        write('The antecedent of the defeasible rule'), nl, nl,
        pprint(Goal,' := ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but the condition of the defeasible rule'), nl, nl,
        pprint(Opposite,' := ',Tail), nl,
        write('is also defeasibly derivable.'), nl, nl,
        say_why_not(Rest).

say_why_not([pair((Goal := Body),(Opposite :^ Tail))|Rest]) :-
        !,
        write('The antecedent of the defeasible rule'), nl, nl,
        pprint(Goal,' := ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but the condition of the defeater'), nl, nl,
        pprint(Opposite,' :^ ',Tail), nl,
        write('is also defeasibly derivable.'), nl, nl,
        say_why_not(Rest).

say_why_not([pair((Goal := Body),Opposite)|Rest]) :-
        !,
        write('The antecedent of the defeasible rule'), nl, nl,
        pprint(Goal,' := ',Body), nl,
        write('is defeasibly derivable;'), nl,
        write('but'), nl, nl,
        pprint(Opposite), nl,
        write('is strictly derivable.'), nl, nl,
        say_why_not(Rest).

% pause is a no-op in WASM (no interactive I/O)
pause :- true.

%
% initial_evidence(+Goal)
%   Succeeds if there is a rule supporting Goal that
%   is satisfied, i.e., whose body is at least
%   defeasibly derivable.
%

initial_evidence(Goal) :-
        clause(Goal,Body),
        (@ Body).

initial_evidence(Goal) :-
        def_rule(root,(Goal := Body)),
        (@ Body).

%
% load_user_terms(+TermList)
%   Asserts a list of terms into the knowledge base
%   and rebuilds the dictionary. Used by the web UI
%   to load user programs.
%

load_user_terms([]) :- rebuild_dictionary.

load_user_terms([Term|Rest]) :-
        assertz(Term),
        load_user_terms(Rest).
