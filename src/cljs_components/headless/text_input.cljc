(ns cljs-components.headless.text-input
  "Pure .cljc state machine, validation, IME guards, and ARIA attrs."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def ValidationError
  "Open Malli schema for a structured field validation error."
  [:map {:closed false}
   [:error/code :keyword]
   [:error/message :string]])

(def InputType
  "Supported logical input types for the unified text input family."
  [:enum :text :search :email :url :tel :date :password :number
   :textarea :code])

(def TextInputProps
  "Open Malli schema for text input configuration props."
  [:map {:closed false}
   [:input/id {:optional true} :string]
   [:input/type {:optional true} InputType]
   [:input/commit-on {:optional true}
    [:set [:enum :change :blur :enter :mod-enter]]]
   [:input/validate-on {:optional true}
    [:enum :change :blur :submit :touched]]
   [:input/debounce-ms {:optional true} [:int {:min 0}]]
   [:input/max-length {:optional true} [:int {:min 1}]]
   [:input/required? {:optional true} :boolean]
   [:input/disabled? {:optional true} :boolean]
   [:input/read-only? {:optional true} :boolean]
   [:input/clear-on-escape? {:optional true} :boolean]
   [:input/parse {:optional true} fn?]
   [:input/format {:optional true} fn?]
   [:input/validate {:optional true} fn?]
   [:skin {:optional true} :keyword]
   [:slots {:optional true} [:map-of :keyword :string]]])

(def TextInputState
  "Open Malli schema for the headless text input state map."
  [:map {:closed false}
   [:input/id :string]
   [:input/draft :string]
   [:input/dirty? :boolean]
   [:input/focused? :boolean]
   [:input/composing? :boolean]
   [:input/touched? :boolean]
   [:input/password-shown? :boolean]
   [:input/valid? :boolean]
   [:input/errors [:vector ValidationError]]])

(def ^:private number-re
  #"^[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?$")

(defn- parse-double-portable
  [s]
  #?(:clj (Double/parseDouble s)
     :cljs (js/parseFloat s)))

(defn format-value
  "Formats a domain value into a DOM draft string."
  [value {:input/keys [format]}]
  (if format
    (str (or (format value) ""))
    (if (nil? value) "" (str value))))

(defn parse-number
  "Parses a numeric draft string into {:ok true :value n} or error."
  [raw]
  (let [trimmed (str/trim (or raw ""))]
    (cond
      (str/blank? trimmed) {:ok true :value nil}
      (re-matches number-re trimmed)
      {:ok true :value (parse-double-portable trimmed)}
      :else
      {:ok false
       :error {:error/code :invalid-number
               :error/message "Enter a valid number."}})))

(defn parse-raw
  "Parses raw DOM text using :input/parse, :number rules, or passthrough."
  [raw {:input/keys [parse] input-type :input/type}]
  (cond
    parse (parse raw)
    (= :number input-type) (parse-number raw)
    :else {:ok true :value (or raw "")}))

(defn- normalize-errors
  [res]
  (cond
    (nil? res) []
    (vector? res) (vec (filter map? res))
    (sequential? res) (vec (filter map? res))
    (map? res) [res]
    (string? res) [{:error/code :invalid :error/message res}]
    :else []))

(defn- builtin-errors
  [raw {:input/keys [required? max-length]}]
  (let [req-err (when (and required? (str/blank? raw))
                  {:error/code :required
                   :error/message "This field is required."})
        len-err (when (and max-length (> (count (or raw "")) max-length))
                  {:error/code :max-length
                   :error/message (str "Use at most " max-length
                                       " characters.")})]
    (vec (remove nil? [req-err len-err]))))

(defn run-validation
  "Runs parse, required, max-length, and custom :input/validate checks."
  [raw {:keys [ok value error] :as parsed} {:input/keys [validate] :as props}]
  (let [parse-err (when-not ok [error])
        base-errs (concat (or parse-err []) (builtin-errors raw props))
        custom-errs (when (and validate ok)
                      (normalize-errors (validate value raw)))
        errs (vec (concat base-errs (or custom-errs [])))]
    {:errors errs :valid? (empty? errs)}))

