(ns cljs-components.ui.button
  "Thin Reagent adapters for button, button-info, and help-button."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]))

(def ^:private custom-keys
  [:variant :size :skin :slots :slot-mode :class])

(defn button
  "Renders an accessible button with open skin variant/size support."
  [props & children]
  (let [p (or props {})
        skin-state {:variant (:variant p) :size (:size p)}
        slots (style/resolve-slots p :button skin-state)
        base (merge (apply dissoc p custom-keys) (prim/button-attrs p))
        state-attrs {:data-state (if (:disabled p) "disabled" "idle")}]
    (into [:button (style/slot-attrs slots :root state-attrs base)]
          children)))

(defn button-info
  "Renders a compact informational pill action button."
  [props & children]
  (into [button (merge {:size :xs} props {:variant :info})] children))

(defn help-button
  "Renders a subtle circular help link opening in a new tab."
  [props]
  (let [p (or props {})
        slots (style/resolve-slots p :help-button {})
        attrs (style/slot-attrs slots :root
                                {:data-state "idle"}
                                (prim/help-link-attrs p))]
    [:a attrs [:span {:aria-hidden "true"} "?"]]))
