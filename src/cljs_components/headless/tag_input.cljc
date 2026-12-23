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
  [props]
  (let [raw (or (:tag-input/tags props) (:tag-input/default-tags props) [])
        tags (->> raw (map normalize-tag) (remove str/blank?) vec)]
    {:tag-input/id (or (:tag-input/id props) "cc-tag-input")
     :tag-input/tags tags
     :tag-input/draft ""
     :tag-input/valid? true
     :tag-input/errors []
     :tag-input/announcement ""
     :tag-input/last-external (:tag-input/tags props)}))

(defn set-draft
  "Updates input draft string and clears prior transient errors."
  [state draft]
  (assoc state
         :tag-input/draft (str (or draft ""))
         :tag-input/errors []
         :tag-input/valid? true))

(defn- tag-error
  [state tag props]
  (let [tags (:tag-input/tags state)
        allow-dup? (boolean (:tag-input/allow-duplicates? props))
        max-t (:tag-input/max-tags props)
        vfn (:tag-input/validate props)
        lc-set (set (map str/lower-case tags))]
    (cond
      (str/blank? tag) {:error/code :blank :error/message "Tag is empty"}
      (and (not allow-dup?) (contains? lc-set (str/lower-case tag)))
      {:error/code :duplicate :error/message (str "Duplicate tag: " tag)}
      (and max-t (>= (count tags) (long max-t)))
      {:error/code :max-tags
       :error/message (str "Maximum " max-t " tags allowed")}
      (fn? vfn) (when-let [msg (vfn tag tags)]
                  {:error/code :invalid :error/message (str msg)})
      :else nil)))

(defn add-tag
  "Validates and appends raw tag string; clears draft on success."
  [state raw props]
  (let [tag (normalize-tag raw)]
    (if-let [err (tag-error state tag props)]
      (assoc state
             :tag-input/valid? false
             :tag-input/errors [err]
             :tag-input/announcement (:error/message err))
      (-> state
          (update :tag-input/tags conj tag)
          (assoc :tag-input/draft ""
                 :tag-input/valid? true
                 :tag-input/errors []
                 :tag-input/announcement (str "Added tag " tag))))))

(defn remove-tag
  "Removes tag at index idx and announces removal."
  [state idx]
  (let [tags (:tag-input/tags state)]
    (if (and (int? idx) (<= 0 idx) (< idx (count tags)))
      (let [removed (nth tags idx)
            nxt (into (subvec tags 0 idx) (subvec tags (inc idx)))]
        (assoc state
               :tag-input/tags nxt
               :tag-input/valid? true
               :tag-input/errors []
               :tag-input/announcement (str "Removed tag " removed)))
      state)))

(defn remove-last-tag
  "Removes the last tag when present."
  [state]
  (let [n (count (:tag-input/tags state))]
    (if (pos? n) (remove-tag state (dec n)) state)))

(defn filtered-suggestions
  "Returns un-added suggestions matching the current draft substring."
  [state suggestions]
  (let [q (str/lower-case (str/trim (or (:tag-input/draft state) "")))
        existing (set (map str/lower-case (:tag-input/tags state)))]
    (->> (or suggestions [])
         (map normalize-tag)
         (remove str/blank?)
         (remove #(contains? existing (str/lower-case %)))
         (filter #(or (str/blank? q)
                      (str/includes? (str/lower-case %) q)))
         vec)))

(defn reconcile-external
  "Syncs external :tag-input/tags vector when changed."
  [state ext-tags]
  (if (= ext-tags (:tag-input/last-external state))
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
  [state key-name props]
  (let [draft (:tag-input/draft state)]
    (cond
      (or (= "Enter" key-name) (= "," key-name))
      (if (str/blank? draft)
        {:state state :prevent-default? false :changed? false}
        (let [nxt (add-tag state draft props)]
          {:state nxt :prevent-default? true
           :changed? (not= (:tag-input/tags state) (:tag-input/tags nxt))}))
      (and (= "Backspace" key-name) (str/blank? draft))
      (let [nxt (remove-last-tag state)]
        {:state nxt :prevent-default? false
         :changed? (not= (:tag-input/tags state) (:tag-input/tags nxt))})
      :else {:state state :prevent-default? false :changed? false})))

(defn build-remove-attrs
  "Builds accessible remove button attributes for a chip."
  [tag props]
  {:type "button"
   :disabled (boolean (:tag-input/disabled? props))
   :aria-label (str "Remove " tag)})

(defn build-input-attrs
  "Builds accessible text input attributes linked to error region."
  [state props]
  (let [id (:tag-input/id state)
        invalid? (false? (:tag-input/valid? state))]
    (cond-> {:id id
             :type "text"
             :value (:tag-input/draft state)
             :placeholder (or (:tag-input/placeholder props) "Add tag…")
             :disabled (boolean (:tag-input/disabled? props))
             :aria-invalid (if invalid? "true" "false")}
      invalid? (assoc :aria-describedby (error-id id)))))

(defn valid-state?
  "Validates a state map against TagInputState."
  [state]
  (m/validate TagInputState state))
