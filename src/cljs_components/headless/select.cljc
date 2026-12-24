(ns cljs-components.headless.select
  "Pure .cljc option normalization, lossless codec, state, and ARIA for select."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def SelectOption
  "Open Malli schema for a normalized select option."
  [:map {:closed false}
   [:option/value :any]
   [:option/label :string]
   [:option/disabled? :boolean]
   [:option/dom-value :string]])

(def SelectProps
  "Open Malli schema for select configuration props."
  [:map {:closed false}
   [:select/id {:optional true} :string]
   [:select/options {:optional true} [:vector :any]]
   [:select/required? {:optional true} :boolean]
   [:select/disabled? {:optional true} :boolean]
   [:skin {:optional true} :keyword]
   [:slots {:optional true} [:map-of :keyword :string]]])

(def SelectState
  "Open Malli schema for headless select state."
  [:map {:closed false}
   [:select/id :string]
   [:select/value :any]
   [:select/last-external :any]
   [:select/valid? :boolean]
   [:select/errors [:vector :map]]])

(defn encode-dom-val
  "Type-tagged lossless DOM encoding (keeps keywords as :name / :ns/name)."
  [v]
  (cond
    (nil? v) ""
    (keyword? v) (if-let [ns-part (namespace v)]
                   (str ":" ns-part "/" (name v))
                   (str ":" (name v)))
    (string? v) (str "s:" v)
    (number? v) (str "n:" v)
    (boolean? v) (str "b:" v)
    :else (str "o:" v)))

(defn- normalize-map-option
  [{opt-val :option/value opt-lbl :option/label opt-dis :option/disabled?
    :keys [value label disabled] :as opt}]
  (let [v (if (contains? opt :option/value) opt-val value)
        lbl (or opt-lbl label (if (keyword? v) (name v) (str v)))
        dis? (boolean (or opt-dis disabled))]
    {:option/value v
     :option/label (str lbl)
     :option/disabled? dis?
     :option/dom-value (encode-dom-val v)}))

(defn normalize-option
  "Normalizes a primitive or map option into the canonical :option/* shape."
  [opt]
  (if (map? opt)
    (normalize-map-option opt)
    {:option/value opt
     :option/label (if (keyword? opt) (name opt) (str opt))
     :option/disabled? false
     :option/dom-value (encode-dom-val opt)}))

(defn normalize-options
  "Normalizes a sequence of select options."
  [options]
  (mapv normalize-option (or options [])))

(defn decode-dom-val
  "Decodes a DOM option string back to its original Clojure value."
  [raw options]
  (let [norm (normalize-options options)
        {:option/keys [dom-value value] :as match}
        (some (fn [{:option/keys [dom-value] :as opt}]
                (when (= dom-value raw) opt))
              norm)]
    (if match value raw)))

(defn helper-id
  "Deterministic DOM id for select helper hint."
  [id]
  (str id "-helper"))

(defn error-id
  "Deterministic DOM id for select error message."
  [id]
  (str id "-error"))

(defn described-by
  "Joins helper id and (only when invalid) error id for aria-describedby."
  [{:select/keys [id valid? errors]} {:select/keys [helper]}]
  (let [show-err? (and (false? valid?) (seq errors))
        ids (cond-> []
              (not (str/blank? helper)) (conj (helper-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn- error->vec
  [err]
  (if (and err (not (str/blank? (str err))))
    [{:error/code :invalid :error/message (str err)}]
    []))

(defn init-state
  "Constructs initial select state from props."
  [{:select/keys [id value error]}]
  (let [errs (error->vec error)]
    {:select/id (or id "cc-select")
     :select/value value
     :select/last-external value
     :select/valid? (empty? errs)
     :select/errors errs}))

(defn reconcile-error
  "Updates :select/valid? and :select/errors when external :select/error moves."
  [{:select/keys [errors valid?] :as state} err]
  (let [errs (error->vec err)
        nxt-valid? (empty? errs)]
    (if (and (= errs errors) (= nxt-valid? valid?))
      state
      (assoc state :select/valid? nxt-valid? :select/errors errs))))

(defn on-change
  "Updates select state by decoding raw DOM string against options."
  [state raw options]
  (let [decoded (decode-dom-val raw options)]
    (assoc state :select/value decoded)))

(defn reconcile-external
  "Syncs external :select/value updates into state."
  [{:select/keys [last-external] :as state} ext-val]
  (if (= ext-val last-external)
    state
    (assoc state
           :select/value ext-val
           :select/last-external ext-val)))

(defn build-select-attrs
  "Builds accessible <select> DOM and ARIA attribute map."
  [{:select/keys [id value valid?] :as state} _options
   {:select/keys [disabled? required? aria-label]
    sel-name :select/name :as props}]
  (let [desc (described-by state props)
        base {:id id
              :value (encode-dom-val value)
              :disabled (boolean disabled?)
              :aria-invalid (if (false? valid?) "true" "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      required? (assoc :required true :aria-required "true")
      aria-label (assoc :aria-label aria-label)
      sel-name (assoc :name sel-name))))

(defn valid-state?
  "Validates a state map against SelectState."
  [state]
  (m/validate SelectState state))
