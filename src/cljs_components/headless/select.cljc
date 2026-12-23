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
  [opt]
  (let [v (if (contains? opt :option/value)
            (:option/value opt)
            (:value opt))
        lbl (or (:option/label opt)
                (:label opt)
                (if (keyword? v) (name v) (str v)))
        dis? (boolean (or (:option/disabled? opt) (:disabled opt)))]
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
        match (some #(when (= (:option/dom-value %) raw) %) norm)]
    (if match (:option/value match) raw)))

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
  [state props]
  (let [id (:select/id state)
        show-err? (and (false? (:select/valid? state))
                       (seq (:select/errors state)))
        ids (cond-> []
              (not (str/blank? (:select/helper props))) (conj (helper-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn- error->vec
  [err]
  (if (and err (not (str/blank? (str err))))
    [{:error/code :invalid :error/message (str err)}]
    []))

(defn init-state
  "Constructs initial select state from props."
  [props]
  (let [val (:select/value props)
        errs (error->vec (:select/error props))]
    {:select/id (or (:select/id props) "cc-select")
     :select/value val
     :select/last-external val
     :select/valid? (empty? errs)
     :select/errors errs}))

(defn reconcile-error
  "Updates :select/valid? and :select/errors when external :select/error moves."
  [state err]
  (let [errs (error->vec err)
        valid? (empty? errs)]
    (if (and (= errs (:select/errors state))
             (= valid? (:select/valid? state)))
      state
      (assoc state :select/valid? valid? :select/errors errs))))

(defn on-change
  "Updates select state by decoding raw DOM string against options."
  [state raw options]
  (let [decoded (decode-dom-val raw options)]
    (assoc state :select/value decoded)))

(defn reconcile-external
  "Syncs external :select/value updates into state."
  [state ext-val]
  (if (= ext-val (:select/last-external state))
    state
    (assoc state
           :select/value ext-val
           :select/last-external ext-val)))

(defn build-select-attrs
  "Builds accessible <select> DOM and ARIA attribute map."
  [state _options props]
  (let [desc (described-by state props)
        base {:id (:select/id state)
              :value (encode-dom-val (:select/value state))
              :disabled (boolean (:select/disabled? props))
              :aria-invalid (if (false? (:select/valid? state))
                              "true"
                              "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      (:select/required? props) (assoc :required true :aria-required "true")
      (:select/aria-label props) (assoc :aria-label (:select/aria-label props))
      (:select/name props) (assoc :name (:select/name props)))))

(defn valid-state?
  "Validates a state map against SelectState."
  [state]
  (m/validate SelectState state))
