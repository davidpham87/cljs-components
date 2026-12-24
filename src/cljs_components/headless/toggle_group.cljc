(ns cljs-components.headless.toggle-group
  "Pure .cljc segmented toggle-group composing headless.roving with RTL."
  (:require [cljs-components.headless.roving :as roving]
            [malli.core :as m]))

(def ToggleGroupState
  "Open Malli schema for a headless toggle-group instance."
  [:map {:closed false}
   [:toggle-group/id :string]
   [:toggle-group/type [:enum :single :multiple]]
   [:toggle-group/value :any]
   [:toggle-group/focused-key [:maybe :string]]
   [:toggle-group/last-external :any]])

(defn encode-key
  "Encodes any option value into a non-nil collision-free string key."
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

(defn normalize-option
  "Normalizes a primitive or map option into canonical :option/* shape."
  [opt]
  (if (map? opt)
    (let [{:option/keys [label disabled?] opt-val :option/value
           plain-val :value plain-label :label plain-dis :disabled} opt
          v (if (contains? opt :option/value) opt-val plain-val)
          lbl (or label plain-label (if (keyword? v) (name v) (str v)))
          dis? (boolean (or disabled? plain-dis))]
      {:option/value v :option/key (encode-key v)
       :option/label (str lbl) :option/disabled? dis?})
    {:option/value opt :option/key (encode-key opt)
     :option/label (if (keyword? opt) (name opt) (str opt))
     :option/disabled? false}))

(defn normalize-options
  "Normalizes a sequence of toggle-group options."
  [options]
  (mapv normalize-option (or options [])))

(defn option-dom-id
  "Deterministic DOM id for a toggle-group button."
  [group-id opt-key]
  (str group-id "-item-" (hash opt-key)))

(defn- roving-cfg
  [{:toggle-group/keys [orientation]}]
  {:id-key :option/key
   :disabled-key :option/disabled?
   :orientation (or orientation :horizontal)
   :wrap? true})

(defn- normalize-value
  [tg-type raw]
  (if (= :multiple tg-type)
    (vec (distinct (or raw [])))
    raw))

(defn selected?
  "Returns true when opt-val is selected in the current group state."
  [{tg-type :toggle-group/type tg-val :toggle-group/value} opt-val]
  (if (= :multiple tg-type)
    (boolean (some #{opt-val} tg-val))
    (= opt-val tg-val)))

(defn init-state
  "Constructs initial toggle-group state from props."
  [{:toggle-group/keys [id options value default-value]
    tg-type :toggle-group/type :as props}]
  (let [eff-type (if (= :multiple tg-type) :multiple :single)
        norm (normalize-options options)
        raw (if (contains? props :toggle-group/value) value default-value)
        cfg (roving-cfg props)]
    {:toggle-group/id (or id "cc-toggle-group")
     :toggle-group/type eff-type
     :toggle-group/value (normalize-value eff-type raw)
     :toggle-group/focused-key (roving/first-enabled-id norm cfg)
     :toggle-group/last-external value}))

(defn- find-by-key
  [norm-opts k]
  (some (fn [{:option/keys [key] :as opt}] (when (= k key) opt)) norm-opts))

(defn toggle-key
  "Toggles or selects an enabled option by its encoded :option/key."
  [{tg-type :toggle-group/type tg-val :toggle-group/value :as state}
   norm-opts opt-key]
  (let [{:option/keys [disabled? value] :as match}
        (find-by-key norm-opts opt-key)]
    (if (or (nil? match) disabled?)
      state
      (let [nxt (if (= :multiple tg-type)
                  (let [cur (vec (or tg-val []))]
                    (if (some #{value} cur)
                      (vec (remove #{value} cur))
                      (conj cur value)))
                  value)]
        (assoc state
               :toggle-group/value nxt
               :toggle-group/focused-key opt-key)))))

(defn reconcile-external
  "Syncs external :toggle-group/value changes into state."
  [{:toggle-group/keys [last-external] tg-type :toggle-group/type :as state}
   ext-val]
  (if (= ext-val last-external)
    state
    (assoc state
           :toggle-group/value (normalize-value tg-type ext-val)
           :toggle-group/last-external ext-val)))

(defn- map-rtl-key
  [key-name dir orientation]
  (if (and (= :rtl dir) (not= :vertical orientation))
    (case key-name
      "ArrowLeft" "ArrowRight"
      "ArrowRight" "ArrowLeft"
      key-name)
    key-name))

(defn on-key-down
  "Pure roving handler with RTL reversal; returns {:state :focus-key ...}."
  [{:toggle-group/keys [focused-key] tg-type :toggle-group/type :as state}
   norm-opts key-name {:toggle-group/keys [dir] :as props}]
  (let [cfg (roving-cfg props)
        eff-key (map-rtl-key key-name dir (:orientation cfg))
        cur (or focused-key (roving/first-enabled-id norm-opts cfg))
        target (roving/move norm-opts cur eff-key cfg)]
    (cond
      target
      (let [s1 (assoc state :toggle-group/focused-key target)
            s2 (if (= :single tg-type) (toggle-key s1 norm-opts target) s1)]
        {:state s2 :focus-key target :prevent-default? true})
      (#{"Enter" " "} key-name)
      {:state (if cur (toggle-key state norm-opts cur) state)
       :focus-key cur :prevent-default? true}
      :else {:state state :focus-key nil :prevent-default? false})))

(defn build-group-attrs
  "Builds container attributes: radiogroup (:single) or group (:multiple)."
  [{:toggle-group/keys [id] tg-type :toggle-group/type}
   {:toggle-group/keys [orientation dir aria-label]}]
  (let [orient (if (= :vertical orientation) "vertical" "horizontal")
        dir-str (if (= :rtl dir) "rtl" "ltr")]
    (cond-> {:id id
             :role (if (= :multiple tg-type) "group" "radiogroup")
             :dir dir-str
             :data-orientation orient}
      aria-label (assoc :aria-label aria-label))))

(defn build-item-attrs
  "Builds button attributes with roving tabindex and checked/pressed state."
  [{:toggle-group/keys [id focused-key] tg-type :toggle-group/type :as state}
   norm-opts
   {ok :option/key opt-val :option/value opt-dis? :option/disabled?}
   {grp-dis? :toggle-group/disabled? :as props}]
  (let [sel? (selected? state opt-val)
        dis? (boolean (or grp-dis? opt-dis?))
        fk (or focused-key
               (roving/first-enabled-id norm-opts (roving-cfg props)))
        base {:id (option-dom-id id ok)
              :type "button" :disabled dis?
              :tab-index (if (and (= ok fk) (not dis?)) 0 -1)
              :data-state (if sel? "on" "off")}]
    (if (= :multiple tg-type)
      (assoc base :aria-pressed sel?)
      (assoc base :role "radio" :aria-checked sel?))))

(defn valid-state?
  "Validates a state map against ToggleGroupState."
  [state]
  (m/validate ToggleGroupState state))
