(ns cljs-components.ui.diff-viewer
  "Thin Reagent adapter for unified and split side-by-side diff viewer."
  (:require [cljs-components.headless.diff :as diff]
            [cljs-components.style.core :as style]))

(defn- marker-char
  [t]
  (case t :add "+" :remove "-" " "))

(defn- render-unified-row
  [slots idx entry show-nums?]
  (let [t (:diff/type entry)
        s-attr {:data-state (name t)}]
    ^{:key idx}
    [:tr (style/slot-attrs slots :row s-attr)
     (when show-nums?
       [:<>
        [:td (style/slot-attrs slots :line-num s-attr)
         (some-> (:diff/old-line entry) str)]
        [:td (style/slot-attrs slots :line-num s-attr)
         (some-> (:diff/new-line entry) str)]])
     [:td (style/slot-attrs slots :marker s-attr) (marker-char t)]
     [:td (style/slot-attrs slots :code s-attr) (:diff/text entry)]]))

(defn- render-split-cell
  [slots entry show-nums? side-k]
  (let [t (or (:diff/type entry) :empty)
        ln (if (= :left side-k) (:diff/old-line entry) (:diff/new-line entry))
        s-attr {:data-state (name t)}]
    [:<>
     (when show-nums?
       [:td (style/slot-attrs slots :line-num s-attr) (some-> ln str)])
     [:td (style/slot-attrs slots :cell s-attr)
      (when entry (:diff/text entry))]]))

(defn- render-split-row
  [slots idx {:keys [left right]} show-nums?]
  ^{:key idx}
  [:tr (style/slot-attrs slots :row)
   (render-split-cell slots left show-nums? :left)
   (render-split-cell slots right show-nums? :right)])

(defn- render-header
  [slots title summary]
  [:div (style/slot-attrs slots :header)
   (when title [:span (style/slot-attrs slots :title) title])
   [:div (style/slot-attrs slots :summary)
    [:span (style/slot-attrs slots :added-badge)
     (str "+" (:added summary))]
    [:span (style/slot-attrs slots :removed-badge)
     (str "-" (:removed summary))]]])

(defn- render-diff-table
  [slots mode entries show-nums? s-attr]
  [:div (style/slot-attrs slots :body s-attr)
   [:table (style/slot-attrs slots :table s-attr)
    [:tbody
     (if (= :split mode)
       (doall (map-indexed #(render-split-row slots %1 %2 show-nums?)
                           (diff/split-rows entries)))
       (doall (map-indexed #(render-unified-row slots %1 %2 show-nums?)
                           entries)))]]])

(defn diff-viewer
  "Renders an accessible unified or side-by-side line diff."
  [props]
  (let [mode (if (= :split (:diff/mode props)) :split :unified)
        entries (diff/compute-diff (:diff/old props) (:diff/new props))
        summary (diff/summarize-diff entries)
        show-nums? (not (false? (:diff/show-line-numbers? props)))
        slots (style/resolve-slots props :diff-viewer {:mode mode})
        s-attr {:data-state (name mode)}
        aria-lbl (or (:diff/aria-label props) (:diff/title props)
                     "Diff viewer")]
    [:section (style/slot-attrs slots :root s-attr {:aria-label aria-lbl})
     [render-header slots (:diff/title props) summary]
     [render-diff-table slots mode entries show-nums? s-attr]]))
