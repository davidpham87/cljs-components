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
  [accept file]
  (let [tokens (parse-accept accept)]
    (if (empty? tokens)
      true
      (boolean
       (some #(token-matches-file? % (:file/name file) (:file/type file))
             tokens)))))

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
  [file {:keys [accept max-size]}]
  (let [fname (:file/name file)
        fsize (long (or (:file/size file) 0))]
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
  [props]
  (let [files (vec (or (:file-upload/files props) []))]
    {:file-upload/id (or (:file-upload/id props) "cc-file-upload")
     :file-upload/files files
     :file-upload/errors []
     :file-upload/drag-depth 0
     :file-upload/dragging? false
     :file-upload/valid? true
     :file-upload/last-external (:file-upload/files props)}))

(defn- add-one-file
  [{:keys [files errors]} file opts max-files]
  (let [file-errs (validate-file file opts)]
    (cond
      (seq file-errs)
      {:files files :errors (into errors file-errs)}
      (and max-files (>= (count files) (long max-files)))
      {:files files
       :errors (conj errors
                     {:error/code :max-files
                      :error/file (:file/name file)
                      :error/message (str "Maximum " max-files
                                          " files allowed")})}
      :else
      {:files (conj files file) :errors errors})))

(defn add-files
  "Validates and adds incoming files, respecting multiple? and max-files."
  [state incoming props]
  (let [mult? (boolean (:file-upload/multiple? props))
        opts {:accept (:file-upload/accept props)
              :max-size (:file-upload/max-size props)}
        max-f (if mult? (:file-upload/max-files props) 1)
        base-files (if mult? (:file-upload/files state) [])
        res (reduce #(add-one-file %1 %2 opts max-f)
                    {:files base-files :errors []}
                    (or incoming []))
        errs (:errors res)]
    (assoc state
           :file-upload/files (:files res)
           :file-upload/errors errs
           :file-upload/valid? (empty? errs))))

(defn remove-file
  "Removes a file by :file/id from state."
  [state file-id]
  (update state :file-upload/files
          (fn [fs] (vec (remove #(= file-id (:file/id %)) fs)))))

(defn clear-errors
  "Clears validation errors and marks state valid."
  [state]
  (assoc state :file-upload/errors [] :file-upload/valid? true))

(defn drag-enter
  "Increments drag-over depth counter for nested drag stability."
  [state]
  (let [d (inc (:file-upload/drag-depth state))]
    (assoc state :file-upload/drag-depth d :file-upload/dragging? true)))

(defn drag-leave
  "Decrements drag-over depth counter clamped at >= 0."
  [state]
  (let [d (max 0 (dec (:file-upload/drag-depth state)))]
    (assoc state
           :file-upload/drag-depth d
           :file-upload/dragging? (pos? d))))

(defn drag-drop
  "Resets drag-over depth counter on drop."
  [state]
  (assoc state :file-upload/drag-depth 0 :file-upload/dragging? false))

(defn reconcile-external
  "Syncs external :file-upload/files when changed."
  [state ext-files]
  (if (= ext-files (:file-upload/last-external state))
    state
    (assoc state
           :file-upload/files (vec (or ext-files []))
           :file-upload/last-external ext-files)))

(defn data-state
  "Returns 'disabled', 'dragging', 'invalid', or 'idle'."
  [state props]
  (cond
    (:file-upload/disabled? props) "disabled"
    (:file-upload/dragging? state) "dragging"
    (false? (:file-upload/valid? state)) "invalid"
    :else "idle"))

(defn described-by
  "Joins hint id and (when invalid) error id."
  [state props]
  (let [id (:file-upload/id state)
        hint (:file-upload/hint props)
        show-err? (and (false? (:file-upload/valid? state))
                       (seq (:file-upload/errors state)))
        ids (cond-> []
              (and hint (not (str/blank? (str hint)))) (conj (hint-id id))
              show-err? (conj (error-id id)))]
    (when (seq ids) (str/join " " ids))))

(defn build-input-attrs
  "Builds hidden <input type='file'> attribute map."
  [state props]
  (let [acc (accept-string (:file-upload/accept props))]
    (cond-> {:id (input-id (:file-upload/id state))
             :type "file"
             :multiple (boolean (:file-upload/multiple? props))
             :disabled (boolean (:file-upload/disabled? props))
             :tab-index -1
             :aria-hidden "true"}
      acc (assoc :accept acc))))

(defn build-trigger-attrs
  "Builds accessible trigger button attributes for opening file picker."
  [state props]
  (let [desc (described-by state props)
        dis? (boolean (:file-upload/disabled? props))]
    (cond-> {:type "button"
             :disabled dis?
             :aria-invalid (if (false? (:file-upload/valid? state))
                             "true" "false")
             :data-state (data-state state props)}
      desc (assoc :aria-describedby desc))))

(defn build-remove-attrs
  "Builds accessible remove button attributes for a file entry."
  [file props]
  {:type "button"
   :disabled (boolean (:file-upload/disabled? props))
   :aria-label (str "Remove " (:file/name file))})

(defn valid-state?
  "Validates a state map against FileUploadState."
  [state]
  (m/validate FileUploadState state))