(defn should-validate?
  "True when validation should execute for the given trigger event."
  [{:input/keys [touched?]} {:input/keys [validate-on]} trigger]
  (let [policy (or validate-on :blur)]
    (case trigger
      :submit true
      :blur (boolean (#{:blur :touched :change} policy))
      :change (or (= policy :change)
                  (and (= policy :touched) touched?))
      false)))

(defn helper-id
  "Deterministic DOM id for the field helper hint element."
  [id]
  (str id "-helper"))

(defn error-id
  "Deterministic DOM id for the field error message element."
  [id]
  (str id "-error"))

(defn counter-id
  "Deterministic DOM id for the live character counter element."
  [id]
  (str id "-counter"))

(defn described-by
  "Builds aria-describedby: helper, counter, and error ONLY while invalid."
  [{:input/keys [id valid? errors]} {:input/keys [helper show-counter?]}]
  (let [show-err? (and (not valid?) (seq errors))
        ids (cond-> []
              (not (str/blank? helper)) (conj (helper-id id))
              show-counter? (conj (counter-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn init-state
  "Constructs the initial headless state map from props."
  [{:input/keys [id error disabled? read-only?] init-val :input/value
    :as props}]
  (let [init-errs (normalize-errors error)]
    {:input/id (or id "cc-input")
     :input/draft (format-value init-val props)
     :input/value init-val
     :input/committed-value init-val
     :input/last-external init-val
     :input/focused? false :input/composing? false
     :input/touched? (boolean (seq init-errs)) :input/dirty? false
     :input/password-shown? false :input/parse-error nil
     :input/errors init-errs :input/valid? (empty? init-errs)
     :input/debounce-pending? false
     :input/disabled? (boolean disabled?)
     :input/read-only? (boolean read-only?)}))

(defn- apply-validation
  [state raw parsed props]
  (let [{:keys [errors valid?]} (run-validation raw parsed props)]
    (assoc state :input/errors errors :input/valid? valid?)))

(defn- commit-effects
  [{:input/keys [debounce-pending?] :as state}
   {:keys [ok value]} {:input/keys [commit-on debounce-ms]}]
  (let [policy (or commit-on #{:change})
        ms (or debounce-ms 0)]
    (cond
      (and (not ok) debounce-pending?)
      {:state (assoc state :input/debounce-pending? false)
       :effects [[:fx/cancel-debounce]]}
      (and (contains? policy :change) ok)
      (if (pos? ms)
        {:state (assoc state :input/debounce-pending? true)
         :effects [[:fx/schedule-debounce ms value]]}
        {:state (assoc state
                       :input/committed-value value
                       :input/dirty? false
                       :input/debounce-pending? false)
         :effects [[:fx/emit-commit value]]})
      :else {:state state :effects []})))

(defn- apply-external
  [state ext-val props]
  (-> state
      (dissoc :input/pending-external :input/pending-external?
              :input/pre-comp-draft)
      (assoc :input/draft (format-value ext-val props)
             :input/value ext-val
             :input/committed-value ext-val
             :input/last-external ext-val
             :input/dirty? false
             :input/debounce-pending? false
             :input/parse-error nil)))

(defn reconcile-external
  "Cursor-safe sync when an external :input/value prop changes."
  [{:input/keys [last-external composing?] :as state} ext-val props]
  (cond
    (= ext-val last-external) state
    composing?
    (assoc state
           :input/last-external ext-val
           :input/pending-external ext-val
           :input/pending-external? true)
    :else (apply-external state ext-val props)))

(defn on-change
  "Handles a raw text change, gating parse/validate/commit during IME."
  [{:input/keys [composing? committed-value] cur-val :input/value :as state}
   raw props]
  (let [raw-str (or raw "")]
    (if composing?
      {:state (assoc state :input/draft raw-str) :effects []}
      (let [{:keys [ok value error] :as parsed} (parse-raw raw-str props)
            next-val (if ok value cur-val)
            s1 (assoc state
                      :input/draft raw-str
                      :input/value next-val
                      :input/parse-error (when-not ok error)
                      :input/dirty? (not= next-val committed-value))
            s2 (if (should-validate? s1 props :change)
                 (apply-validation s1 raw-str parsed props)
                 s1)]
        (commit-effects s2 parsed props)))))

(defn on-composition-start
  "Marks the input as actively composing via an IME."
  [{:input/keys [draft] :as state}]
  (assoc state
         :input/composing? true
         :input/pre-comp-draft draft))

(defn on-composition-end
  "Completes IME composition and flushes change handling or pending external."
  [{:input/keys [pre-comp-draft pending-external? pending-external dirty?]
    :as state} raw props]
  (let [raw-str (or raw "")
        base (dissoc state :input/pending-external :input/pending-external?
                     :input/pre-comp-draft)
        s0 (assoc base :input/composing? false)]
    (if (and pending-external? (not dirty?)
             (or (str/blank? raw-str) (= raw-str pre-comp-draft)))
      {:state (apply-external s0 pending-external props) :effects []}
      (on-change s0 raw-str props))))

(defn on-focus
  "Marks the input as focused."
  [state]
  (assoc state :input/focused? true))

(defn- mark-committed
  [state value]
  (assoc state :input/committed-value value
         :input/dirty? false
         :input/debounce-pending? false))

(defn commit-debounced
  "Commits a debounced value only when pending, not composing, and current."
  [{:input/keys [debounce-pending? composing?] cur-val :input/value :as state}
   value]
  (if (and debounce-pending? (not composing?) (= cur-val value))
    {:state (mark-committed state value)
     :effects [[:fx/emit-commit value]]}
    {:state state :effects []}))

(defn on-blur
  "Marks touched, validates on blur policy, and flushes pending commits."
  [{:input/keys [draft] :as state} {:input/keys [commit-on] :as props}]
  (let [{:keys [ok value] :as parsed} (parse-raw draft props)
        s1 (assoc state :input/focused? false :input/touched? true)
        s2 (if (should-validate? s1 props :blur)
             (apply-validation s1 draft parsed props) s1)
        {:input/keys [debounce-pending?]} s2
        emit? (and ok
                   (or (contains? (or commit-on #{:change}) :blur)
                       debounce-pending?))
        cancel-fx (when debounce-pending? [[:fx/cancel-debounce]])]
    (if emit?
      {:state (mark-committed s2 value)
       :effects (vec (concat cancel-fx [[:fx/emit-commit value]]))}
      {:state (assoc s2 :input/debounce-pending? false)
       :effects (vec cancel-fx)})))

(defn clear
  "Clears draft/value, emits commit, and requests focus back to input."
  [state {:input/keys [type] :as props}]
  (let [cleared-val (if (= :number type) nil "")
        parsed {:ok true :value cleared-val}
        s1 (assoc state
                  :input/draft ""
                  :input/value cleared-val
                  :input/committed-value cleared-val
                  :input/parse-error nil
                  :input/dirty? false
                  :input/debounce-pending? false)
        {:input/keys [touched? id]} s1
        s2 (if touched?
             (apply-validation s1 "" parsed props)
             s1)]
    {:state s2
     :effects [[:fx/cancel-debounce]
               [:fx/emit-commit cleared-val]
               [:fx/focus-input id]]}))

(defn- ime-key-event?
  [{:input/keys [composing?]} {:keys [is-composing? key-code]}]
  (or composing? is-composing? (= 229 key-code)))

(defn- enter-commit?
  [{k :key :keys [ctrl? meta? shift?]}
   {:input/keys [commit-on] input-type :input/type}]
  (let [policy (or commit-on #{:change})
        is-enter? (= "Enter" k)
        mod? (or ctrl? meta?)
        ta? (= :textarea input-type)]
    (and is-enter?
         (or (and (contains? policy :mod-enter) mod?)
             (and (contains? policy :enter) (not (and ta? shift?)))))))

(defn- handle-enter-commit
  [{:input/keys [draft] :as state} props]
  (let [{:keys [ok value] :as parsed} (parse-raw draft props)
        s1 (apply-validation (assoc state :input/touched? true)
                             draft parsed props)]
    (if ok
      {:state (mark-committed s1 value)
       :effects [[:fx/prevent-default] [:fx/cancel-debounce]
                 [:fx/emit-commit value]]}
      {:state s1 :effects [[:fx/prevent-default]]})))

(defn on-key-down
  "Handles IME-safe Enter commit and optional Escape clear."
  [state {:keys [key] :as key-evt} {:input/keys [clear-on-escape?] :as props}]
  (cond
    (ime-key-event? state key-evt) {:state state :effects []}
    (enter-commit? key-evt props) (handle-enter-commit state props)
    (and (= "Escape" key) clear-on-escape?) (clear state props)
    :else {:state state :effects []}))

(defn toggle-password
  "Toggles password visibility flag."
  [state]
  (update state :input/password-shown? not))

(defn reset
  "Resets input state to the provided domain value."
  [{:input/keys [id] :as state} value props]
  (init-state (assoc props :input/value value :input/id id)))

(defn- html-input-type
  [{:input/keys [password-shown?]} {:input/keys [type]}]
  (let [t (or type :text)]
    (case t
      :password (if password-shown? "text" "password")
      :number "text"
      :code "textarea"
      (name t))))

(defn- optional-input-attrs
  [{:input/keys [required? placeholder auto-complete max-length aria-label]
    input-name :input/name}]
  (cond-> {}
    required? (assoc :required true :aria-required "true")
    placeholder (assoc :placeholder placeholder)
    auto-complete (assoc :autoComplete auto-complete)
    input-name (assoc :name input-name)
    max-length (assoc :maxLength max-length)
    aria-label (assoc :aria-label aria-label)))

(defn build-input-attrs
  "Builds DOM/ARIA attribute map for <input> or <textarea>."
  [{:input/keys [id draft valid?] :as state}
   {:input/keys [disabled? read-only?] input-type :input/type :as props}]
  (let [t (or input-type :text)
        desc (described-by state props)
        base {:id id
              :value draft
              :aria-invalid (if valid? "false" "true")
              :disabled (boolean disabled?)
              :readOnly (boolean read-only?)}]
    (cond-> (merge base (optional-input-attrs props))
      (not (#{:textarea :code} t)) (assoc :type (html-input-type state props))
      (= t :number) (assoc :inputMode "decimal")
      desc (assoc :aria-describedby desc))))

(defn build-slot-state
  "Builds semantic data-state attributes reflecting current input status."
  [{:input/keys [composing? valid? focused? dirty?]}
   {:input/keys [disabled?]}]
  (let [ds (cond
             disabled? "disabled"
             composing? "composing"
             (not valid?) "invalid"
             focused? "focused"
             :else "idle")]
    (cond-> {:data-state ds}
      (not valid?) (assoc :data-invalid "true")
      dirty? (assoc :data-dirty "true")
      composing? (assoc :data-composing "true"))))

(defn valid-state?
  "Validates a state map against TextInputState."
  [state]
  (m/validate TextInputState state))
