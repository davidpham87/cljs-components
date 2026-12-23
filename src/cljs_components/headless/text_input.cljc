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
  [value props]
  (if-let [fmt-fn (:input/format props)]
    (str (or (fmt-fn value) ""))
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
  [raw props]
  (cond
    (:input/parse props) ((:input/parse props) raw)
    (= :number (:input/type props)) (parse-number raw)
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
  [raw props]
  (let [req-err (when (and (:input/required? props) (str/blank? raw))
                  {:error/code :required
                   :error/message "This field is required."})
        max-len (:input/max-length props)
        len-err (when (and max-len (> (count (or raw "")) max-len))
                  {:error/code :max-length
                   :error/message (str "Use at most " max-len
                                       " characters.")})]
    (vec (remove nil? [req-err len-err]))))

(defn run-validation
  "Runs parse, required, max-length, and custom :input/validate checks."
  [raw parsed props]
  (let [parse-err (when-not (:ok parsed) [(:error parsed)])
        base-errs (concat (or parse-err []) (builtin-errors raw props))
        custom-fn (:input/validate props)
        custom-errs (when (and custom-fn (:ok parsed))
                      (normalize-errors (custom-fn (:value parsed) raw)))
        errs (vec (concat base-errs (or custom-errs [])))]
    {:errors errs :valid? (empty? errs)}))

(defn should-validate?
  "True when validation should execute for the given trigger event."
  [state props trigger]
  (let [policy (or (:input/validate-on props) :blur)]
    (case trigger
      :submit true
      :blur (boolean (#{:blur :touched :change} policy))
      :change (or (= policy :change)
                  (and (= policy :touched) (:input/touched? state)))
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
  [state props]
  (let [id (:input/id state)
        show-err? (and (not (:input/valid? state))
                       (seq (:input/errors state)))
        ids (cond-> []
              (not (str/blank? (:input/helper props)))
              (conj (helper-id id))
              (:input/show-counter? props)
              (conj (counter-id id))
              show-err?
              (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn init-state
  "Constructs the initial headless state map from props."
  [props]
  (let [val (:input/value props)
        init-errs (normalize-errors (:input/error props))]
    {:input/id (or (:input/id props) "cc-input")
     :input/draft (format-value val props)
     :input/value val
     :input/committed-value val
     :input/last-external val
     :input/focused? false :input/composing? false
     :input/touched? (boolean (seq init-errs)) :input/dirty? false
     :input/password-shown? false :input/parse-error nil
     :input/errors init-errs :input/valid? (empty? init-errs)
     :input/debounce-pending? false
     :input/disabled? (boolean (:input/disabled? props))
     :input/read-only? (boolean (:input/read-only? props))}))

(defn- apply-validation
  [state raw parsed props]
  (let [{:keys [errors valid?]} (run-validation raw parsed props)]
    (assoc state :input/errors errors :input/valid? valid?)))

(defn- commit-effects
  [state parsed props]
  (let [commit-on (or (:input/commit-on props) #{:change})
        ms (or (:input/debounce-ms props) 0)]
    (cond
      (and (not (:ok parsed)) (:input/debounce-pending? state))
      {:state (assoc state :input/debounce-pending? false)
       :effects [[:fx/cancel-debounce]]}
      (and (contains? commit-on :change) (:ok parsed))
      (if (pos? ms)
        {:state (assoc state :input/debounce-pending? true)
         :effects [[:fx/schedule-debounce ms (:value parsed)]]}
        {:state (assoc state
                       :input/committed-value (:value parsed)
                       :input/dirty? false
                       :input/debounce-pending? false)
         :effects [[:fx/emit-commit (:value parsed)]]})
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
             :input/parse-error nil)))

(defn reconcile-external
  "Cursor-safe sync when an external :input/value prop changes."
  [state ext-val props]
  (cond
    (= ext-val (:input/last-external state)) state
    (:input/composing? state)
    (assoc state
           :input/last-external ext-val
           :input/pending-external ext-val
           :input/pending-external? true)
    :else (apply-external state ext-val props)))

(defn on-change
  "Handles a raw text change, gating parse/validate/commit during IME."
  [state raw props]
  (let [raw-str (or raw "")]
    (if (:input/composing? state)
      {:state (assoc state :input/draft raw-str) :effects []}
      (let [parsed (parse-raw raw-str props)
            next-val (if (:ok parsed) (:value parsed) (:input/value state))
            s1 (assoc state
                      :input/draft raw-str
                      :input/value next-val
                      :input/parse-error (when-not (:ok parsed)
                                           (:error parsed))
                      :input/dirty? (not= next-val
                                          (:input/committed-value state)))
            s2 (if (should-validate? s1 props :change)
                 (apply-validation s1 raw-str parsed props)
                 s1)]
        (commit-effects s2 parsed props)))))

(defn on-composition-start
  "Marks the input as actively composing via an IME."
  [state]
  (assoc state
         :input/composing? true
         :input/pre-comp-draft (:input/draft state)))

(defn on-composition-end
  "Completes IME composition and flushes change handling or pending external."
  [state raw props]
  (let [raw-str (or raw "")
        pre (:input/pre-comp-draft state)
        pending? (:input/pending-external? state)
        ext (:input/pending-external state)
        base (dissoc state :input/pending-external :input/pending-external?
                     :input/pre-comp-draft)
        s0 (assoc base :input/composing? false)]
    (if (and pending? (not (:input/dirty? state))
             (or (str/blank? raw-str) (= raw-str pre)))
      {:state (apply-external s0 ext props) :effects []}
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

(defn on-blur
  "Marks touched, validates on blur policy, and flushes pending commits."
  [state props]
  (let [raw (:input/draft state)
        parsed (parse-raw raw props)
        s1 (assoc state :input/focused? false :input/touched? true)
        s2 (if (should-validate? s1 props :blur)
             (apply-validation s1 raw parsed props) s1)
        pending? (:input/debounce-pending? s2)
        emit? (and (:ok parsed)
                   (or (contains? (or (:input/commit-on props) #{:change})
                                  :blur)
                       pending?))
        cancel-fx (when pending? [[:fx/cancel-debounce]])]
    (if emit?
      {:state (mark-committed s2 (:value parsed))
       :effects (vec (concat cancel-fx [[:fx/emit-commit (:value parsed)]]))}
      {:state (assoc s2 :input/debounce-pending? false)
       :effects (vec cancel-fx)})))

(defn clear
  "Clears draft/value, emits commit, and requests focus back to input."
  [state props]
  (let [cleared-val (if (= :number (:input/type props)) nil "")
        parsed {:ok true :value cleared-val}
        s1 (assoc state
                  :input/draft ""
                  :input/value cleared-val
                  :input/committed-value cleared-val
                  :input/parse-error nil
                  :input/dirty? false
                  :input/debounce-pending? false)
        s2 (if (:input/touched? s1)
             (apply-validation s1 "" parsed props)
             s1)]
    {:state s2
     :effects [[:fx/cancel-debounce]
               [:fx/emit-commit cleared-val]
               [:fx/focus-input (:input/id s2)]]}))

(defn- ime-key-event?
  [state key-evt]
  (or (:input/composing? state)
      (:is-composing? key-evt)
      (= 229 (:key-code key-evt))))

(defn- enter-commit?
  [key-evt props]
  (let [commit-on (or (:input/commit-on props) #{:change})
        is-enter? (= "Enter" (:key key-evt))
        mod? (or (:ctrl? key-evt) (:meta? key-evt))
        ta? (= :textarea (:input/type props))]
    (and is-enter?
         (or (and (contains? commit-on :mod-enter) mod?)
             (and (contains? commit-on :enter)
                  (not (and ta? (:shift? key-evt))))))))

(defn- handle-enter-commit
  [state props]
  (let [raw (:input/draft state)
        parsed (parse-raw raw props)
        s1 (apply-validation (assoc state :input/touched? true)
                             raw parsed props)]
    (if (:ok parsed)
      {:state (mark-committed s1 (:value parsed))
       :effects [[:fx/prevent-default] [:fx/cancel-debounce]
                 [:fx/emit-commit (:value parsed)]]}
      {:state s1 :effects [[:fx/prevent-default]]})))

(defn on-key-down
  "Handles IME-safe Enter commit and optional Escape clear."
  [state key-evt props]
  (cond
    (ime-key-event? state key-evt) {:state state :effects []}
    (enter-commit? key-evt props) (handle-enter-commit state props)
    (and (= "Escape" (:key key-evt)) (:input/clear-on-escape? props))
    (clear state props)
    :else {:state state :effects []}))

(defn toggle-password
  "Toggles password visibility flag."
  [state]
  (update state :input/password-shown? not))

(defn reset
  "Resets input state to the provided domain value."
  [state value props]
  (init-state (assoc props :input/value value :input/id (:input/id state))))

(defn- html-input-type
  [state props]
  (let [t (or (:input/type props) :text)]
    (case t
      :password (if (:input/password-shown? state) "text" "password")
      :number "text"
      :code "textarea"
      (name t))))

(defn- optional-input-attrs
  [props]
  (cond-> {}
    (:input/required? props) (assoc :required true :aria-required "true")
    (:input/placeholder props) (assoc :placeholder (:input/placeholder props))
    (:input/auto-complete props)
    (assoc :autoComplete (:input/auto-complete props))
    (:input/name props) (assoc :name (:input/name props))
    (:input/max-length props) (assoc :maxLength (:input/max-length props))
    (:input/aria-label props) (assoc :aria-label (:input/aria-label props))))

(defn build-input-attrs
  "Builds DOM/ARIA attribute map for <input> or <textarea>."
  [state props]
  (let [t (or (:input/type props) :text)
        desc (described-by state props)
        base {:id (:input/id state)
              :value (:input/draft state)
              :aria-invalid (if (:input/valid? state) "false" "true")
              :disabled (boolean (:input/disabled? props))
              :readOnly (boolean (:input/read-only? props))}]
    (cond-> (merge base (optional-input-attrs props))
      (not (#{:textarea :code} t)) (assoc :type (html-input-type state props))
      (= t :number) (assoc :inputMode "decimal")
      desc (assoc :aria-describedby desc))))

(defn build-slot-state
  "Builds semantic data-state attributes reflecting current input status."
  [state props]
  (let [ds (cond
             (:input/disabled? props) "disabled"
             (:input/composing? state) "composing"
             (not (:input/valid? state)) "invalid"
             (:input/focused? state) "focused"
             :else "idle")]
    (cond-> {:data-state ds}
      (not (:input/valid? state)) (assoc :data-invalid "true")
      (:input/dirty? state) (assoc :data-dirty "true")
      (:input/composing? state) (assoc :data-composing "true"))))

(defn valid-state?
  "Validates a state map against TextInputState."
  [state]
  (m/validate TextInputState state))
