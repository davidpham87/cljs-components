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
  [{:form/keys [id initial values]}]
  (let [init-m (or initial {})]
    {:form/id (or id "cc-form")
     :form/values (or values init-m)
     :form/initial init-m
     :form/touched #{}
     :form/errors {}
     :form/submitted? false
     :form/submitting? false}))

(defn dirty-fields
  "Returns set of field keys whose current value differs from initial."
  [{:form/keys [values initial]}]
  (let [all-ks (set (concat (keys values) (keys initial)))]
    (set (filter #(not= (get values %) (get initial %)) all-ks))))

(defn dirty?
  "Returns true when any field differs from its initial value."
  [state]
  (boolean (seq (dirty-fields state))))

(defn validate-form
  "Validates all values against schema and stores errors map."
  [{:form/keys [values] :as state} schema]
  (assoc state :form/errors (validate-values schema values)))

(defn set-field
  "Updates field value; revalidates if field is touched or form submitted."
  [state field value schema]
  (let [{:form/keys [submitted? touched] :as s1}
        (assoc-in state [:form/values field] value)]
    (if (or submitted? (contains? touched field))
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
  ([{:form/keys [initial] :as state}]
   (reset-form state initial))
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
  [{:form/keys [values initial] :as state} schema]
  (let [all-ks (set (concat (keys values) (keys initial) (schema-keys schema)))
        {:form/keys [errors values] :as s1}
        (-> state
            (assoc :form/submitted? true)
            (update :form/touched into all-ks)
            (validate-form schema))
        valid? (empty? errors)]
    {:state s1
     :valid? valid?
     :effects (if valid? [[:fx/submit values]] [])}))

(defn valid-state?
  "Validates a state map against FormState."
  [state]
  (m/validate FormState state))
