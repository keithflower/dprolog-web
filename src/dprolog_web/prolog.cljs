(ns dprolog-web.prolog
  (:require [reagent.core :as r]
            [clojure.string :as str]))

;; ---- State ----

(def swipl-module (atom nil))
(def prolog-obj (atom nil))
(def output-buffer (atom []))
(def engine-ready? (r/atom false))
(def engine-error (r/atom nil))

;; ---- Output capture ----

(defn clear-output! []
  (reset! output-buffer []))

(defn captured-output []
  (str/join "\n" @output-buffer))

(defn with-captured-output
  "Execute f synchronously, return [result captured-text]."
  [f]
  (clear-output!)
  (let [result (f)]
    [result (captured-output)]))

;; ---- Initialization ----

(declare load-engine!)

(defn init-swipl!
  "Initialize swipl-wasm. Returns a promise that resolves when the
   engine is loaded and ready."
  []
  (js/console.log "init-swipl! called")
  (if-not js/SWIPL
    (do (reset! engine-error "SWIPL not found. Check that swipl-web.js is loaded.")
        (js/Promise.reject (js/Error. "SWIPL not found")))
    (let [opts #js {:arguments #js ["-q"]
                    :locateFile (fn [path]
                                  (js/console.log "locateFile:" path)
                                  (str "/swipl/" path))
                    :print (fn [line]
                             (swap! output-buffer conj line))
                    :printErr (fn [line]
                                (js/console.warn "Prolog stderr:" line))}]
      (-> (.call js/SWIPL nil opts)
          (.then (fn [^js module]
                   (js/console.log "SWIPL module loaded, prolog obj:" (.-prolog module))
                   (reset! swipl-module module)
                   (reset! prolog-obj (.-prolog module))
                   (load-engine!)))
          (.catch (fn [err]
                    (reset! engine-error (str "Failed to initialize SWI-Prolog: " err))
                    (js/console.error "swipl-wasm init error:" err)))))))

(defn load-engine!
  "Load the d-Prolog engine files into SWI-Prolog."
  []
  (let [^js prolog @prolog-obj]
    (js/console.log "load-engine! starting, prolog obj:" prolog)
    (-> (js/fetch "/prolog/dprolog_swi.pl")
        (.then (fn [^js resp]
                 (js/console.log "Fetched dprolog_swi.pl, status:" (.-status resp))
                 (.text resp)))
        (.then (fn [src]
                 (js/console.log "Loading dprolog_swi.pl into Prolog..." (count src) "chars")
                 (.load_string prolog src "dprolog")))
        (.then (fn [_]
                 (js/console.log "dprolog_swi.pl loaded OK")
                 (js/fetch "/prolog/dputils_swi.pl")))
        (.then (fn [^js resp]
                 (js/console.log "Fetched dputils_swi.pl, status:" (.-status resp))
                 (.text resp)))
        (.then (fn [src]
                 (js/console.log "Loading dputils_swi.pl into Prolog..." (count src) "chars")
                 (.load_string prolog src "dputils")))
        (.then (fn [_]
                 (js/console.log "d-Prolog engine fully loaded!")
                 (reset! engine-ready? true)))
        (.catch (fn [err]
                  (reset! engine-error (str "Failed to load d-Prolog engine: " err))
                  (js/console.error "Engine load error:" err))))))

;; ---- User program loading ----

(defn load-user-program!
  "Clear the current knowledge base and load the user's program text.
   Returns a Promise that resolves to {:success bool :error string}."
  [program-text]
  (let [^js prolog @prolog-obj]
    (-> (js/Promise.resolve nil)
        (.then (fn [_]
                 (.call prolog "clear_user_program")
                 (.load_string prolog program-text "user_program")))
        (.then (fn [_]
                 (.call prolog "rebuild_dictionary")
                 {:success true}))
        (.catch (fn [err]
                  {:success false
                   :error (str err)})))))

;; ---- Query execution ----

