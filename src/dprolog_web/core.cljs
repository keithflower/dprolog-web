(ns dprolog-web.core
  (:require [reagent.core :as r]
            [reagent.dom :as rdom]
            [clojure.string :as str]
            [dprolog-web.prolog :as prolog]
            [dprolog-web.examples :as examples]
            [dprolog-web.render :as render]))

;; ---- State ----

(def current-example (r/atom (first examples/example-names)))
(def program-text (r/atom (:program (examples/get-example @current-example))))
(def query-text (r/atom ""))
(def load-status (r/atom nil))        ; nil | :loaded | :error
(def load-error-msg (r/atom nil))
(def query-result (r/atom nil))
(def explanation-text (r/atom nil))
(def preemption-on? (r/atom false))
(def show-syntax? (r/atom false))
(def editor-width (r/atom nil))         ; nil = CSS default (50%)
(def dragging? (r/atom false))

;; ---- Actions ----

(defn load-example! [name]
  (let [ex (examples/get-example name)]
    (reset! current-example name)
    (reset! program-text (:program ex))
    (reset! query-text "")
    (reset! query-result nil)
    (reset! explanation-text nil)
    (reset! load-status nil)
    (reset! load-error-msg nil)))

(defn do-load-program!
  "Load program into Prolog. Calls callback with true/false when done."
  ([] (do-load-program! nil))
  ([callback]
   (reset! load-status :loading)
   (-> (prolog/load-user-program! @program-text)
       (.then (fn [result]
                (if (:success result)
                  (do (reset! load-status :loaded)
                      (reset! load-error-msg nil)
                      (when callback (callback true)))
                  (do (reset! load-status :error)
                      (reset! load-error-msg (:error result))
                      (when callback (callback false)))))))))

