(ns cljs-components.headless.tag-input
  "Pure .cljc tag/chip input state, dedupe, validation, and ARIA builders."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def TagInputState
  "Open Malli schema for a headless tag-input instance."
  [:map {:closed false}
   [:tag-input/id :string]
   [:tag-input/tags [:vector :string]]
   [:tag-input/draft :string]
   [:tag-input/valid? :boolean]
   [:tag-input/errors [:vector :map]]
   [:tag-input/announcement :string]
   [:tag-input/last-external :any]])

(defn error-id
  "Deterministic DOM id for tag-input error alert."
  [id]
  (str id "-error"))

(defn status-id
  "Deterministic DOM id for polite live announcement region."
  [id]
  (str id "-status"))

(defn- normalize-tag
  [raw]
  (str/trim (str (or raw ""))))

(defn init-state
  "Constructs initial tag-input state from props."
  [{:tag-input/keys [id tags default-tags]}]
  (let [raw (or tags default-tags [])
        norm (->> raw (map normalize-tag) (remove str/blank?) vec)]
    {:tag-input/id (or id "cc-tag-input")
     :tag-input/tags norm
     :tag-input/draft ""
     :tag-input/valid? true
     :tag-input/errors []
     :tag-input/announcement ""
     :tag-input/last-external tags}))

(defn set-draft
  "Updates input draft string and clears prior transient errors."
  [state draft]
  (assoc state
         :tag-input/draft (str (or draft ""))
         :tag-input/errors []
         :tag-input/valid? true))

(defn- tag-error
  [{:tag-input/keys [tags]} tag
   {:tag-input/keys [allow-duplicates? max-tags validate]}]
  (let [lc-set (set (map str/lower-case tags))]
    (cond
      (str/blank? tag) {:error/code :blank :error/message "Tag is empty"}
      (and (not allow-duplicates?) (contains? lc-set (str/lower-case tag)))
      {:error/code :duplicate :error/message (str "Duplicate tag: " tag)}
      (and max-tags (>= (count tags) (long max-tags)))
      {:error/code :max-tags
       :error/message (str "Maximum " max-tags " tags allowed")}
      (fn? validate) (when-let [msg (validate tag tags)]
                       {:error/code :invalid :error/message (str msg)})
      :else nil)))

(defn add-tag
  "Validates and appends raw tag string; clears draft on success."
  [state raw props]
  (let [tag (normalize-tag raw)]
    (if-let [{msg :error/message :as err} (tag-error state tag props)]
      (assoc state
             :tag-input/valid? false
             :tag-input/errors [err]
             :tag-input/announcement msg)
      (-> state
          (update :tag-input/tags conj tag)
          (assoc :tag-input/draft ""
                 :tag-input/valid? true
                 :tag-input/errors []
                 :tag-input/announcement (str "Added tag " tag))))))

(defn remove-tag
  "Removes tag at index idx and announces removal."
  [{:tag-input/keys [tags] :as state} idx]
  (if (and (int? idx) (<= 0 idx) (< idx (count tags)))
    (let [removed (nth tags idx)
          nxt (into (subvec tags 0 idx) (subvec tags (inc idx)))]
      (assoc state
             :tag-input/tags nxt
             :tag-input/valid? true
             :tag-input/errors []
             :tag-input/announcement (str "Removed tag " removed)))
    state))

(defn remove-last-tag
  "Removes the last tag when present."
  [{:tag-input/keys [tags] :as state}]
  (let [n (count tags)]
    (if (pos? n) (remove-tag state (dec n)) state)))

(defn filtered-suggestions
  "Returns un-added suggestions matching the current draft substring."
  [{:tag-input/keys [draft tags]} suggestions]
  (let [q (str/lower-case (str/trim (or draft "")))
        existing (set (map str/lower-case tags))]
    (->> (or suggestions [])
         (map normalize-tag)
         (remove str/blank?)
         (remove #(contains? existing (str/lower-case %)))
         (filter #(or (str/blank? q) (str/includes? (str/lower-case %) q)))
         vec)))

(defn reconcile-external
  "Syncs external :tag-input/tags vector when changed."
  [{:tag-input/keys [last-external] :as state} ext-tags]
  (if (= ext-tags last-external)
    state
    (let [tags (->> (or ext-tags [])
                    (map normalize-tag)
                    (remove str/blank?)
                    vec)]
      (assoc state
             :tag-input/tags tags
             :tag-input/last-external ext-tags))))

(defn on-key-down
  "Pure keyboard handler: Enter/comma add, Backspace removes last on empty."
  [{:tag-input/keys [draft tags] :as state} key-name props]
  (cond
    (or (= "Enter" key-name) (= "," key-name))
    (if (str/blank? draft)
      {:state state :prevent-default? false :changed? false}
      (let [{new-tags :tag-input/tags :as nxt} (add-tag state draft props)]
        {:state nxt :prevent-default? true
         :changed? (not= tags new-tags)}))
    (and (= "Backspace" key-name) (str/blank? draft))
    (let [{new-tags :tag-input/tags :as nxt} (remove-last-tag state)]
      {:state nxt :prevent-default? false
       :changed? (not= tags new-tags)})
    :else {:state state :prevent-default? false :changed? false}))

(defn build-remove-attrs
  "Builds accessible remove button attributes for a chip."
  [tag {:tag-input/keys [disabled?]}]
  {:type "button"
   :disabled (boolean disabled?)
   :aria-label (str "Remove " tag)})

(defn build-input-attrs
  "Builds accessible text input attributes linked to error region."
  [{:tag-input/keys [id draft valid?]}
   {:tag-input/keys [placeholder disabled?]}]
  (let [invalid? (false? valid?)]
    (cond-> {:id id
             :type "text"
             :value draft
             :placeholder (or placeholder "Add tag…")
             :disabled (boolean disabled?)
             :aria-invalid (if invalid? "true" "false")}
      invalid? (assoc :aria-describedby (error-id id)))))

(defn valid-state?
  "Validates a state map against TagInputState."
  [state]
  (m/validate TagInputState state))
