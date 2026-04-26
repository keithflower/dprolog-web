(ns dprolog-web.render
  (:require [clojure.string :as str]))

(defn render-answer
  "Render the answer classification with appropriate styling."
  [result]
  (let [output (str/trim (or (:output result) ""))
        error (:error result)]
    (cond
      error
      [:span.answer.answer-error "Error: " error]

      ;; Exhaustive query answers
      (str/includes? output "definitely, yes -")
      [:span.answer.answer-contradictory "Contradictory"]

      (str/includes? output "definitely, yes")
      [:span.answer.answer-yes "Definitely Yes"]

      (str/includes? output "definitely, no")
      [:span.answer.answer-no "Definitely No"]

      (str/includes? output "presumably, yes")
      [:span.answer.answer-yes "Presumably Yes"]

      (str/includes? output "presumably, no")
      [:span.answer.answer-no "Presumably No"]

      (str/includes? output "can draw no conclusion")
      [:span.answer.answer-undecided "Undecided"]

      ;; Defeasible query answers
      (= (:type result) :defeasible)
      (if (:success result)
        [:span.answer.answer-yes "Yes (defeasibly derivable)"]
        [:span.answer.answer-no "No (not defeasibly derivable)"])

      ;; whynot
      (= (:type result) :whynot)
      [:span.answer.answer-unknown "Explanation"]

      ;; Dictionary / contradictions / dlisting
      (#{:dictionary :contradictions :dlisting} (:type result))
      [:span.answer {:style {:color "var(--blue)"}}
       (str/capitalize (name (:type result)))]

      ;; Raw query
      (= (:type result) :raw)
      (if (:success result)
        [:span.answer.answer-yes "true"]
        [:span.answer.answer-no "false"])

      :else
      [:span.answer.answer-unknown "?"])))

(defn render-output
  "Render the captured Prolog output text."
  [output]
  (when (and output (not (str/blank? output)))
    [:div.prolog-output output]))

(defn render-syntax-help
  "Render syntax reference for d-Prolog."
  []
  [:div.syntax-help
   [:dl
    [:dt "Rules"]
    [:dd [:code "head :- body."] " — strict rule (ordinary Prolog)"]
    [:dd [:code "head := body."] " — defeasible rule"]
    [:dd [:code "head :^ body."] " — undercutting defeater"]
    [:dd [:code "head."] " — fact"]
    [:dt "Negation"]
    [:dd [:code "neg goal"] " — strong (explicit) negation"]
    [:dt "Queries"]
    [:dd [:code "@ goal"] " — defeasible derivation (yes/no)"]
    [:dd [:code "@@ goal"] " — exhaustive (definitely/presumably yes/no/undecided)"]
    [:dd [:code "whynot(goal)"] " — explain why goal fails"]
    [:dt "Declarations"]
    [:dd [:code "incompatible(a, b)."] " — a and b cannot both hold"]
    [:dd [:code "sup(rule1, rule2)."] " — rule1 is superior to rule2"]
    [:dt "Utilities"]
    [:dd [:code "dictionary"] " — list all predicates"]
    [:dd [:code "contradictions"] " — find contradictory pairs"]
    [:dd [:code "dlisting(pred)"] " — list all rules for a predicate"]]])
