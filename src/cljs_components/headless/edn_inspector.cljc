(ns cljs-components.headless.edn-inspector
  "Pure .cljc bounded EDN truncation and safe pretty-printing."
  (:require [clojure.pprint :as pprint]))

(def default-opts
  "Default truncation and print settings for bounded EDN inspection."
  {:edn/max-items 8
   :edn/preview-items 6
   :edn/max-depth 6
   :edn/margin 54})

(defn- truncate-seq
  [coll max-items preview]
  (let [n (count coll)]
    (if (> n max-items)
      (conj (vec (take preview coll))
            {:edn/omitted (- n preview) :edn/total n})
      (vec coll))))

(defn- truncate-map
  [m max-items preview]
  (let [n (count m)]
    (if (> n max-items)
      (assoc (into {} (take preview m))
             :edn/omitted {:count (- n preview) :total n})
      m)))

(defn- truncate-set
  [s max-items preview]
  (let [n (count s)]
    (if (> n max-items)
      (conj (vec (take preview s))
            {:edn/omitted (- n preview) :edn/total n})
      s)))

(defn- bound-set
  [s depth {:edn/keys [max-items preview-items] :as cfg} rec]
  (let [b (truncate-set s max-items preview-items)]
    (if (vector? b)
      (mapv #(rec % (inc depth) cfg) b)
      (into #{} (map #(rec % (inc depth) cfg) b)))))

(defn- bound-node
  [x depth {:edn/keys [max-items preview-items max-depth] :as cfg}]
  (cond
    (and (coll? x) (>= depth max-depth))
    {:edn/truncated true :edn/depth depth}
    (map? x)
    (reduce-kv (fn [acc k v] (assoc acc k (bound-node v (inc depth) cfg)))
               {} (truncate-map x max-items preview-items))
    (set? x)
    (bound-set x depth cfg bound-node)
    (sequential? x)
    (mapv #(bound-node % (inc depth) cfg)
          (truncate-seq x max-items preview-items))
    :else x))

(defn bound-edn
  "Bounds nested EDN collections by depth and item count into valid EDN."
  ([value] (bound-edn value {}))
  ([value opts]
   (bound-node value 0 (merge default-opts opts))))

(defn safe-pprint-str
  "Formats value as bounded, readable EDN string with safe error wrapping."
  ([value]
   (safe-pprint-str value {}))
  ([value opts]
   (let [{:edn/keys [margin] :as cfg} (merge default-opts opts)]
     (try
       (binding [pprint/*print-right-margin* margin
                 *print-namespace-maps* false]
         (with-out-str
           (pprint/pprint (bound-edn value cfg))))
       (catch #?(:clj Throwable :cljs :default) e
         (pr-str {:edn-inspector/error (ex-message e)}))))))
