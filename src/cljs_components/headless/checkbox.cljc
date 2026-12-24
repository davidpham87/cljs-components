(ns cljs-components.headless.checkbox
  "Pure .cljc tri-state checkbox and checkbox-group state, schemas, and ARIA."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def CheckboxState
  "Open Malli schema for a headless tri-state checkbox instance."
  [:map {:closed false}
   [:checkbox/id :string]
   [:checkbox/checked? :boolean]
   [:checkbox/indeterminate? :boolean]
   [:checkbox/last-external :any]
   [:checkbox/valid? :boolean]
   [:checkbox/errors [:vector :map]]])

(def CheckboxGroupState
  "Open Malli schema for a headless checkbox-group instance."
  [:map {:closed false}
   [:checkbox-group/id :string]
   [:checkbox-group/values [:vector :any]]
   [:checkbox-group/last-external :any]
   [:checkbox-group/valid? :boolean]
   [:checkbox-group/errors [:vector :map]]])

(defn helper-id
  "Deterministic DOM id for checkbox or group helper text."
  [id]
  (str id "-helper"))

(defn error-id
  "Deterministic DOM id for checkbox or group error alert."
  [id]
  (str id "-error"))

(defn description-id
  "Deterministic DOM id for checkbox description text."
  [id]
  (str id "-desc"))

(defn- error->vec
  [err]
  (if (and err (not (str/blank? (str err))))
    [{:error/code :invalid :error/message (str err)}]
    []))

(defn- present?
  [s]
  (and (some? s) (not (str/blank? (str s)))))

(defn described-by
  "Joins description, helper, and (when invalid) error ids."
  [id valid? errors desc helper]
  (let [show-err? (and (false? valid?) (seq errors))
        ids (cond-> []
              (present? desc) (conj (description-id id))
              (present? helper) (conj (helper-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn data-state
  "Returns 'indeterminate', 'checked', or 'unchecked' for data-state."
  [{:checkbox/keys [checked? indeterminate?]}]
  (cond
    indeterminate? "indeterminate"
    checked? "checked"
    :else "unchecked"))

(defn init-state
  "Constructs initial tri-state checkbox state from props."
  [{:checkbox/keys [id checked? indeterminate? error]}]
  (let [c? (boolean checked?)
        ind? (boolean indeterminate?)
        errs (error->vec error)]
    {:checkbox/id (or id "cc-checkbox")
     :checkbox/checked? c?
     :checkbox/indeterminate? ind?
     :checkbox/last-external [c? ind?]
     :checkbox/valid? (empty? errs)
     :checkbox/errors errs}))

(defn toggle
  "Toggles checkbox state; indeterminate resolves to checked=true."
  ([state]
   (toggle state false))
  ([{:checkbox/keys [indeterminate?] :as state} disabled?]
   (if disabled?
     state
     (if indeterminate?
       (assoc state :checkbox/indeterminate? false :checkbox/checked? true)
       (update state :checkbox/checked? not)))))

(defn set-checked
  "Sets explicit checked boolean and clears indeterminate."
  [state checked?]
  (assoc state
         :checkbox/checked? (boolean checked?)
         :checkbox/indeterminate? false))

(defn set-indeterminate
  "Sets explicit indeterminate boolean."
  [state indet?]
  (assoc state :checkbox/indeterminate? (boolean indet?)))

(defn reconcile-external
  "Syncs external [checked? indeterminate?] tuple when changed."
  [{:checkbox/keys [last-external] :as state} ext-checked? ext-indet?]
  (let [sig [(boolean ext-checked?) (boolean ext-indet?)]]
    (if (= sig last-external)
      state
      (assoc state
             :checkbox/checked? (first sig)
             :checkbox/indeterminate? (second sig)
             :checkbox/last-external sig))))

(defn reconcile-error
  "Updates validity and error vector when external error changes."
  [{:checkbox/keys [errors valid?] :as state} err]
  (let [errs (error->vec err)
        v? (empty? errs)]
    (if (and (= errs errors) (= v? valid?))
      state
      (assoc state :checkbox/valid? v? :checkbox/errors errs))))

(defn aria-checked-value
  "Returns 'mixed' when indeterminate, else 'true' or 'false'."
  [{:checkbox/keys [checked? indeterminate?]}]
  (cond
    indeterminate? "mixed"
    checked? "true"
    :else "false"))

(defn- optional-input-attrs
  [base desc {:checkbox/keys [required? value aria-label disabled?]
              cb-name :checkbox/name}]
  (cond-> base
    desc (assoc :aria-describedby desc)
    required? (assoc :required true :aria-required "true")
    cb-name (assoc :name cb-name)
    (some? value) (assoc :value (str value))
    aria-label (assoc :aria-label aria-label)
    disabled? (assoc :data-disabled "true")))

(defn build-input-attrs
  "Builds accessible <input type='checkbox'> attribute map."
  [{:checkbox/keys [id valid? errors checked?] :as state}
   {:checkbox/keys [description helper disabled?] :as props}]
  (let [desc (described-by id valid? errors description helper)
        base {:id id
              :type "checkbox"
              :checked (boolean checked?)
              :disabled (boolean disabled?)
              :aria-checked (aria-checked-value state)
              :aria-invalid (if (false? valid?) "true" "false")
              :data-state (data-state state)}]
    (optional-input-attrs base desc props)))

(defn init-group-state
  "Constructs initial checkbox-group state from props."
  [{:checkbox-group/keys [id values error]}]
  (let [vals-vec (vec (distinct (or values [])))
        errs (error->vec error)]
    {:checkbox-group/id (or id "cc-checkbox-group")
     :checkbox-group/values vals-vec
     :checkbox-group/last-external vals-vec
     :checkbox-group/valid? (empty? errs)
     :checkbox-group/errors errs}))

(defn group-selected?
  "Returns true when item-val is currently selected in group state."
  [{:checkbox-group/keys [values]} item-val]
  (boolean (some #{item-val} values)))

(defn toggle-group-value
  "Adds or removes item-val from group state values."
  [{:checkbox-group/keys [values] :as state} item-val]
  (let [nxt (if (some #{item-val} values)
              (vec (remove #{item-val} values))
              (conj values item-val))]
    (assoc state :checkbox-group/values nxt)))

(defn reconcile-group-external
  "Syncs external group values vector when changed."
  [{:checkbox-group/keys [last-external] :as state} ext-values]
  (let [norm (vec (distinct (or ext-values [])))]
    (if (= norm last-external)
      state
      (assoc state
             :checkbox-group/values norm
             :checkbox-group/last-external norm))))

(defn reconcile-group-error
  "Updates group validity and error vector when external error changes."
  [{:checkbox-group/keys [errors valid?] :as state} err]
  (let [errs (error->vec err)
        v? (empty? errs)]
    (if (and (= errs errors) (= v? valid?))
      state
      (assoc state
             :checkbox-group/valid? v?
             :checkbox-group/errors errs))))

(defn build-group-attrs
  "Builds accessible <fieldset> attribute map for checkbox-group."
  [{:checkbox-group/keys [id valid? errors]}
   {:checkbox-group/keys [helper disabled? aria-label]}]
  (let [desc (described-by id valid? errors nil helper)
        base {:id id
              :role "group"
              :disabled (boolean disabled?)
              :aria-invalid (if (false? valid?) "true" "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      aria-label (assoc :aria-label aria-label))))

(defn valid-state?
  "Validates a state map against CheckboxState."
  [state]
  (m/validate CheckboxState state))

(defn valid-group-state?
  "Validates a group state map against CheckboxGroupState."
  [state]
  (m/validate CheckboxGroupState state))
