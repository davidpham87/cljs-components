(ns cljs-components.ui.inspector
  "Thin Reagent bounded EDN inspector reusing Wave 2 code-pre."
  (:require [cljs-components.headless.edn-inspector :as edn-insp]
            [cljs-components.style.core :as style]
            [cljs-components.ui.code-view :as code-view]))

(defn- format-inspector-text
  [p]
  (let [opts (select-keys p [:edn/max-items :edn/preview-items
                             :edn/max-depth :edn/margin])]
    (edn-insp/safe-pprint-str (:edn/value p) opts)))

(defn edn-inspector
  "Renders a bounded, syntax-highlighted EDN value inspector."
  [{:keys [skin slots slot-mode] :as props}]
  (let [{:edn/keys [title] meta-val :edn/meta :keys [aria-label] :as p}
        (or props {})
        heading (or title "EDN Inspector")
        formatted (format-inspector-text p)
        res-slots (style/resolve-slots p :edn-inspector {})
        meta-txt (or meta-val (str (count formatted) " chars"))]
    [:section (style/slot-attrs res-slots :root)
     [:div (style/slot-attrs res-slots :header)
      [:h3 (style/slot-attrs res-slots :title) heading]
      [:span (style/slot-attrs res-slots :meta) meta-txt]]
     [code-view/code-pre
      {:code/format :edn :code/text formatted
       :aria-label (or aria-label heading)
       :skin skin :slots (when (:pre slots) {:root (:pre slots)})
       :slot-mode (or slot-mode :merge)}]]))
