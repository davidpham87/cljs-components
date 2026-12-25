(ns cljs-components.rf.fx
  "Shared Re-frame effect handlers and state-path helpers."
  (:require [cljs-components.util.dom :as dom]))

(defn invoke-callback!
  "Invokes :callback with :value when :callback is a function."
  [{:keys [callback value]}]
  (when (fn? callback)
    (callback value)))

(defn focus-input!
  "Focuses the DOM element with dom-id via util.dom/focus-by-id!."
  [dom-id]
  (dom/focus-by-id! dom-id))

(defn prevent-default!
  "Calls .preventDefault on dom-evt when present."
  [dom-evt]
  (when (and dom-evt (fn? (.-preventDefault dom-evt)))
    (.preventDefault dom-evt)))

(defn instance-path
  "Returns the isolated app-db path for a component instance."
  [component-kw id]
  [:cljs-components/state component-kw id])
