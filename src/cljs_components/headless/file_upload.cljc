(ns cljs-components.headless.file-upload
  "Pure .cljc file-upload validation, drag-depth state, and ARIA builders."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def FileMeta
  "Open Malli schema for normalized uploaded file metadata."
  [:map {:closed false}
   [:file/id :string]
   [:file/name :string]
   [:file/size :int]
   [:file/type :string]])

(def FileUploadState
  "Open Malli schema for a headless file-upload instance."
  [:map {:closed false}
   [:file-upload/id :string]
   [:file-upload/files [:vector :map]]
   [:file-upload/errors [:vector :map]]
   [:file-upload/drag-depth :int]
   [:file-upload/dragging? :boolean]
   [:file-upload/valid? :boolean]
   [:file-upload/last-external :any]])

(defn input-id
  "Deterministic DOM id for the hidden <input type='file'>."
  [id]
  (str id "-input"))

(defn hint-id
  "Deterministic DOM id for file-upload hint text."
  [id]
  (str id "-hint"))

(defn error-id
  "Deterministic DOM id for file-upload error alert."
  [id]
  (str id "-error"))

(defn parse-accept
  "Parses accept string or collection into trimmed lowercase tokens."
  [accept]
  (cond
    (nil? accept) []
    (string? accept) (->> (str/split accept #",")
                          (map #(str/lower-case (str/trim %)))
                          (remove str/blank?)
                          vec)
    (coll? accept) (->> accept
                        (map #(str/lower-case (str/trim (str %))))
                        (remove str/blank?)
                        vec)
    :else []))

(defn accept-string
  "Formats accept rules back to a comma-separated HTML accept attribute."
  [accept]
  (let [tokens (parse-accept accept)]
    (when (seq tokens)
      (str/join "," tokens))))

(defn- token-matches-file?
  [token file-name file-type]
  (let [fname (str/lower-case (or file-name ""))
        ftype (str/lower-case (or file-type ""))]
    (cond
      (str/starts-with? token ".") (str/ends-with? fname token)
      (str/ends-with? token "/*")
      (let [prefix (subs token 0 (dec (count token)))]
        (str/starts-with? ftype prefix))
      :else (= token ftype))))

(defn matches-accept?
  "Returns true when file matches any accept token (or accept is empty)."
  [accept {fname :file/name ftype :file/type}]
  (let [tokens (parse-accept accept)]
    (if (empty? tokens)
      true
      (boolean
       (some #(token-matches-file? % fname ftype) tokens)))))

(defn format-bytes
  "Formats byte count into human-readable string (B, KB, MB)."
  [bytes-count]
  (let [b (max 0 (long (or bytes-count 0)))]
    (cond
      (< b 1024) (str b " B")
      (< b (* 1024 1024)) (let [kb (/ (double b) 1024.0)]
                            (str (/ (Math/round (* kb 10.0)) 10.0) " KB"))
      :else (let [mb (/ (double b) (* 1024.0 1024.0))]
              (str (/ (Math/round (* mb 10.0)) 10.0) " MB")))))

(defn validate-file
  "Validates a single file map against :accept and :max-size constraints."
  [{fname :file/name fsize-raw :file/size :as file} {:keys [accept max-size]}]
  (let [fsize (long (or fsize-raw 0))]
    (cond-> []
      (not (matches-accept? accept file))
      (conj {:error/code :invalid-type
             :error/file fname
             :error/message (str "Unsupported file type: " fname)})
      (and max-size (> fsize (long max-size)))
      (conj {:error/code :too-large
             :error/file fname
             :error/message (str fname " exceeds " (format-bytes max-size))}))))

(defn init-state
  "Constructs initial file-upload state from props."
  [{:file-upload/keys [id files]}]
  {:file-upload/id (or id "cc-file-upload")
   :file-upload/files (vec (or files []))
   :file-upload/errors []
   :file-upload/drag-depth 0
   :file-upload/dragging? false
   :file-upload/valid? true
   :file-upload/last-external files})

(defn- add-one-file
  [{:keys [files errors]} {fname :file/name :as file} opts max-files]
  (let [file-errs (validate-file file opts)]
    (cond
      (seq file-errs)
      {:files files :errors (into errors file-errs)}
      (and max-files (>= (count files) (long max-files)))
      {:files files
       :errors (conj errors
                     {:error/code :max-files
                      :error/file fname
                      :error/message (str "Maximum " max-files
                                          " files allowed")})}
      :else
      {:files (conj files file) :errors errors})))

(defn add-files
  "Validates and adds incoming files, respecting multiple? and max-files."
  [{st-files :file-upload/files :as state} incoming
   {:file-upload/keys [multiple? accept max-size max-files]}]
  (let [mult? (boolean multiple?)
        opts {:accept accept :max-size max-size}
        max-f (if mult? max-files 1)
        base-files (if mult? st-files [])
        {:keys [files errors]} (reduce #(add-one-file %1 %2 opts max-f)
                                       {:files base-files :errors []}
                                       (or incoming []))]
    (assoc state
           :file-upload/files files
           :file-upload/errors errors
           :file-upload/valid? (empty? errors))))

(defn remove-file
  "Removes a file by :file/id from state."
  [state file-id]
  (update state :file-upload/files
          (fn [fs] (vec (remove (fn [{:file/keys [id]}]
                                  (= file-id id))
                                fs)))))

(defn clear-errors
  "Clears validation errors and marks state valid."
  [state]
  (assoc state :file-upload/errors [] :file-upload/valid? true))

(defn drag-enter
  "Increments drag-over depth counter for nested drag stability."
  [{:file-upload/keys [drag-depth] :as state}]
  (assoc state :file-upload/drag-depth (inc drag-depth)
         :file-upload/dragging? true))

(defn drag-leave
  "Decrements drag-over depth counter clamped at >= 0."
  [{:file-upload/keys [drag-depth] :as state}]
  (let [d (max 0 (dec drag-depth))]
    (assoc state
           :file-upload/drag-depth d
           :file-upload/dragging? (pos? d))))

(defn drag-drop
  "Resets drag-over depth counter on drop."
  [state]
  (assoc state :file-upload/drag-depth 0 :file-upload/dragging? false))

(defn reconcile-external
  "Syncs external :file-upload/files when changed."
  [{:file-upload/keys [last-external] :as state} ext-files]
  (if (= ext-files last-external)
    state
    (assoc state
           :file-upload/files (vec (or ext-files []))
           :file-upload/last-external ext-files)))

(defn data-state
  "Returns 'disabled', 'dragging', 'invalid', or 'idle'."
  [{:file-upload/keys [dragging? valid?]} {:file-upload/keys [disabled?]}]
  (cond
    disabled? "disabled"
    dragging? "dragging"
    (false? valid?) "invalid"
    :else "idle"))

(defn described-by
  "Joins hint id and (when invalid) error id."
  [{:file-upload/keys [id valid? errors]} {:file-upload/keys [hint]}]
  (let [show-err? (and (false? valid?) (seq errors))
        ids (cond-> []
              (and hint (not (str/blank? (str hint)))) (conj (hint-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn build-input-attrs
  "Builds hidden <input type='file'> attribute map."
  [{:file-upload/keys [id]} {:file-upload/keys [accept multiple? disabled?]}]
  (let [acc (accept-string accept)]
    (cond-> {:id (input-id id)
             :type "file"
             :multiple (boolean multiple?)
             :disabled (boolean disabled?)
             :tab-index -1
             :aria-hidden "true"}
      acc (assoc :accept acc))))

(defn build-trigger-attrs
  "Builds accessible trigger button attributes for opening file picker."
  [{:file-upload/keys [valid?] :as state}
   {:file-upload/keys [disabled?] :as props}]
  (let [desc (described-by state props)]
    (cond-> {:type "button"
             :disabled (boolean disabled?)
             :aria-invalid (if (false? valid?) "true" "false")
             :data-state (data-state state props)}
      desc (assoc :aria-describedby desc))))

(defn build-remove-attrs
  "Builds accessible remove button attributes for a file entry."
  [{fname :file/name} {:file-upload/keys [disabled?]}]
  {:type "button"
   :disabled (boolean disabled?)
   :aria-label (str "Remove " fname)})

(defn valid-state?
  "Validates a state map against FileUploadState."
  [state]
  (m/validate FileUploadState state))