(defn run-query-now!
  "Actually execute the query (called after program is loaded)."
  [q]
  (let [result (prolog/dispatch-query q)]
    (reset! query-result result)
    ;; For defeasible queries that fail, auto-run whynot
    (when (and (= (:type result) :defeasible)
               (not (:success result))
               (not (:error result)))
      (let [goal (subs (str/trim q) 2)
            why (prolog/run-whynot goal)]
        (reset! explanation-text (:output why))))
    ;; For other types, the output IS the explanation
    (when (#{:whynot :dictionary :contradictions :dlisting} (:type result))
      (reset! explanation-text (:output result)))
    ;; For exhaustive queries, show output as explanation too
    (when (= (:type result) :exhaustive)
      (reset! explanation-text (:output result)))))

(defn do-query! [q]
  (when (and (not (str/blank? q))
             @prolog/engine-ready?)
    (if (not= @load-status :loaded)
      ;; Need to load first, then query
      (do-load-program! (fn [ok?] (when ok? (run-query-now! q))))
      ;; Already loaded, query immediately
      (run-query-now! q))))

(defn do-toggle-preemption! []
  (let [result (prolog/toggle-preemption!)]
    (swap! preemption-on? not)
    (reset! explanation-text (:output result))))

;; ---- Components ----

(defn editor-panel []
  [:div.panel.editor {:style (when @editor-width
                               {:width (str @editor-width "px")})}
   [:div.panel-header
    [:h3 "d-Prolog Program"]
    [:div {:style {:display "flex" :gap "6px" :align-items "center"}}
     (when @prolog/engine-ready?
       [:span.status.status-ready "Engine Ready"])
     (when @prolog/engine-error
       [:span.status.status-error "Error"])
     (when (and (not @prolog/engine-ready?) (not @prolog/engine-error))
       [:span.status.status-loading "Loading..."])
     [:select {:value @current-example
               :on-change #(load-example! (.. % -target -value))}
      (for [name examples/example-names]
        ^{:key name}
        [:option {:value name} name])]]]
   [:textarea {:value @program-text
               :on-change #(do (reset! program-text (.. % -target -value))
                               (reset! load-status nil))
               :placeholder "Enter d-Prolog program here..."}]
   [:div.query-bar
    [:button.btn {:on-click do-load-program!
                  :disabled (not @prolog/engine-ready?)}
     "Load"]
    [:input {:value @query-text
             :on-change #(reset! query-text (.. % -target -value))
             :on-key-down #(when (= (.-key %) "Enter")
                             (do-query! @query-text))
             :placeholder "@ flies(tweety)  or  @@ flies(tweety)  or  whynot(...)"}]
    [:button.btn.btn-primary {:on-click #(do-query! @query-text)
                              :disabled (not @prolog/engine-ready?)}
     "Run"]]
   (when-let [ex (examples/get-example @current-example)]
     [:div.suggestions
      (for [q (:queries ex)]
        ^{:key q}
        [:span.suggestion {:on-click #(do (reset! query-text q)
                                          (do-query! q))}
         q])])
   [:div.toggle-row
    [:label
     [:input {:type "checkbox"
              :checked @preemption-on?
              :on-change #(do-toggle-preemption!)}]
     "Preemption"]
    [:label
     [:input {:type "checkbox"
              :checked @show-syntax?
              :on-change #(swap! show-syntax? not)}]
     "Syntax Help"]]
   (when @load-error-msg
     [:div {:style {:color "var(--red)" :margin-top "6px" :font-size "12px"}}
      @load-error-msg])])

(defn results-panel []
  [:div.panel.results
   [:div.panel-header
    [:h3 "Results"]]
   (if @query-result
     [:div
      [render/render-answer @query-result]
      (when (:error @query-result)
        [:div {:style {:color "var(--red)" :margin-top "8px" :font-size "12px"}}
         (:error @query-result)])
      (when (and (= (:type @query-result) :exhaustive)
                 (:output @query-result)
                 (not (str/blank? (:output @query-result))))
        [:div.result-detail {:style {:margin-top "8px"}}
         (:output @query-result)])]
     [:div {:style {:color "var(--overlay0)"}}
      "Run a query to see results."])])

(defn explanation-panel []
  [:div.panel.explanation
   [:div.panel-header
    [:h3 (if @show-syntax? "Syntax Reference" "Explanation")]]
   (if @show-syntax?
     [render/render-syntax-help]
     (if (and @explanation-text (not (str/blank? @explanation-text)))
       [render/render-output @explanation-text]
       [:div {:style {:color "var(--overlay0)"}}
        "Explanations will appear here when queries are run."
        [:br]
        "Try 'whynot(goal)' to see why a goal fails."]))])

;; ---- Resizable divider ----

(defn on-drag-move [e]
  (when @dragging?
    (.preventDefault e)
    (let [x (.-clientX e)
          container (js/document.getElementById "app")
          container-left (.-left (.getBoundingClientRect container))
          new-width (- x container-left 2)] ; account for padding
      (when (and (> new-width 250) (< new-width (- (.-innerWidth js/window) 200)))
        (reset! editor-width new-width)))))

(defn on-drag-end [_e]
  (reset! dragging? false)
  (js/document.removeEventListener "mousemove" on-drag-move)
  (js/document.removeEventListener "mouseup" on-drag-end)
  (set! (.. js/document -body -style -cursor) "")
  (set! (.. js/document -body -style -userSelect) ""))

(defn on-drag-start [e]
  (.preventDefault e)
  (reset! dragging? true)
  (set! (.. js/document -body -style -cursor) "col-resize")
  (set! (.. js/document -body -style -userSelect) "none")
  (js/document.addEventListener "mousemove" on-drag-move)
  (js/document.addEventListener "mouseup" on-drag-end))

(defn drag-handle []
  [:div {:class (str "drag-handle" (when @dragging? " dragging"))
         :on-mouse-down on-drag-start}])

(defn app []
  [:div#app
   [editor-panel]
   [drag-handle]
   [:div.right-column
    [results-panel]
    [explanation-panel]]])

;; ---- Mount ----

(defn mount-root []
  (rdom/render [app] (js/document.getElementById "app")))

(defn init []
  (mount-root)
  (prolog/init-swipl!))

(defn reload []
  (mount-root))
