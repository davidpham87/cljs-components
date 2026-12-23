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
  [state]
  (cond
    (:checkbox/indeterminate? state) "indeterminate"
    (:checkbox/checked? state) "checked"
    :else "unchecked"))

(defn init-state
  "Constructs initial tri-state checkbox state from props."
  [props]
  (let [checked? (boolean (:checkbox/checked? props))
        indet? (boolean (:checkbox/indeterminate? props))
        errs (error->vec (:checkbox/error props))]
    {:checkbox/id (or (:checkbox/id props) "cc-checkbox")
     :checkbox/checked? checked?
     :checkbox/indeterminate? indet?
     :checkbox/last-external [checked? indet?]
     :checkbox/valid? (empty? errs)
     :checkbox/errors errs}))

(defn toggle
  "Toggles checkbox state; indeterminate resolves to checked=true."
  ([state]
   (toggle state false))
  ([state disabled?]
   (if disabled?
     state
     (if (:checkbox/indeterminate? state)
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
  [state ext-checked? ext-indet?]
  (let [sig [(boolean ext-checked?) (boolean ext-indet?)]]
    (if (= sig (:checkbox/last-external state))
      state
      (assoc state
             :checkbox/checked? (first sig)
             :checkbox/indeterminate? (second sig)
             :checkbox/last-external sig))))

(defn reconcile-error
  "Updates validity and error vector when external error changes."
  [state err]
  (let [errs (error->vec err)
        valid? (empty? errs)]
    (if (and (= errs (:checkbox/errors state))
             (= valid? (:checkbox/valid? state)))
      state
      (assoc state :checkbox/valid? valid? :checkbox/errors errs))))

(defn aria-checked-value
  "Returns 'mixed' when indeterminate, else 'true' or 'false'."
  [state]
  (cond
    (:checkbox/indeterminate? state) "mixed"
    (:checkbox/checked? state) "true"
    :else "false"))

(defn- optional-input-attrs
  [base desc props]
  (let [val (:checkbox/value props)
        lbl (:checkbox/aria-label props)]
    (cond-> base
      desc (assoc :aria-describedby desc)
      (:checkbox/required? props) (assoc :required true :aria-required "true")
      (:checkbox/name props) (assoc :name (:checkbox/name props))
      (some? val) (assoc :value (str val))
      lbl (assoc :aria-label lbl)
      (:checkbox/disabled? props) (assoc :data-disabled "true"))))

(defn build-input-attrs
  "Builds accessible <input type='checkbox'> attribute map."
  [state props]
  (let [id (:checkbox/id state)
        desc (described-by id (:checkbox/valid? state)
                           (:checkbox/errors state)
                           (:checkbox/description props)
                           (:checkbox/helper props))
        invalid? (false? (:checkbox/valid? state))
        base {:id id
              :type "checkbox"
              :checked (boolean (:checkbox/checked? state))
              :disabled (boolean (:checkbox/disabled? props))
              :aria-checked (aria-checked-value state)
              :aria-invalid (if invalid? "true" "false")
              :data-state (data-state state)}]
    (optional-input-attrs base desc props)))

(defn init-group-state
  "Constructs initial checkbox-group state from props."
  [props]
  (let [vals-vec (vec (distinct (or (:checkbox-group/values props) [])))
        errs (error->vec (:checkbox-group/error props))]
    {:checkbox-group/id (or (:checkbox-group/id props) "cc-checkbox-group")
     :checkbox-group/values vals-vec
     :checkbox-group/last-external vals-vec
     :checkbox-group/valid? (empty? errs)
     :checkbox-group/errors errs}))

(defn group-selected?
  "Returns true when item-val is currently selected in group state."
  [state item-val]
  (boolean (some #{item-val} (:checkbox-group/values state))))

(defn toggle-group-value
  "Adds or removes item-val from group state values."
  [state item-val]
  (let [cur (:checkbox-group/values state)
        nxt (if (some #{item-val} cur)
              (vec (remove #{item-val} cur))
              (conj cur item-val))]
    (assoc state :checkbox-group/values nxt)))

(defn reconcile-group-external
  "Syncs external group values vector when changed."
  [state ext-values]
  (let [norm (vec (distinct (or ext-values [])))]
    (if (= norm (:checkbox-group/last-external state))
      state
      (assoc state
             :checkbox-group/values norm
             :checkbox-group/last-external norm))))

(defn reconcile-group-error
  "Updates group validity and error vector when external error changes."
  [state err]
  (let [errs (error->vec err)
        valid? (empty? errs)]
    (if (and (= errs (:checkbox-group/errors state))
             (= valid? (:checkbox-group/valid? state)))
      state
      (assoc state
             :checkbox-group/valid? valid?
             :checkbox-group/errors errs))))

(defn build-group-attrs
  "Builds accessible <fieldset> attribute map for checkbox-group."
  [state props]
  (let [id (:checkbox-group/id state)
        desc (described-by id (:checkbox-group/valid? state)
                           (:checkbox-group/errors state)
                           nil
                           (:checkbox-group/helper props))
        base {:id id
              :role "group"
              :disabled (boolean (:checkbox-group/disabled? props))
              :aria-invalid (if (false? (:checkbox-group/valid? state))
                              "true" "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      (:checkbox-group/aria-label props)
      (assoc :aria-label (:checkbox-group/aria-label props)))))

(defn valid-state?
  "Validates a state map against CheckboxState."
  [state]
  (m/validate CheckboxState state))

(defn valid-group-state?
  "Validates a group state map against CheckboxGroupState."
  [state]
  (m/validate CheckboxGroupState state))
