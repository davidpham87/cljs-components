(ns cljs-components.ui.diff-viewer
  "Thin Reagent adapter for unified and split side-by-side diff viewer."
  (:require [cljs-components.headless.diff :as diff]
            [cljs-components.style.core :as style]))

(defn- marker-char
  [t]
  (case t :add "+" :remove "-" " "))

(defn- render-unified-row
  [slots idx {t :diff/type :diff/keys [old-line new-line text]} show-nums?]
  (let [s-attr {:data-state (name t)}]
    ^{:key idx}
    [:tr (style/slot-attrs slots :row s-attr)
     (when show-nums?
       [:<>
        [:td (style/slot-attrs slots :line-num s-attr) (some-> old-line str)]
        [:td (style/slot-attrs slots :line-num s-attr) (some-> new-line str)]])
     [:td (style/slot-attrs slots :marker s-attr) (marker-char t)]
     [:td (style/slot-attrs slots :code s-attr) text]]))

(defn- render-split-cell
  [slots {t :diff/type :diff/keys [old-line new-line text] :as entry}
   show-nums? side-k]
  (let [ln (if (= :left side-k) old-line new-line)
        s-attr {:data-state (name (or t :empty))}]
    [:<>
     (when show-nums?
       [:td (style/slot-attrs slots :line-num s-attr) (some-> ln str)])
     [:td (style/slot-attrs slots :cell s-attr) (when entry text)]]))

(defn- render-split-row
  [slots idx {:keys [left right]} show-nums?]
  ^{:key idx}
  [:tr (style/slot-attrs slots :row)
   (render-split-cell slots left show-nums? :left)
   (render-split-cell slots right show-nums? :right)])

(defn- render-header
  [slots title {:keys [added removed]}]
  [:div (style/slot-attrs slots :header)
   (when title [:span (style/slot-attrs slots :title) title])
   [:div (style/slot-attrs slots :summary)
    [:span (style/slot-attrs slots :added-badge) (str "+" added)]
    [:span (style/slot-attrs slots :removed-badge) (str "-" removed)]]])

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
  [{d-mode :diff/mode d-old :diff/old d-new :diff/new
    :diff/keys [show-line-numbers? aria-label title] :as props}]
  (let [mode (if (= :split d-mode) :split :unified)
        entries (diff/compute-diff d-old d-new)
        summary (diff/summarize-diff entries)
        show-nums? (not (false? show-line-numbers?))
        slots (style/resolve-slots props :diff-viewer {:mode mode})
        s-attr {:data-state (name mode)}
        aria-lbl (or aria-label title "Diff viewer")]
    [:section (style/slot-attrs slots :root s-attr {:aria-label aria-lbl})
     [render-header slots title summary]
     [render-diff-table slots mode entries show-nums? s-attr]]))
