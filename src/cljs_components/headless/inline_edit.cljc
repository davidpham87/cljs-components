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
  [{:inline-edit/keys [editing? valid?]} {:inline-edit/keys [disabled?]}]
  (cond
    disabled? "disabled"
    (and editing? (false? valid?)) "invalid"
    editing? "edit"
    :else "view"))

(defn init-state
  "Constructs initial inline-edit state from props."
  [{:inline-edit/keys [id value] :as props}]
  {:inline-edit/id (or id "cc-inline-edit")
   :inline-edit/editing? false
   :inline-edit/value value
   :inline-edit/draft (ti/format-value value props)
   :inline-edit/valid? true
   :inline-edit/errors []
   :inline-edit/last-external value})

(defn start-edit
  "Enters edit mode seeded with formatted current value."
  [{:inline-edit/keys [value] :as state}
   {:inline-edit/keys [disabled?] :as props}]
  (if disabled?
    state
    (assoc state
           :inline-edit/editing? true
           :inline-edit/draft (ti/format-value value props)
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
  [{:inline-edit/keys [value] :as state} props]
  (assoc state
         :inline-edit/editing? false
         :inline-edit/draft (ti/format-value value props)
         :inline-edit/valid? true
         :inline-edit/errors []))

(defn commit-edit
  "Parses and validates draft via text-input; commits only when valid."
  [{:inline-edit/keys [draft] :as state} props]
  (let [parsed (ti/parse-raw draft props)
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
  [{:inline-edit/keys [last-external editing?] :as state} ext-val props]
  (if (= ext-val last-external)
    state
    (cond-> (assoc state
                   :inline-edit/value ext-val
                   :inline-edit/last-external ext-val)
      (not editing?)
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
  [state {:inline-edit/keys [disabled? aria-label label] :as props}]
  {:type "button"
   :disabled (boolean disabled?)
   :aria-label (or aria-label (str "Edit " (or label "value")))
   :data-state (data-state state props)})

(defn build-input-attrs
  "Builds edit-mode input attributes linked to error alert when invalid."
  [{:inline-edit/keys [id draft valid?]}
   {:inline-edit/keys [placeholder aria-label label]}]
  (let [invalid? (false? valid?)]
    (cond-> {:id id
             :type "text"
             :value draft
             :auto-focus true
             :placeholder placeholder
             :aria-label (or aria-label label "Edit value")
             :aria-invalid (if invalid? "true" "false")}
      invalid? (assoc :aria-describedby (error-id id)))))

(defn valid-state?
  "Validates a state map against InlineEditState."
  [state]
  (m/validate InlineEditState state))
