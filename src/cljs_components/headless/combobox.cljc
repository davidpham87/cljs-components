(ns cljs-components.headless.combobox
  "Pure .cljc combobox composing headless.text-input (IME) and roving."
  (:require [cljs-components.headless.roving :as roving]
            [cljs-components.headless.text-input :as ti]
            [clojure.string :as str]
            [malli.core :as m]))

(def SelectionMode
  "Supported combobox selection modes."
  [:enum :strict :free-solo])

(def ComboboxOption
  "Open Malli schema for a normalized combobox option."
  [:map {:closed false}
   [:option/id :string]
   [:option/value :any]
   [:option/label :string]
   [:option/disabled? :boolean]])

(def ComboboxState
  "Open Malli schema extending TextInputState for combobox state."
  [:map {:closed false}
   [:input/id :string]
   [:input/draft :string]
   [:input/composing? :boolean]
   [:input/valid? :boolean]
   [:combobox/open? :boolean]
   [:combobox/active-id :any]
   [:combobox/selection-mode SelectionMode]
   [:combobox/selected-value :any]
   [:combobox/last-external :any]])

(def ^:private roving-opts
  {:id-key :option/id
   :disabled-key :option/disabled?
   :orientation :vertical
   :wrap? true})

(defn listbox-id
  "Deterministic DOM id for the combobox listbox popup."
  [id]
  (str id "-listbox"))

(defn label-id
  "Deterministic DOM id for the combobox label."
  [id]
  (str id "-label"))

(defn error-id
  "Deterministic DOM id for the combobox error message."
  [id]
  (str id "-error"))

(defn option-dom-id
  "Deterministic DOM id for an option at index idx."
  [id idx]
  (str id "-option-" idx))

(defn- normalize-one
  [base-id idx opt]
  (if (map? opt)
    (let [{:option/keys [id label disabled?] opt-val :option/value
           :keys [value disabled] raw-lbl :label :as opt-m} opt
          v (if (contains? opt-m :option/value) opt-val value)
          lbl (or label raw-lbl (if (keyword? v) (name v) (str v)))
          dis? (boolean (or disabled? disabled))]
      (merge opt-m
             {:option/id (or id (option-dom-id base-id idx))
              :option/value v
              :option/label (str lbl)
              :option/disabled? dis?}))
    {:option/id (option-dom-id base-id idx)
     :option/value opt
     :option/label (if (keyword? opt) (name opt) (str opt))
     :option/disabled? false}))

