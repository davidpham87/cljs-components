(ns cljs-components.ui.layout
  "Thin Reagent layout containers, headers, divider, skip-link, tool-view."
  (:require [cljs-components.style.core :as style]))

(defn- passthrough-attrs
  [props]
  (into {}
        (filter (fn [[k _]]
                  (or (#{:id :aria-label :aria-labelledby :aria-describedby
                         :role :tab-index :style} k)
                      (and (keyword? k)
                           (or (.startsWith (name k) "data-")
                               (.startsWith (name k) "aria-"))))))
        props))

(defn- merge-slot-class
  [slots slot props]
  (let [cls (style/join-classes (get slots slot) (:class props))]
    (cond-> slots
      (seq cls) (assoc slot cls))))

(defn- layout-el
  [tag slot props children]
  (let [p (if (map? props) props {})
        kids (if (map? props) children (cons props children))
        slots (-> (style/resolve-slots p :layout {})
                  (merge-slot-class slot p))
        clean (dissoc p :skin :slots :slot-mode :class)]
    (into [tag (style/slot-attrs slots slot nil clean)] kids)))

(defn page-container
  "Renders a full-viewport page surface wrapper."
  [props & children]
  (layout-el :div :page props children))

(defn container
  "Renders a centered horizontal max-width container."
  [props & children]
  (layout-el :div :container props children))

(defn section
  "Renders a semantic vertical <section> block."
  [props & children]
  (layout-el :section :section props children))

(defn grid
  "Renders a responsive CSS grid container."
  [props & children]
  (layout-el :div :grid props children))

(defn flex-row
  "Renders a vertically centered flex row."
  [props & children]
  (layout-el :div :flex-row props children))

(defn flex-col
  "Renders a vertical flex column."
  [props & children]
  (layout-el :div :flex-col props children))

(defn header
  "Renders a semantic <header> wrapper."
  [props & children]
  (layout-el :header :header props children))

(defn main
  "Renders a semantic <main> content landmark."
  [props & children]
  (layout-el :main :main props children))

(defn page-header
  "Renders a page header with title, optional subtitle, and actions."
  [{:keys [title subtitle actions] :as props}]
  (let [slots (style/resolve-slots props :page-header {})
        extra (passthrough-attrs props)]
    [:header (style/slot-attrs slots :root nil extra)
     [:div
      (when title [:h1 (style/slot-attrs slots :title) title])
      (when subtitle [:p (style/slot-attrs slots :subtitle) subtitle])]
     (when actions
       [:div (style/slot-attrs slots :actions) actions])]))

(defn section-header
  "Renders a section header with title, optional description, and actions."
  [{:keys [title description actions] :as props}]
  (let [slots (style/resolve-slots props :section-header {})
        extra (passthrough-attrs props)]
    [:div (style/slot-attrs slots :root nil extra)
     [:div
      (when title [:h2 (style/slot-attrs slots :title) title])
      (when description [:p (style/slot-attrs slots :description) description])]
     (when actions
       [:div (style/slot-attrs slots :actions) actions])]))

(defn tool-view
  "Renders a framed tool surface with optional toolbar and body children."
  [props & children]
  (let [slots (style/resolve-slots props :tool-view {})
        {:keys [title actions]} props
        extra (passthrough-attrs props)]
    [:section (style/slot-attrs slots :root nil extra)
     (when (or title actions)
       [:div (style/slot-attrs slots :toolbar)
        (when title [:h2 (style/slot-attrs slots :title) title])
        (when actions [:div (style/slot-attrs slots :actions) actions])])
     (into [:div (style/slot-attrs slots :body)] children)]))

(defn divider
  "Renders a semantic horizontal or vertical separator."
  ([] (divider {}))
  ([props]
   (let [p (or props {})
         orient (if (= :vertical (:orientation p)) :vertical :horizontal)
         slots (style/resolve-slots p :divider {:orientation orient})
         extra (passthrough-attrs p)
         attrs (style/slot-attrs
                slots :root
                {:data-orientation (name orient)}
                (merge {:role "separator"
                        :aria-orientation (name orient)}
                       extra))]
     (if (= :vertical orient)
       [:div attrs]
       [:hr attrs]))))

(defn skip-link
  "Renders an accessible skip-to-content anchor link."
  ([] (skip-link {} "Skip to main content"))
  ([props]
   (skip-link props (or (:label props) "Skip to main content")))
  ([props label]
   (let [p (or props {})
         slots (style/resolve-slots p :skip-link {})
         href (or (:href p) "#main-content")
         extra (passthrough-attrs p)]
     [:a (style/slot-attrs slots :root nil (assoc extra :href href))
      label])))
