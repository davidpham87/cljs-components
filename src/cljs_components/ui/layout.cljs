(ns cljs-components.ui.layout
  "Thin Reagent layout containers, page/section headers, and tool-view."
  (:require [cljs-components.style.core :as style]))

(defn- layout-el
  [tag slot props children]
  (let [p (if (map? props) props {})
        kids (if (map? props) children (cons props children))
        slots (style/resolve-slots p :layout {})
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
  (let [slots (style/resolve-slots props :page-header {})]
    [:header (style/slot-attrs slots :root)
     [:div
      (when title [:h1 (style/slot-attrs slots :title) title])
      (when subtitle [:p (style/slot-attrs slots :subtitle) subtitle])]
     (when actions
       [:div (style/slot-attrs slots :actions) actions])]))

(defn section-header
  "Renders a section header with title, optional description, and actions."
  [{:keys [title description actions] :as props}]
  (let [slots (style/resolve-slots props :section-header {})]
    [:div (style/slot-attrs slots :root)
     [:div
      (when title [:h2 (style/slot-attrs slots :title) title])
      (when description [:p (style/slot-attrs slots :description) description])]
     (when actions
       [:div (style/slot-attrs slots :actions) actions])]))

(defn tool-view
  "Renders a framed tool surface with optional toolbar and body children."
  [props & children]
  (let [slots (style/resolve-slots props :tool-view {})
        {:keys [title actions]} props]
    [:section (style/slot-attrs slots :root)
     (when (or title actions)
       [:div (style/slot-attrs slots :toolbar)
        (when title [:h2 (style/slot-attrs slots :title) title])
        (when actions [:div (style/slot-attrs slots :actions) actions])])
     (into [:div (style/slot-attrs slots :body)] children)]))
