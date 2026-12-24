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
  [{:option/keys [label disabled? description]
    opt-val :option/value
    plain-val :value plain-label :label plain-dis :disabled
    plain-desc :description :as opt}]
  (let [v (if (contains? opt :option/value) opt-val plain-val)
        lbl (or label plain-label (if (keyword? v) (name v) (str v)))
        dis? (boolean (or disabled? plain-dis))
        desc (or description plain-desc)]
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
  (some (fn [{:option/keys [key] :as opt}] (when (= k key) opt)) norm-opts))

(defn- find-by-value
  [norm-opts v]
  (find-by-key norm-opts (encode-key v)))

(defn- resolve-focus-key
  [norm-opts sel-key]
  (if (and sel-key (some #{sel-key} (roving/enabled-ids norm-opts roving-opts)))
    sel-key
    (roving/first-enabled-id norm-opts roving-opts)))

(defn init-state
  "Constructs initial radio-group state from props."
  [{:radio-group/keys [id options value default-value error] :as props}]
  (let [opts (normalize-options options)
        has-val? (contains? props :radio-group/value)
        init-v (if has-val? value default-value)
        has-init? (or has-val? (contains? props :radio-group/default-value))
        {:option/keys [key value] :as match}
        (when has-init? (find-by-value opts init-v))
        sel-k key
        errs (error->vec error)]
    {:radio-group/id (or id "cc-radio-group")
     :radio-group/value value
     :radio-group/selected-key sel-k
     :radio-group/focused-key (resolve-focus-key opts sel-k)
     :radio-group/last-external (when has-val? value)
     :radio-group/valid? (empty? errs)
     :radio-group/errors errs}))

(defn select-key
  "Selects an enabled option by its encoded :option/key."
  [state norm-opts opt-key]
  (let [{:option/keys [disabled? value] :as match}
        (find-by-key norm-opts opt-key)]
    (if (and match (not disabled?))
      (assoc state
             :radio-group/value value
             :radio-group/selected-key opt-key
             :radio-group/focused-key opt-key)
      state)))

(defn select-value
  "Selects an enabled option by its Clojure value."
  [state norm-opts opt-val]
  (select-key state norm-opts (encode-key opt-val)))

(defn reconcile-external
  "Syncs external :radio-group/value changes into state."
  [{:radio-group/keys [last-external] :as state} norm-opts ext-val]
  (if (= ext-val last-external)
    state
    (let [{sel-k :option/key opt-v :option/value}
          (find-by-value norm-opts ext-val)]
      (assoc state
             :radio-group/value opt-v
             :radio-group/selected-key sel-k
             :radio-group/focused-key (resolve-focus-key norm-opts sel-k)
             :radio-group/last-external ext-val))))

(defn reconcile-error
  "Updates validity and errors when external :radio-group/error moves."
  [{:radio-group/keys [errors valid?] :as state} err]
  (let [errs (error->vec err)
        v? (empty? errs)]
    (if (and (= errs errors) (= v? valid?))
      state
      (assoc state
             :radio-group/valid? v?
             :radio-group/errors errs))))

(defn on-key-down
  "Pure roving keyboard handler; arrows wrap & select, Space selects."
  [{:radio-group/keys [focused-key selected-key] :as state} norm-opts key-name]
  (let [cur (or focused-key selected-key)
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
  [{:radio-group/keys [id valid? errors]} {:radio-group/keys [helper]}]
  (let [show-err? (and (false? valid?) (seq errors))
        ids (cond-> []
              (and helper (not (str/blank? (str helper)))) (conj (helper-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn build-group-attrs
  "Builds WAI-ARIA <fieldset role='radiogroup'> attribute map."
  [{:radio-group/keys [id valid?] :as state}
   {:radio-group/keys [orientation disabled? required? aria-label] :as props}]
  (let [desc (group-described-by state props)
        orient (if (= :horizontal orientation) "horizontal" "vertical")
        base {:id id
              :role "radiogroup"
              :disabled (boolean disabled?)
              :aria-orientation orient
              :aria-invalid (if (false? valid?) "true" "false")}]
    (cond-> base
      desc (assoc :aria-describedby desc)
      required? (assoc :aria-required "true")
      aria-label (assoc :aria-label aria-label))))

(defn- radio-disabled?
  [{opt-dis? :option/disabled?} {grp-dis? :radio-group/disabled?}]
  (boolean (or grp-dis? opt-dis?)))

(defn build-radio-attrs
  "Builds WAI-ARIA <input type='radio'> attributes with roving tabindex."
  [{gid :radio-group/id sel-k :radio-group/selected-key
    focus-k :radio-group/focused-key}
   norm-opts
   {ok :option/key desc :option/description :as opt}
   {grp-name :radio-group/name :as props}]
  (let [sel? (= ok sel-k)
        fk (resolve-focus-key norm-opts (or sel-k focus-k))
        dis? (radio-disabled? opt props)]
    (cond-> {:id (option-dom-id gid ok) :type "radio"
             :name (or grp-name gid) :value ok
             :checked sel? :disabled dis?
             :tab-index (if (and (= ok fk) (not dis?)) 0 -1)
             :data-state (if sel? "checked" "unchecked")}
      desc (assoc :aria-describedby (option-desc-id gid ok)))))

(defn valid-state?
  "Validates a state map against RadioGroupState."
  [state]
  (m/validate RadioGroupState state))
