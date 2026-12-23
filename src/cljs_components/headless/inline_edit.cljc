(ns cljs-components.headless.inline-edit
  "Pure .cljc inline-edit state reusing headless.text-input validation."
  (:require [cljs-components.headless.text-input :as ti]
            [malli.core :as m]))

(def InlineEditState
  "Open Malli schema for a headless inline-edit instance."
  [:map {:closed false}
   [:inline-edit/id :string]
   [:inline-edit/editing? :boolean]
   [:inline-edit/value :any]
   [:inline-edit/draft :string]
   [:inline-edit/valid? :boolean]
   [:inline-edit/errors [:vector :map]]
   [:inline-edit/last-external :any]])

(defn error-id
  "Deterministic DOM id for inline-edit validation alert."
  [id]
  (str id "-error"))

(defn data-state
  "Returns 'disabled', 'invalid', 'edit', or 'view'."
  [state props]
  (cond
    (:inline-edit/disabled? props) "disabled"
    (and (:inline-edit/editing? state) (false? (:inline-edit/valid? state)))
    "invalid"
    (:inline-edit/editing? state) "edit"
    :else "view"))

(defn init-state
  "Constructs initial inline-edit state from props."
  [props]
  (let [val (:inline-edit/value props)]
    {:inline-edit/id (or (:inline-edit/id props) "cc-inline-edit")
     :inline-edit/editing? false
     :inline-edit/value val
     :inline-edit/draft (ti/format-value val props)
     :inline-edit/valid? true
     :inline-edit/errors []
     :inline-edit/last-external val}))

(defn start-edit
  "Enters edit mode seeded with formatted current value."
  [state props]
  (if (:inline-edit/disabled? props)
    state
    (assoc state
           :inline-edit/editing? true
           :inline-edit/draft (ti/format-value (:inline-edit/value state) props)
           :inline-edit/valid? true
           :inline-edit/errors [])))

(defn set-draft
  "Updates draft string in edit mode and clears stale errors."
  [state draft]
  (assoc state
         :inline-edit/draft (str (or draft ""))
         :inline-edit/valid? true
         :inline-edit/errors []))

(defn cancel-edit
  "Cancels edit mode and restores draft from committed value."
  [state props]
  (assoc state
         :inline-edit/editing? false
         :inline-edit/draft (ti/format-value (:inline-edit/value state) props)
         :inline-edit/valid? true
         :inline-edit/errors []))

(defn commit-edit
  "Parses and validates draft via text-input; commits only when valid."
  [state props]
  (let [draft (:inline-edit/draft state)
        parsed (ti/parse-raw draft props)
        {:keys [errors valid?]} (ti/run-validation draft parsed props)]
    (if valid?
      (let [v (:value parsed)]
        {:state (assoc state :inline-edit/editing? false
                       :inline-edit/value v
                       :inline-edit/draft (ti/format-value v props)
                       :inline-edit/valid? true :inline-edit/errors [])
         :committed? true :value v})
      {:state (assoc state :inline-edit/valid? false
                     :inline-edit/errors errors)
       :committed? false :value nil})))

(defn reconcile-external
  "Syncs external :inline-edit/value updates when not actively editing."
  [state ext-val props]
  (if (= ext-val (:inline-edit/last-external state))
    state
    (cond-> (assoc state
                   :inline-edit/value ext-val
                   :inline-edit/last-external ext-val)
      (not (:inline-edit/editing? state))
      (assoc :inline-edit/draft (ti/format-value ext-val props)))))

(defn on-key-down
  "Handles Enter (commit) and Escape (cancel) in edit mode."
  [state key-name props]
  (case key-name
    "Enter" (let [res (commit-edit state props)]
              (assoc res :action :commit :prevent-default? true))
    "Escape" {:state (cancel-edit state props)
              :action :cancel :committed? false :prevent-default? true}
    {:state state :action nil :committed? false :prevent-default? false}))

(defn build-trigger-attrs
  "Builds view-mode button attributes."
  [state props]
  {:type "button"
   :disabled (boolean (:inline-edit/disabled? props))
   :aria-label (or (:inline-edit/aria-label props)
                   (str "Edit " (or (:inline-edit/label props) "value")))
   :data-state (data-state state props)})

(defn build-input-attrs
  "Builds edit-mode input attributes linked to error alert when invalid."
  [state props]
  (let [id (:inline-edit/id state)
        invalid? (false? (:inline-edit/valid? state))]
    (cond-> {:id id
             :type (if (= :number (:input/type props)) "text" "text")
             :value (:inline-edit/draft state)
             :auto-focus true
             :placeholder (:inline-edit/placeholder props)
             :aria-label (or (:inline-edit/aria-label props)
                             (:inline-edit/label props) "Edit value")
             :aria-invalid (if invalid? "true" "false")}
      invalid? (assoc :aria-describedby (error-id id)))))

(defn valid-state?
  "Validates a state map against InlineEditState."
  [state]
  (m/validate InlineEditState state))
