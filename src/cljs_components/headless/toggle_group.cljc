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
    (let [v (if (contains? opt :option/value) (:option/value opt) (:value opt))
          lbl (or (:option/label opt) (:label opt)
                  (if (keyword? v) (name v) (str v)))
          dis? (boolean (or (:option/disabled? opt) (:disabled opt)))]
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
  [props]
  {:id-key :option/key
   :disabled-key :option/disabled?
   :orientation (or (:toggle-group/orientation props) :horizontal)
   :wrap? true})

(defn- normalize-value
  [tg-type raw]
  (if (= :multiple tg-type)
    (vec (distinct (or raw [])))
    raw))

(defn selected?
  "Returns true when opt-val is selected in the current group state."
  [state opt-val]
  (if (= :multiple (:toggle-group/type state))
    (boolean (some #{opt-val} (:toggle-group/value state)))
    (= opt-val (:toggle-group/value state))))

(defn init-state
  "Constructs initial toggle-group state from props."
  [props]
  (let [tg-type (if (= :multiple (:toggle-group/type props)) :multiple :single)
        norm (normalize-options (:toggle-group/options props))
        raw (if (contains? props :toggle-group/value)
              (:toggle-group/value props)
              (:toggle-group/default-value props))
        val (normalize-value tg-type raw)
        cfg (roving-cfg props)
        fk (roving/first-enabled-id norm cfg)]
    {:toggle-group/id (or (:toggle-group/id props) "cc-toggle-group")
     :toggle-group/type tg-type
     :toggle-group/value val
     :toggle-group/focused-key fk
     :toggle-group/last-external (:toggle-group/value props)}))

(defn- find-by-key
  [norm-opts k]
  (some #(when (= k (:option/key %)) %) norm-opts))

(defn toggle-key
  "Toggles or selects an enabled option by its encoded :option/key."
  [state norm-opts opt-key]
  (let [match (find-by-key norm-opts opt-key)]
    (if (or (nil? match) (:option/disabled? match))
      state
      (let [v (:option/value match)
            nxt (if (= :multiple (:toggle-group/type state))
                  (let [cur (vec (or (:toggle-group/value state) []))]
                    (if (some #{v} cur)
                      (vec (remove #{v} cur))
                      (conj cur v)))
                  v)]
        (assoc state
               :toggle-group/value nxt
               :toggle-group/focused-key opt-key)))))

(defn reconcile-external
  "Syncs external :toggle-group/value changes into state."
  [state ext-val]
  (if (= ext-val (:toggle-group/last-external state))
    state
    (assoc state
           :toggle-group/value (normalize-value (:toggle-group/type state)
                                                ext-val)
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
  [state norm-opts key-name props]
  (let [cfg (roving-cfg props)
        dir (:toggle-group/dir props)
        eff-key (map-rtl-key key-name dir (:orientation cfg))
        cur (or (:toggle-group/focused-key state)
                (roving/first-enabled-id norm-opts cfg))
        target (roving/move norm-opts cur eff-key cfg)]
    (cond
      target
      (let [s1 (assoc state :toggle-group/focused-key target)
            s2 (if (= :single (:toggle-group/type state))
                 (toggle-key s1 norm-opts target)
                 s1)]
        {:state s2 :focus-key target :prevent-default? true})
      (#{"Enter" " "} key-name)
      {:state (if cur (toggle-key state norm-opts cur) state)
       :focus-key cur :prevent-default? true}
      :else {:state state :focus-key nil :prevent-default? false})))

(defn build-group-attrs
  "Builds container attributes: radiogroup (:single) or group (:multiple)."
  [state props]
  (let [orient (if (= :vertical (:toggle-group/orientation props))
                 "vertical" "horizontal")
        dir (if (= :rtl (:toggle-group/dir props)) "rtl" "ltr")]
    (cond-> {:id (:toggle-group/id state)
             :role (if (= :multiple (:toggle-group/type state))
                     "group" "radiogroup")
             :dir dir
             :data-orientation orient}
      (:toggle-group/aria-label props)
      (assoc :aria-label (:toggle-group/aria-label props)))))

(defn build-item-attrs
  "Builds button attributes with roving tabindex and checked/pressed state."
  [state norm-opts opt props]
  (let [ok (:option/key opt)
        sel? (selected? state (:option/value opt))
        dis? (boolean (or (:toggle-group/disabled? props)
                          (:option/disabled? opt)))
        cfg (roving-cfg props)
        fk (or (:toggle-group/focused-key state)
               (roving/first-enabled-id norm-opts cfg))
        base {:id (option-dom-id (:toggle-group/id state) ok)
              :type "button" :disabled dis?
              :tab-index (if (and (= ok fk) (not dis?)) 0 -1)
              :data-state (if sel? "on" "off")}]
    (if (= :multiple (:toggle-group/type state))
      (assoc base :aria-pressed sel?)
      (assoc base :role "radio" :aria-checked sel?))))

(defn valid-state?
  "Validates a state map against ToggleGroupState."
  [state]
  (m/validate ToggleGroupState state))
