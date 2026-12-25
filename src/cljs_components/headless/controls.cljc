(ns cljs-components.headless.controls
  "Pure .cljc specs, formatting, clamping, state, and ARIA for controls-panel."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def ControlType
  "Supported data-driven control kinds."
  [:enum :range :toggle :choice :text])

(def ControlSpec
  "Open Malli schema for a single control descriptor."
  [:map {:closed false}
   [:control/key :keyword]
   [:control/type ControlType]
   [:control/label :string]])

(def ControlsState
  "Open Malli schema for isolated controls-panel state."
  [:map {:closed false}
   [:controls/id :string]
   [:controls/params :map]
   [:controls/defaults :map]])

(defn control-dom-id
  "Deterministic DOM id for a control input or group."
  [group-id k]
  (let [ns-part (or (namespace k) "p")]
    (str (or group-id "ctrl") "-" ns-part "-" (name k))))

(defn step-decimals
  "Returns count of fractional digits encoded in step."
  [step]
  (let [s (str (or step 1))
        idx (str/index-of s ".")]
    (if idx (- (count s) idx 1) 0)))

(defn clamp-range
  "Clamps numeric v into [min-v, max-v] when bounds are numeric."
  [v min-v max-v]
  (let [n (if (number? v) (double v) (if (number? min-v) (double min-v) 0.0))
        lo (if (number? min-v) (double min-v) n)
        hi (if (number? max-v) (double max-v) n)]
    (max lo (min hi n))))

(defn- format-fixed
  [n decimals]
  (let [factor (Math/pow 10.0 decimals)
        scaled (double (Math/round (* (double n) factor)))
        rounded (/ scaled factor)]
    #?(:clj (format (str "%." decimals "f") rounded)
       :cljs (.toFixed (js/Number. rounded) decimals))))

(defn format-range-value
  "Formats a numeric slider value with step precision and optional unit."
  [val step unit]
  (let [n (if (number? val) (double val) 0.0)
        decimals (step-decimals step)
        num-str (if (pos? decimals)
                  (format-fixed n decimals)
                  (str (long (Math/round n))))]
    (if unit (str num-str unit) num-str)))

(defn parse-range-value
  "Parses raw DOM string into int or double, returning nil if invalid."
  [raw step min-v max-v]
  (let [s (str/trim (str (or raw "")))]
    (when-not (str/blank? s)
      (let [parsed #?(:clj (try
                              (let [n (Double/parseDouble s)]
                                (when (Double/isFinite n) n))
                              (catch Exception _ nil))
                      :cljs (let [n (js/Number s)]
                              (when (js/Number.isFinite n) n)))]
        (when (some? parsed)
          (let [clamped (clamp-range parsed min-v max-v)]
            (if (integer? step) (long (Math/round clamped)) clamped)))))))

(defn normalize-option
  "Normalizes a choice option (map or scalar) into {:value :label}."
  [opt]
  (if (map? opt)
    (let [{:keys [value label] opt-val :option/value opt-lbl :option/label} opt
          v (if (contains? opt :value) value opt-val)
          lbl (or label opt-lbl
                  (if (keyword? v) (name v) (str v)))]
      {:value v :label (str lbl)})
    {:value opt
     :label (if (keyword? opt) (name opt) (str opt))}))

(defn init-state
  "Constructs initial controls-panel state map from props."
  [{:controls/keys [id params defaults]}]
  (let [defs (or defaults params {})
        cur (or params defs)]
    {:controls/id (or id "cc-controls")
     :controls/params cur
     :controls/defaults defs}))

(defn set-param
  "Updates a single parameter value by key."
  [state k v]
  (assoc-in state [:controls/params k] v))

(defn reset-params
  "Restores :controls/params back to :controls/defaults."
  [{:controls/keys [defaults] :as state}]
  (assoc state :controls/params defaults))

(defn clamp-range-val
  "Clamps val into [min, max] from spec (defaulting to [0, 100])."
  [val spec]
  (let [{:control/keys [min max]} spec
        lo (if (some? min) min 0)
        hi (if (some? max) max 100)]
    (clamp-range (if (some? val) val lo) lo hi)))

(defn build-range-attrs
  "Builds native <input type=range> attributes with aria-valuetext."
  [input-id val spec]
  (let [{:control/keys [min max step unit disabled?]} spec
        lo (if (some? min) min 0)
        hi (if (some? max) max 100)
        st (if (some? step) step 1)
        cur (clamp-range-val val spec)]
    {:id input-id
     :type "range"
     :min lo
     :max hi
     :step st
     :value (str cur)
     :disabled (boolean disabled?)
     :aria-valuetext (format-range-value cur st unit)}))

(defn build-toggle-attrs
  "Builds accessible <input type=checkbox role=switch> attributes."
  [input-id val {:control/keys [disabled?]}]
  (let [checked? (boolean val)]
    {:id input-id
     :type "checkbox"
     :role "switch"
     :switch ""
     :checked checked?
     :aria-checked checked?
     :disabled (boolean disabled?)}))

(defn build-choice-btn-attrs
  "Builds toggle button attributes for a choice option."
  [current-val opt-val disabled?]
  {:type "button"
   :aria-pressed (= current-val opt-val)
   :disabled (boolean disabled?)})

(defn valid-state?
  "Validates state against ControlsState."
  [state]
  (m/validate ControlsState state))