(defn run-defeasible-query
  "Run '@ Goal' and return {:success bool :output string}."
  [goal-text]
  (let [^js prolog @prolog-obj
        query-str (str "@ " goal-text ".")]
    (try
      (let [[^js result output] (with-captured-output
                                  #(let [^js q (.query prolog query-str)]
                                     (.once q)))]
        {:success (and result (.-success result))
         :output output
         :type :defeasible})
      (catch :default e
        {:success false
         :output ""
         :error (str e)
         :type :defeasible}))))

(defn run-exhaustive-query
  "Run '@@ Goal' and capture the textual answer."
  [goal-text]
  (let [^js prolog @prolog-obj
        query-str (str "@@ " goal-text ".")]
    (try
      (let [[_result output] (with-captured-output
                               #(let [^js q (.query prolog query-str)]
                                  (.once q)))]
        {:output output
         :type :exhaustive})
      (catch :default e
        {:output ""
         :error (str e)
         :type :exhaustive}))))

(defn run-whynot
  "Run 'whynot(Goal)' and capture the explanation."
  [goal-text]
  (let [^js prolog @prolog-obj
        query-str (str "whynot(" goal-text ").")]
    (try
      (let [[_result output] (with-captured-output
                               #(.once ^js (.query prolog query-str)))]
        {:output output
         :type :whynot})
      (catch :default e
        {:output ""
         :error (str e)
         :type :whynot}))))

(defn run-dictionary
  "Run 'dictionary' and capture the output."
  []
  (let [^js prolog @prolog-obj]
    (try
      (let [[_ output] (with-captured-output
                         #(.call prolog "dictionary"))]
        {:output output
         :type :dictionary})
      (catch :default e
        {:output ""
         :error (str e)
         :type :dictionary}))))

(defn run-contradictions
  "Run 'contradictions' and capture the output."
  []
  (let [^js prolog @prolog-obj]
    (try
      (let [[_ output] (with-captured-output
                         #(.call prolog "contradictions"))]
        {:output output
         :type :contradictions})
      (catch :default e
        {:output ""
         :error (str e)
         :type :contradictions}))))

(defn run-dlisting
  "Run 'dlisting(Pred)' and capture the output."
  [predicate]
  (let [^js prolog @prolog-obj
        query-str (str "dlisting(" predicate ").")]
    (try
      (let [[_ output] (with-captured-output
                         #(.once ^js (.query prolog query-str)))]
        {:output output
         :type :dlisting})
      (catch :default e
        {:output ""
         :error (str e)
         :type :dlisting}))))

(defn toggle-preemption!
  "Toggle preemption and return the status message."
  []
  (let [^js prolog @prolog-obj]
    (try
      (let [[_ output] (with-captured-output
                         #(.call prolog "preempt"))]
        {:output output})
      (catch :default e
        {:output ""
         :error (str e)}))))

(defn run-raw-query
  "Run an arbitrary Prolog query string."
  [query-str]
  (let [^js prolog @prolog-obj
        q (if (str/ends-with? query-str ".")
            query-str
            (str query-str "."))]
    (try
      (let [[^js result output] (with-captured-output
                                  #(.once ^js (.query prolog q)))]
        {:success (and result (.-success result))
         :output output
         :type :raw})
      (catch :default e
        {:success false
         :output ""
         :error (str e)
         :type :raw}))))

;; ---- Query dispatch ----

(defn dispatch-query
  "Parse the query text and dispatch to the appropriate handler."
  [query-text]
  (let [q (str/trim query-text)]
    (cond
      (str/starts-with? q "@@ ")
      (run-exhaustive-query (subs q 3))

      (str/starts-with? q "@ ")
      (run-defeasible-query (subs q 2))

      (str/starts-with? q "whynot(")
      (let [goal (subs q 7 (dec (count q)))]
        (run-whynot goal))

      (= q "dictionary")
      (run-dictionary)

      (= q "contradictions")
      (run-contradictions)

      (str/starts-with? q "dlisting(")
      (let [pred (subs q 9 (dec (count q)))]
        (run-dlisting pred))

      :else
      (run-raw-query q))))
