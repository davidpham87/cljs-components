(ns cljs-components.headless.form-controller
  "Pure .cljc Malli-backed form orchestrator with dirty tracking and submit."
  (:require [malli.core :as m]
            [malli.error :as me]))

(def FormState
  "Open Malli schema for isolated form controller state."
  [:map {:closed false}
   [:form/id :string]
   [:form/values :map]
   [:form/initial :map]
   [:form/touched [:set :any]]
   [:form/errors :map]
   [:form/submitted? :boolean]
   [:form/submitting? :boolean]])

(defn- normalize-err-val
  [v]
  (cond
    (string? v) v
    (sequential? v) (if-let [f (first v)] (normalize-err-val f) "Invalid")
    (map? v) (or (some normalize-err-val (vals v)) "Invalid")
    :else (str v)))

(defn validate-values
  "Validates values against optional Malli schema, returning {field msg}."
  [schema values]
  (if-not schema
    {}
    (if-let [expl (m/explain schema (or values {}))]
      (let [hum (me/humanize expl)]
        (if (map? hum)
          (reduce-kv (fn [acc k v] (assoc acc k (normalize-err-val v)))
                     {} hum)
          {:form (normalize-err-val hum)}))
      {})))

(defn schema-keys
  "Extracts top-level map keys from a Malli [:map ...] schema."
  [schema]
  (when (and (vector? schema) (= :map (first schema)))
    (->> (rest schema)
         (filter vector?)
         (map first)
         (filter keyword?)
         vec)))

(defn init-state
  "Constructs initial form controller state from open-map props."
  [props]
  (let [initial (or (:form/initial props) {})
        vals-m (or (:form/values props) initial)]
    {:form/id (or (:form/id props) "cc-form")
     :form/values vals-m
     :form/initial initial
     :form/touched #{}
     :form/errors {}
     :form/submitted? false
     :form/submitting? false}))

(defn dirty-fields
  "Returns set of field keys whose current value differs from initial."
  [state]
  (let [vals-m (:form/values state)
        init-m (:form/initial state)
        all-ks (set (concat (keys vals-m) (keys init-m)))]
    (set (filter #(not= (get vals-m %) (get init-m %)) all-ks))))

(defn dirty?
  "Returns true when any field differs from its initial value."
  [state]
  (boolean (seq (dirty-fields state))))

(defn validate-form
  "Validates all values against schema and stores errors map."
  [state schema]
  (assoc state :form/errors (validate-values schema (:form/values state))))

(defn set-field
  "Updates field value; revalidates if field is touched or form submitted."
  [state field value schema]
  (let [s1 (assoc-in state [:form/values field] value)]
    (if (or (:form/submitted? s1) (contains? (:form/touched s1) field))
      (validate-form s1 schema)
      s1)))

(defn touch-field
  "Marks field as touched and runs validation."
  [state field schema]
  (-> state
      (update :form/touched conj field)
      (validate-form schema)))

(defn reset-form
  "Resets values to initial (or new-initial) and clears status flags."
  ([state]
   (reset-form state (:form/initial state)))
  ([state new-initial]
   (let [init-m (or new-initial {})]
     (assoc state
            :form/initial init-m
            :form/values init-m
            :form/touched #{}
            :form/errors {}
            :form/submitted? false
            :form/submitting? false))))

(defn set-submitting
  "Updates submitting? flag."
  [state submitting?]
  (assoc state :form/submitting? (boolean submitting?)))

(defn submit-form
  "Touches all keys, validates schema, and returns {:state :valid? :effects}."
  [state schema]
  (let [all-ks (set (concat (keys (:form/values state))
                            (keys (:form/initial state))
                            (schema-keys schema)))
        s1 (-> state
               (assoc :form/submitted? true)
               (update :form/touched into all-ks)
               (validate-form schema))
        valid? (empty? (:form/errors s1))]
    {:state s1
     :valid? valid?
     :effects (if valid? [[:fx/submit (:form/values s1)]] [])}))

(defn valid-state?
  "Validates a state map against FormState."
  [state]
  (m/validate FormState state))
