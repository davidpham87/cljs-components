(ns cljs-components.headless.radio-group
  "Pure .cljc WAI-ARIA radio-group composing headless.roving."
  (:require [cljs-components.headless.roving :as roving]
            [clojure.string :as str]
            [malli.core :as m]))

(def ^:private roving-opts
  {:id-key :option/key
   :disabled-key :option/disabled?
   :orientation :both
   :wrap? true})

(def RadioOption
  "Open Malli schema for a normalized radio option."
  [:map {:closed false}
   [:option/value :any]
   [:option/key :string]
   [:option/label :string]
   [:option/disabled? :boolean]])

(def RadioGroupState
  "Open Malli schema for a headless radio-group instance."
  [:map {:closed false}
   [:radio-group/id :string]
   [:radio-group/value :any]
   [:radio-group/selected-key [:maybe :string]]
   [:radio-group/focused-key [:maybe :string]]
   [:radio-group/last-external :any]
   [:radio-group/valid? :boolean]
   [:radio-group/errors [:vector :map]]])

(defn encode-key
  "Encodes any Clojure value into a non-nil collision-free string key."
  [v]
  (cond
    (nil? v) "nil:"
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
        dis? (boolean (or (:option/disabled? opt) (:disabled opt)))
        desc (or (:option/description opt) (:description opt))]
    (cond-> {:option/value v
             :option/key (encode-key v)
             :option/label (str lbl)
             :option/disabled? dis?}
      desc (assoc :option/description (str desc)))))

(defn normalize-option
  "Normalizes a primitive or map option into canonical :option/* shape."
  [opt]
  (if (map? opt)
    (normalize-map-option opt)
    {:option/value opt
     :option/key (encode-key opt)
     :option/label (if (keyword? opt) (name opt) (str opt))
     :option/disabled? false}))

(defn normalize-options
  "Normalizes a sequence of radio-group options."
  [options]
  (mapv normalize-option (or options [])))

(defn helper-id
  "Deterministic DOM id for radio-group helper text."
  [id]
  (str id "-helper"))

(defn error-id
  "Deterministic DOM id for radio-group error alert."
  [id]
  (str id "-error"))

(defn option-dom-id
  "Deterministic DOM id for a radio option input."
  [group-id opt-key]
  (str group-id "-radio-" (hash opt-key)))

(defn option-desc-id
  "Deterministic DOM id for a radio option description."
  [group-id opt-key]
  (str group-id "-desc-" (hash opt-key)))

(defn- error->vec
  [err]
  (if (and err (not (str/blank? (str err))))
    [{:error/code :invalid :error/message (str err)}]
    []))

