(ns cljs-components.ui.button
  "Thin Reagent adapters for button, icon-button, copy-button, help-button."
  (:require [cljs-components.headless.primitives :as prim]
            [cljs-components.style.core :as style]
            [clojure.string :as str]
            [reagent.core :as r]))

(def ^:private custom-keys
  [:variant :size :loading? :skin :slots :slot-mode :class])

(def ^:private copy-keys
  [:text :copy/text :label :copied-label :error-label :reset-ms
   :on-copy :on-error :variant :size :loading? :skin :slots :slot-mode :class])

(defn- button-state
  [p]
  (cond (:loading? p) "loading" (:disabled p) "disabled" :else "idle"))

(defn button
  "Renders an accessible button with open skin variant/size/loading support."
  [props & children]
  (let [p (or props {})
        slots (style/resolve-slots p :button {:variant (:variant p)
                                              :size (:size p)
                                              :loading? (:loading? p)})
        base (merge (apply dissoc p custom-keys) (prim/button-attrs p))
        s-attrs {:data-state (button-state p)}]
    (into [:button (style/slot-attrs slots :root s-attrs base)] children)))

(defn button-info
  "Renders a compact informational pill action button."
  [props & children]
  (into [button (merge {:size :xs} props {:variant :info})] children))

(defn icon-button
  "Renders an accessible icon-only button; warns when :aria-label is missing."
  [props & children]
  (let [p (or props {})
        lbl (:aria-label p)
        slots (style/resolve-slots p :icon-button {:variant (:variant p)
                                                   :size (:size p)})
        base (merge (apply dissoc p custom-keys) (prim/icon-button-attrs p))]
    (when (and (exists? js/console) (str/blank? (str lbl)))
      (.warn js/console "icon-button requires a non-blank :aria-label"))
    (into [:button (style/slot-attrs slots :root
                                     {:data-state (button-state p)} base)]
          children)))

(defn help-button
  "Renders a circular help link opening in a new tab; supports :disabled."
  [props]
  (let [p (or props {})
        dis? (boolean (:disabled p))
        slots (style/resolve-slots p :help-button {:disabled? dis?})
        s-attrs {:data-state (if dis? "disabled" "idle")}
        attrs (style/slot-attrs slots :root s-attrs (prim/help-link-attrs p))]
    [:a attrs [:span {:aria-hidden "true"} "?"]]))

(defn- schedule-reset!
  [status-atom timer-atom reset-ms]
  (when-let [prev @timer-atom] (js/clearTimeout prev))
  (reset! timer-atom
          (js/setTimeout #(reset! status-atom :idle) (or reset-ms 1500))))

(defn- write-clipboard!
  [txt status-atom timer-atom props]
  (let [clip (when (exists? js/navigator) (.-clipboard js/navigator))
        ms (:reset-ms props)
        fail! (fn [err]
                (reset! status-atom :error)
                (when-let [f (:on-error props)] (f err))
                (schedule-reset! status-atom timer-atom ms))]
    (if (and clip (fn? (.-writeText clip)))
      (-> (.writeText clip (or txt ""))
          (.then (fn []
                   (reset! status-atom :copied)
                   (when-let [f (:on-copy props)] (f txt))
                   (schedule-reset! status-atom timer-atom ms)))
          (.catch fail!))
      (fail! (js/Error. "Clipboard API unavailable")))))

(defn- copy-label
  [status props]
  (case status
    :copied (or (:copied-label props) "Copied")
    :error (or (:error-label props) "Copy failed")
    (or (:label props) "Copy")))

(defn copy-button
  "Renders a button that copies :text to the clipboard with live feedback."
  [props]
  (r/with-let [status (r/atom :idle)
               timer (atom nil)]
    (let [p (or props {})
          txt (or (:copy/text p) (:text p) "")
          slots (style/resolve-slots p :copy-button {:status @status
                                                     :size (:size p)
                                                     :variant (:variant p)})
          base (merge (apply dissoc p copy-keys)
                      (prim/button-attrs (assoc p :on-click nil))
                      {:on-click #(write-clipboard! txt status timer p)})
          lbl (copy-label @status p)]
      [:button (style/slot-attrs slots :root
                                 {:data-state (name @status)} base)
       [:span {:role "status" :aria-live "polite"} lbl]])
    (finally (when-let [t @timer] (js/clearTimeout t)))))
