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
    (let [v (if (contains? opt :option/value)
              (:option/value opt)
              (:value opt))
          lbl (or (:option/label opt)
                  (:label opt)
                  (if (keyword? v) (name v) (str v)))
          dis? (boolean (or (:option/disabled? opt) (:disabled opt)))]
      (merge opt
             {:option/id (or (:option/id opt) (option-dom-id base-id idx))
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
  (some #(when (= opt-id (:option/id %)) %) options))

(defn- find-by-value
  [options value]
  (some #(when (= value (:option/value %)) %) options))

(defn- selection-label
  [options value mode]
  (if-let [opt (find-by-value options value)]
    (:option/label opt)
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
         (vec (filter #(str/includes?
                        (str/lower-case (str (:option/label %)))
                        needle)
                      (or options []))))))))

(defn- ti-props
  [props]
  (assoc (or props {})
         :input/id (or (:combobox/id props) (:input/id props) "cc-combobox")
         :input/commit-on #{}))

(defn init-state
  "Constructs initial combobox state composing headless.text-input."
  [props]
  (let [mode (if (= :free-solo (:combobox/selection-mode props))
               :free-solo :strict)
        id (or (:combobox/id props) (:input/id props) "cc-combobox")
        opts (normalize-options id (:combobox/options props))
        sel-val (if (contains? props :combobox/value)
                  (:combobox/value props)
                  (:combobox/default-value props))
        draft (selection-label opts sel-val mode)
        base (ti/init-state (assoc (ti-props props)
                                   :input/id id :input/value draft))]
    (merge base {:combobox/open? (boolean (:combobox/default-open? props))
                 :combobox/active-id nil
                 :combobox/selection-mode mode
                 :combobox/selected-value sel-val
                 :combobox/last-external (:combobox/value props)})))

(defn open-listbox
  "Opens the listbox and highlights the first enabled filtered option."
  ([state options]
   (open-listbox state options :first nil))
  ([state options pos filter-fn]
   (let [norm (normalize-options (:input/id state) options)
         filt (filter-options norm (:input/draft state) filter-fn)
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
  [s1 raw options props]
  (let [norm (normalize-options (:input/id s1) options)
        filt (filter-options norm raw (:combobox/filter-fn props))
        first-id (roving/first-enabled-id filt roving-opts)
        free? (= :free-solo (:combobox/selection-mode s1))
        s2 (cond-> (assoc s1 :combobox/open? true
                          :combobox/active-id first-id)
             free? (assoc :combobox/selected-value raw
                          :input/committed-value raw))]
    {:state s2
     :effects (if free? [[:fx/emit-select raw]] [])}))

(defn on-input-change
  "Updates draft IME-safely, gating filtering/commit while composing."
  [state raw options props]
  (let [{:keys [state]} (ti/on-change state raw (ti-props props))]
    (if (:input/composing? state)
      {:state state :effects []}
      (finish-draft-change state (or raw "") options props))))

(defn- apply-external
  [state ext-val options]
  (let [norm (normalize-options (:input/id state) options)
        lbl (selection-label norm ext-val (:combobox/selection-mode state))]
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
  [state raw options props]
  (let [raw-str (or raw "")
        pre (:input/pre-comp-draft state)
        pending? (:input/pending-external? state)
        ext (:input/pending-external state)
        unchanged? (or (str/blank? raw-str) (= raw-str pre))]
    (if (and pending? (not (:input/dirty? state)) unchanged?)
      {:state (apply-external state ext options) :effects []}
      (let [base (dissoc state :input/pending-external
                         :input/pending-external? :input/pre-comp-draft)
            s0 (assoc base :input/composing? false)
            {:keys [state]} (ti/on-change s0 raw-str (ti-props props))]
        (finish-draft-change state (:input/draft state) options props)))))

(defn select-option
  "Selects an enabled option, sets draft to its label, and closes."
  [state opt]
  (if (or (nil? opt) (:option/disabled? opt))
    {:state state :effects []}
    (let [val (:option/value opt)
          lbl (:option/label opt)]
      {:state (assoc state
                     :input/draft lbl
                     :input/value val
                     :input/committed-value val
                     :input/dirty? false
                     :combobox/selected-value val
                     :combobox/open? false
                     :combobox/active-id nil)
       :effects [[:fx/emit-select val]]})))

(defn- ime-key?
  [state key-evt]
  (or (:input/composing? state)
      (:is-composing? key-evt)
      (= 229 (:key-code key-evt))))

(defn- handle-enter
  [state filt]
  (let [active (find-by-id filt (:combobox/active-id state))]
    (cond
      (and (:combobox/open? state) active (not (:option/disabled? active)))
      (update (select-option state active) :effects
              #(vec (cons [:fx/prevent-default] %)))
      (= :free-solo (:combobox/selection-mode state))
      (let [d (:input/draft state)]
        {:state (assoc state
                       :combobox/selected-value d
                       :input/committed-value d
                       :combobox/open? false
                       :combobox/active-id nil)
         :effects [[:fx/prevent-default] [:fx/emit-select d]]})
      :else {:state state :effects []})))

(defn- handle-arrow
  [state key-name options filter-fn filt]
  (if (:combobox/open? state)
    (let [nxt (roving/move filt (:combobox/active-id state)
                           key-name roving-opts)]
      {:state (assoc state :combobox/active-id nxt)
       :effects [[:fx/prevent-default]]})
    (let [pos (if (= "ArrowUp" key-name) :last :first)]
      {:state (open-listbox state options pos filter-fn)
       :effects [[:fx/prevent-default]]})))

(defn clear
  "Clears draft and selected value, closes listbox, and focuses input."
  [state]
  {:state (assoc state
                 :input/draft ""
                 :input/value nil
                 :input/committed-value nil
                 :input/dirty? false
                 :combobox/selected-value nil
                 :combobox/open? false
                 :combobox/active-id nil)
   :effects [[:fx/emit-select nil]
             [:fx/focus-input (:input/id state)]]})

(defn- handle-escape
  [state props]
  (cond
    (:combobox/open? state)
    {:state (close-listbox state) :effects [[:fx/prevent-default]]}
    (:combobox/clear-on-escape? props) (clear state)
    :else {:state state :effects []}))

(defn- with-pd-flag
  [res]
  (assoc res :prevent-default?
         (boolean (some #(= :fx/prevent-default (first %))
                        (:effects res)))))

(defn on-key-down
  "IME-safe keyboard handler for ArrowDown/Up, Home/End, Enter, Escape."
  [state key-evt options props]
  (let [k (:key key-evt)
        ffn (:combobox/filter-fn props)
        norm (normalize-options (:input/id state) options)
        filt (filter-options norm (:input/draft state) ffn)]
    (with-pd-flag
      (cond
        (ime-key? state key-evt) {:state state :effects []}
        (#{"ArrowDown" "ArrowUp"} k) (handle-arrow state k options ffn filt)
        (and (:combobox/open? state) (#{"Home" "End"} k))
        {:state (assoc state :combobox/active-id
                       (roving/move filt (:combobox/active-id state)
                                    k roving-opts))
         :effects [[:fx/prevent-default]]}
        (= "Enter" k) (handle-enter state filt)
        (= "Escape" k) (handle-escape state props)
        :else {:state state :effects []}))))

(defn on-focus
  "Marks input focused and optionally opens listbox on focus."
  [state options props]
  (let [s1 (ti/on-focus state)]
    (if (:combobox/open-on-focus? props)
      (open-listbox s1 options :first (:combobox/filter-fn props))
      s1)))

(defn on-blur
  "Blurs input, closes listbox, and enforces :strict draft revert."
  [state options props]
  (let [{:keys [state]} (ti/on-blur state (ti-props props))
        norm (normalize-options (:input/id state) options)
        s1 (close-listbox state)]
    (if (= :free-solo (:combobox/selection-mode s1))
      (let [d (:input/draft s1)]
        {:state (assoc s1 :combobox/selected-value d
                       :input/committed-value d)
         :effects [[:fx/emit-select d]]})
      (let [lbl (selection-label norm (:combobox/selected-value s1) :strict)]
        {:state (assoc s1 :input/draft lbl :input/dirty? false)
         :effects []}))))

(defn reconcile-external
  "Syncs controlled :combobox/value; stashes pending update during IME."
  [state ext-val options]
  (cond
    (= ext-val (:combobox/last-external state)) state
    (:input/composing? state)
    (assoc state
           :combobox/last-external ext-val
           :input/pending-external ext-val
           :input/pending-external? true)
    :else
    (apply-external state ext-val options)))

(defn- optional-input-attrs
  [state props]
  (let [id (:input/id state)
        open? (boolean (:combobox/open? state))
        active (:combobox/active-id state)
        valid? (:input/valid? state)]
    (cond-> {}
      (and open? active) (assoc :aria-activedescendant active)
      (:combobox/placeholder props)
      (assoc :placeholder (:combobox/placeholder props))
      (:combobox/aria-label props)
      (assoc :aria-label (:combobox/aria-label props))
      (and (not valid?) (seq (:input/errors state)))
      (assoc :aria-describedby (error-id id)))))

(defn build-input-attrs
  "Builds WAI-ARIA role=combobox attributes linked to listbox popup."
  [state props]
  (let [id (:input/id state)
        open? (boolean (:combobox/open? state))
        base {:id id
              :type "text"
              :role "combobox"
              :aria-autocomplete "list"
              :aria-expanded open?
              :aria-controls (listbox-id id)
              :value (:input/draft state)
              :autoComplete "off"
              :aria-invalid (if (:input/valid? state) "false" "true")
              :disabled (boolean (:combobox/disabled? props))}]
    (merge base (optional-input-attrs state props))))

(defn build-listbox-attrs
  "Builds WAI-ARIA role=listbox popup attributes."
  [state props]
  (let [id (:input/id state)
        open? (boolean (:combobox/open? state))]
    (cond-> {:id (listbox-id id)
             :role "listbox"
             :data-state (if open? "open" "closed")}
      (not open?) (assoc :hidden true)
      (:combobox/label props) (assoc :aria-labelledby (label-id id)))))

(defn build-option-attrs
  "Builds WAI-ARIA role=option attributes."
  [state opt]
  (let [dis? (boolean (:option/disabled? opt))
        active? (= (:option/id opt) (:combobox/active-id state))
        sel? (= (:option/value opt) (:combobox/selected-value state))]
    (cond-> {:id (:option/id opt)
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
