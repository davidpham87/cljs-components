(ns cljs-components.headless.icon
  "Pure .cljc SVG icon attribute builders and open Malli schema."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def IconProps
  "Open Malli schema for tree-shakeable SVG icon component props."
  [:map {:closed false}
   [:size {:optional true} [:or [:int {:min 1}] :string]]
   [:stroke-width {:optional true} [:or number? :string]]
   [:aria-label {:optional true} :string]
   [:title {:optional true} :string]
   [:class {:optional true} :string]
   [:skin {:optional true} :keyword]])

(def ^:private passthrough-keys
  #{:style :id :tab-index :tabIndex :focusable})

(defn- copy-passthrough
  [props]
  (reduce-kv
   (fn [acc k v]
     (cond
       (nil? v) acc
       (contains? passthrough-keys k) (assoc acc k v)
       (and (keyword? k) (nil? (namespace k))
            (or (str/starts-with? (name k) "data-")
                (str/starts-with? (name k) "aria-")))
       (assoc acc k v)
       :else acc))
   {}
   props))

(defn build-svg-attrs
  "Builds accessible 24x24 stroke <svg> attrs. Decorative unless labeled."
  [props]
  (let [{:keys [size stroke-width aria-label title]
         :or {size 16 stroke-width 2}} (or props {})
        label (or aria-label title)
        base {:view-box "0 0 24 24"
              :width size
              :height size
              :fill "none"
              :stroke "currentColor"
              :stroke-width stroke-width
              :stroke-linecap "round"
              :stroke-linejoin "round"
              :data-slot "icon"}
        a11y (if label
               {:role "img" :aria-label label}
               {:aria-hidden "true"})]
    (merge base a11y (copy-passthrough (or props {})))))

(defn valid-props?
  "Validates an icon props map against open IconProps schema."
  [props]
  (m/validate IconProps (or props {})))