(defn- find-by-key
  [norm-opts k]
  (some #(when (= k (:option/key %)) %) norm-opts))

(defn- find-by-value
  [norm-opts v]
  (let [k (encode-key v)]
    (find-by-key norm-opts k)))

(defn- resolve-focus-key
  [norm-opts sel-key]
  (if (and sel-key (some #{sel-key} (roving/enabled-ids norm-opts roving-opts)))
    sel-key
    (roving/first-enabled-id norm-opts roving-opts)))

(defn init-state
  "Constructs initial radio-group state from props."
  [props]
  (let [opts (normalize-options (:radio-group/options props))
        has-val? (contains? props :radio-group/value)
        init-v (if has-val?
                 (:radio-group/value props)
                 (:radio-group/default-value props))
        has-init? (or has-val? (contains? props :radio-group/default-value))
        match (when has-init? (find-by-value opts init-v))
        sel-k (:option/key match)
        errs (error->vec (:radio-group/error props))]
    {:radio-group/id (or (:radio-group/id props) "cc-radio-group")
     :radio-group/value (when match (:option/value match))
     :radio-group/selected-key sel-k
     :radio-group/focused-key (resolve-focus-key opts sel-k)
     :radio-group/last-external (when has-val? (:radio-group/value props))
     :radio-group/valid? (empty? errs)
     :radio-group/errors errs}))

(defn select-key
  "Selects an enabled option by its encoded :option/key."
  [state norm-opts opt-key]
  (let [match (find-by-key norm-opts opt-key)]
    (if (and match (not (:option/disabled? match)))
      (assoc state
             :radio-group/value (:option/value match)
             :radio-group/selected-key opt-key
             :radio-group/focused-key opt-key)
      state)))

(defn select-value
  "Selects an enabled option by its Clojure value."
  [state norm-opts val]
  (select-key state norm-opts (encode-key val)))

(defn reconcile-external
  "Syncs external :radio-group/value changes into state."
  [state norm-opts ext-val]
  (if (= ext-val (:radio-group/last-external state))
    state
    (let [match (find-by-value norm-opts ext-val)
          sel-k (:option/key match)]
      (assoc state
             :radio-group/value (when match (:option/value match))
             :radio-group/selected-key sel-k
             :radio-group/focused-key (resolve-focus-key norm-opts sel-k)
             :radio-group/last-external ext-val))))

(defn reconcile-error
  "Updates validity and errors when external :radio-group/error moves."
  [state err]
  (let [errs (error->vec err)
        valid? (empty? errs)]
    (if (and (= errs (:radio-group/errors state))
             (= valid? (:radio-group/valid? state)))
      state
      (assoc state
             :radio-group/valid? valid?
             :radio-group/errors errs))))

(defn on-key-down
  "Pure roving keyboard handler; arrows wrap & select, Space selects."
  [state norm-opts key-name]
  (let [cur (or (:radio-group/focused-key state)
                (:radio-group/selected-key state))
        target (roving/move norm-opts cur key-name roving-opts)]
    (cond
      target
      {:state (select-key state norm-opts target)
       :focus-key target
       :prevent-default? true}
      (= " " key-name)
      (let [fk (resolve-focus-key norm-opts cur)]
        {:state (if fk (select-key state norm-opts fk) state)
         :focus-key fk
         :prevent-default? true})
      :else
      {:state state :focus-key nil :prevent-default? false})))

(defn- group-described-by
  [state props]
  (let [id (:radio-group/id state)
        show-err? (and (false? (:radio-group/valid? state))
                       (seq (:radio-group/errors state)))
        help (:radio-group/helper props)
        ids (cond-> []
              (and help (not (str/blank? (str help)))) (conj (helper-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn build-group-attrs
  "Builds WAI-ARIA <fieldset role='radiogroup'> attribute map."
  [state props]
  (let [desc (group-described-by state props)
        orient (if (= :horizontal (:radio-group/orientation props))
                 "horizontal" "vertical")
        base {:id (:radio-group/id state)
              :role "radiogroup"
              :disabled (boolean (:radio-group/disabled? props))
              :aria-orientation orient
              :aria-invalid (if (false? (:radio-group/valid? state))
                              "true" "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      (:radio-group/required? props)
      (assoc :aria-required "true")
      (:radio-group/aria-label props)
      (assoc :aria-label (:radio-group/aria-label props)))))

(defn- radio-disabled?
  [opt props]
  (boolean (or (:radio-group/disabled? props) (:option/disabled? opt))))

(defn build-radio-attrs
  "Builds WAI-ARIA <input type='radio'> attributes with roving tabindex."
  [state norm-opts opt props]
  (let [gid (:radio-group/id state)
        ok (:option/key opt)
        sel-k (:radio-group/selected-key state)
        sel? (= ok sel-k)
        fk (resolve-focus-key
            norm-opts (or sel-k (:radio-group/focused-key state)))
        dis? (radio-disabled? opt props)
        desc (:option/description opt)]
    (cond-> {:id (option-dom-id gid ok) :type "radio"
             :name (or (:radio-group/name props) gid) :value ok
             :checked sel? :disabled dis?
             :tab-index (if (and (= ok fk) (not dis?)) 0 -1)
             :data-state (if sel? "checked" "unchecked")}
      desc (assoc :aria-describedby (option-desc-id gid ok)))))

(defn valid-state?
  "Validates a state map against RadioGroupState."
  [state]
  (m/validate RadioGroupState state))