(defn normalize-options
  "Normalizes primitive or map options with deterministic DOM IDs."
  ([options]
   (normalize-options "cc-combobox" options))
  ([base-id options]
   (vec (map-indexed #(normalize-one base-id %1 %2) (or options [])))))

(defn- find-by-id
  [options opt-id]
  (some (fn [{:option/keys [id] :as opt}] (when (= opt-id id) opt)) options))

(defn- find-by-value
  [options value]
  (some (fn [{opt-val :option/value :as opt}]
          (when (= value opt-val) opt))
        options))

(defn- selection-label
  [options value mode]
  (if-let [{:option/keys [label]} (find-by-value options value)]
    label
    (if (and (= :free-solo mode) (some? value))
      (str value)
      "")))

(defn filter-options
  "Filters normalized options by case-insensitive substring match."
  ([options query]
   (filter-options options query nil))
  ([options query filter-fn]
   (let [q (str/trim (str (or query "")))]
     (cond
       (fn? filter-fn) (vec (filter #(filter-fn % q) (or options [])))
       (str/blank? q) (vec (or options []))
       :else
       (let [needle (str/lower-case q)]
         (vec (filter (fn [{:option/keys [label]}]
                        (str/includes? (str/lower-case (str label)) needle))
                      (or options []))))))))

(defn- ti-props
  [{:combobox/keys [id] in-id :input/id :as props}]
  (assoc (or props {})
         :input/id (or id in-id "cc-combobox")
         :input/commit-on #{}))

(defn init-state
  "Constructs initial combobox state composing headless.text-input."
  [{:combobox/keys [id selection-mode options value default-value
                    default-open?]
    in-id :input/id :as props}]
  (let [mode (if (= :free-solo selection-mode) :free-solo :strict)
        cid (or id in-id "cc-combobox")
        opts (normalize-options cid options)
        sel-val (if (contains? props :combobox/value) value default-value)
        draft (selection-label opts sel-val mode)
        base (ti/init-state (assoc (ti-props props)
                                   :input/id cid :input/value draft))]
    (merge base {:combobox/open? (boolean default-open?)
                 :combobox/active-id nil
                 :combobox/selection-mode mode
                 :combobox/selected-value sel-val
                 :combobox/last-external value})))

(defn open-listbox
  "Opens the listbox and highlights the first enabled filtered option."
  ([state options]
   (open-listbox state options :first nil))
  ([{:input/keys [id draft] :as state} options pos filter-fn]
   (let [norm (normalize-options id options)
         filt (filter-options norm draft filter-fn)
         target (if (= :last pos)
                  (roving/last-enabled-id filt roving-opts)
                  (roving/first-enabled-id filt roving-opts))]
     (assoc state :combobox/open? true :combobox/active-id target))))

(defn close-listbox
  "Closes the listbox and clears the active descendant."
  [state]
  (assoc state :combobox/open? false :combobox/active-id nil))

(defn on-composition-start
  "Delegates IME compositionstart to headless.text-input."
  [state]
  (ti/on-composition-start state))

(defn- finish-draft-change
  [{:input/keys [id] :combobox/keys [selection-mode] :as s1}
   raw options {:combobox/keys [filter-fn]}]
  (let [norm (normalize-options id options)
        filt (filter-options norm raw filter-fn)
        first-id (roving/first-enabled-id filt roving-opts)
        free? (= :free-solo selection-mode)
        s2 (cond-> (assoc s1 :combobox/open? true
                          :combobox/active-id first-id)
             free? (assoc :combobox/selected-value raw
                          :input/committed-value raw))]
    {:state s2
     :effects (if free? [[:fx/emit-select raw]] [])}))

(defn on-input-change
  "Updates draft IME-safely, gating filtering/commit while composing."
  [state raw options props]
  (let [{:keys [state] :as result} (ti/on-change state raw (ti-props props))
        {:input/keys [composing?]} state]
    (if composing?
      {:state state :effects []}
      (finish-draft-change state (or raw "") options props))))

(defn- apply-external
  [{:input/keys [id] :combobox/keys [selection-mode] :as state} ext-val options]
  (let [norm (normalize-options id options)
        lbl (selection-label norm ext-val selection-mode)]
    (-> state
        (dissoc :input/pending-external :input/pending-external?
                :input/pre-comp-draft)
        (assoc :combobox/selected-value ext-val
               :combobox/last-external ext-val
               :input/draft lbl
               :input/value ext-val
               :input/committed-value ext-val
               :input/dirty? false
               :input/composing? false))))

(defn on-composition-end
  "Completes IME composition, applying stashed external value if unchanged."
  [{:input/keys [pre-comp-draft pending-external? pending-external dirty?]
    :as state} raw options props]
  (let [raw-str (or raw "")
        unchanged? (or (str/blank? raw-str) (= raw-str pre-comp-draft))]
    (if (and pending-external? (not dirty?) unchanged?)
      {:state (apply-external state pending-external options) :effects []}
      (let [base (dissoc state :input/pending-external
                         :input/pending-external? :input/pre-comp-draft)
            s0 (assoc base :input/composing? false)
            {{:input/keys [draft] :as new-state} :state}
            (ti/on-change s0 raw-str (ti-props props))]
        (finish-draft-change new-state draft options props)))))

(defn select-option
  "Selects an enabled option, sets draft to its label, and closes."
  [state {:option/keys [disabled? label] opt-val :option/value :as opt}]
  (if (or (nil? opt) disabled?)
    {:state state :effects []}
    {:state (assoc state
                   :input/draft label
                   :input/value opt-val
                   :input/committed-value opt-val
                   :input/dirty? false
                   :combobox/selected-value opt-val
                   :combobox/open? false
                   :combobox/active-id nil)
     :effects [[:fx/emit-select opt-val]]}))

(defn- ime-key?
  [{:input/keys [composing?]} {:keys [is-composing? key-code]}]
  (or composing? is-composing? (= 229 key-code)))

(defn- handle-enter
  [{:combobox/keys [active-id open? selection-mode]
    :input/keys [draft] :as state} filt]
  (let [{:option/keys [disabled?] :as active} (find-by-id filt active-id)]
    (cond
      (and open? active (not disabled?))
      (update (select-option state active) :effects
              #(vec (cons [:fx/prevent-default] %)))
      (= :free-solo selection-mode)
      {:state (assoc state
                     :combobox/selected-value draft
                     :input/committed-value draft
                     :combobox/open? false
                     :combobox/active-id nil)
       :effects [[:fx/prevent-default] [:fx/emit-select draft]]}
      :else {:state state :effects []})))

(defn- handle-arrow
  [{:combobox/keys [open? active-id] :as state} key-name options filter-fn filt]
  (if open?
    (let [nxt (roving/move filt active-id key-name roving-opts)]
      {:state (assoc state :combobox/active-id nxt)
       :effects [[:fx/prevent-default]]})
    (let [pos (if (= "ArrowUp" key-name) :last :first)]
      {:state (open-listbox state options pos filter-fn)
       :effects [[:fx/prevent-default]]})))

(defn clear
  "Clears draft and selected value, closes listbox, and focuses input."
  [{:input/keys [id] :as state}]
  {:state (assoc state
                 :input/draft ""
                 :input/value nil
                 :input/committed-value nil
                 :input/dirty? false
                 :combobox/selected-value nil
                 :combobox/open? false
                 :combobox/active-id nil)
   :effects [[:fx/emit-select nil]
             [:fx/focus-input id]]})

(defn- handle-escape
  [{:combobox/keys [open?] :as state} {:combobox/keys [clear-on-escape?]}]
  (cond
    open? {:state (close-listbox state) :effects [[:fx/prevent-default]]}
    clear-on-escape? (clear state)
    :else {:state state :effects []}))

(defn- with-pd-flag
  [res]
  (assoc res :prevent-default?
         (boolean (some #(= :fx/prevent-default (first %))
                        (:effects res)))))

(defn on-key-down
  "IME-safe keyboard handler for ArrowDown/Up, Home/End, Enter, Escape."
  [{:input/keys [id draft] :combobox/keys [open? active-id] :as state}
   key-evt options {:combobox/keys [filter-fn] :as props}]
  (let [k (:key key-evt)
        ffn filter-fn
        norm (normalize-options id options)
        filt (filter-options norm draft ffn)]
    (with-pd-flag
      (cond
        (ime-key? state key-evt) {:state state :effects []}
        (#{"ArrowDown" "ArrowUp"} k) (handle-arrow state k options ffn filt)
        (and open? (#{"Home" "End"} k))
        {:state (assoc state :combobox/active-id
                       (roving/move filt active-id k roving-opts))
         :effects [[:fx/prevent-default]]}
        (= "Enter" k) (handle-enter state filt)
        (= "Escape" k) (handle-escape state props)
        :else {:state state :effects []}))))

(defn on-focus
  "Marks input focused and optionally opens listbox on focus."
  [state options {:combobox/keys [open-on-focus? filter-fn]}]
  (let [s1 (ti/on-focus state)]
    (if open-on-focus?
      (open-listbox s1 options :first filter-fn)
      s1)))

(defn on-blur
  "Blurs input, closes listbox, and enforces :strict draft revert."
  [state options props]
  (let [{{:input/keys [id] :as blurred-state} :state}
        (ti/on-blur state (ti-props props))
        norm (normalize-options id options)
        {:combobox/keys [selection-mode selected-value]
         :input/keys [draft] :as s1} (close-listbox blurred-state)]
    (if (= :free-solo selection-mode)
      {:state (assoc s1 :combobox/selected-value draft
                     :input/committed-value draft)
       :effects [[:fx/emit-select draft]]}
      (let [lbl (selection-label norm selected-value :strict)]
        {:state (assoc s1 :input/draft lbl :input/dirty? false)
         :effects []}))))

(defn reconcile-external
  "Syncs controlled :combobox/value; stashes pending update during IME."
  [{:combobox/keys [last-external] :input/keys [composing?] :as state}
   ext-val options]
  (cond
    (= ext-val last-external) state
    composing?
    (assoc state
           :combobox/last-external ext-val
           :input/pending-external ext-val
           :input/pending-external? true)
    :else
    (apply-external state ext-val options)))

(defn- optional-input-attrs
  [{:input/keys [id valid? errors] :combobox/keys [open? active-id]}
   {:combobox/keys [placeholder aria-label]}]
  (cond-> {}
    (and (boolean open?) active-id) (assoc :aria-activedescendant active-id)
    placeholder (assoc :placeholder placeholder)
    aria-label (assoc :aria-label aria-label)
    (and (not valid?) (seq errors)) (assoc :aria-describedby (error-id id))))

(defn build-input-attrs
  "Builds WAI-ARIA role=combobox attributes linked to listbox popup."
  [{:input/keys [id draft valid?] :combobox/keys [open?] :as state}
   {:combobox/keys [disabled?] :as props}]
  (let [base {:id id
              :type "text"
              :role "combobox"
              :aria-autocomplete "list"
              :aria-expanded (boolean open?)
              :aria-controls (listbox-id id)
              :value draft
              :autoComplete "off"
              :aria-invalid (if valid? "false" "true")
              :disabled (boolean disabled?)}]
    (merge base (optional-input-attrs state props))))

(defn build-listbox-attrs
  "Builds WAI-ARIA role=listbox popup attributes."
  [{:input/keys [id] :combobox/keys [open?]} {:combobox/keys [label]}]
  (let [is-open? (boolean open?)]
    (cond-> {:id (listbox-id id)
             :role "listbox"
             :data-state (if is-open? "open" "closed")}
      (not is-open?) (assoc :hidden true)
      label (assoc :aria-labelledby (label-id id)))))

(defn build-option-attrs
  "Builds WAI-ARIA role=option attributes."
  [{:combobox/keys [active-id selected-value]}
   {:option/keys [id disabled?] opt-val :option/value}]
  (let [dis? (boolean disabled?)
        active? (= id active-id)
        sel? (= opt-val selected-value)]
    (cond-> {:id id
             :role "option"
             :aria-selected (boolean sel?)
             :data-state (cond dis? "disabled"
                               active? "active"
                               sel? "selected"
                               :else "idle")}
      dis? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against ComboboxState."
  [state]
  (m/validate ComboboxState state))
