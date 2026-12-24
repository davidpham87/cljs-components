(ns cljs-components.ui.file-upload
  "Thin Reagent adapter for accessible file upload with drag-and-drop."
  (:require [cljs-components.headless.file-upload :as fu]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- js-file->meta
  [idx ^js f]
  {:file/id (str (.-name f) "-" (.-size f) "-" idx "-" (.-lastModified f))
   :file/name (str (.-name f))
   :file/size (long (or (.-size f) 0))
   :file/type (str (or (.-type f) ""))
   :file/raw f})

(defn- file-list->metas
  [^js file-list]
  (if-not file-list
    []
    (mapv #(js-file->meta % (aget file-list %))
          (range (.-length file-list)))))

(defn- dispatch-files!
  [{:keys [on-change on-error] rf-ev :rf/event rf-err :rf/error-event}
   {:file-upload/keys [files errors]}]
  (when on-change (on-change files))
  (when rf-ev (rf/dispatch (conj rf-ev files)))
  (when (and (seq errors) (fn? on-error)) (on-error errors))
  (when (and (seq errors) rf-err) (rf/dispatch (conj rf-err errors))))

(defn- handle-incoming!
  [st-atom {:file-upload/keys [disabled?] :as props} ^js file-list]
  (when-not disabled?
    (let [metas (file-list->metas file-list)
          nxt (swap! st-atom #(-> % fu/drag-drop (fu/add-files metas props)))]
      (dispatch-files! props nxt))))

(defn- render-file-item
  [slots {fid :file/id fname :file/name fsize :file/size :as file}
   on-remove {:file-upload/keys [remove-label] :as props}]
  ^{:key fid}
  [:li (style/slot-attrs slots :item)
   [:span (style/slot-attrs slots :item-name) fname]
   [:span (style/slot-attrs slots :item-size) (fu/format-bytes fsize)]
   [:button (merge (style/slot-attrs slots :remove-btn)
                   (fu/build-remove-attrs file props)
                   {:on-click #(on-remove fid)})
    (or remove-label "Remove")]])

(defn- render-errors
  [slots id errors]
  (when (seq errors)
    [:div (style/slot-attrs slots :error nil
                            {:id (fu/error-id id) :role "alert"})
     (for [[idx {msg :error/message}] (map-indexed vector errors)]
       ^{:key idx}
       [:div (str msg)])]))

(defn- drop-handlers
  [st-atom {:file-upload/keys [disabled?] :as props}]
  {:on-drag-enter (fn [^js e]
                    (.preventDefault e)
                    (when-not disabled? (swap! st-atom fu/drag-enter)))
   :on-drag-over (fn [^js e] (.preventDefault e))
   :on-drag-leave (fn [^js e]
                    (.preventDefault e)
                    (when-not disabled? (swap! st-atom fu/drag-leave)))
   :on-drop (fn [^js e]
              (.preventDefault e)
              (handle-incoming! st-atom props (.. e -dataTransfer -files)))})

(defn- render-dropzone
  [slots {id :file-upload/id :as st} st-atom input-ref s-attr
   {:file-upload/keys [label hint] :as props}]
  (let [on-pick #(when-let [^js el @input-ref] (.click el))
        on-change (fn [^js e]
                    (handle-incoming! st-atom props (.. e -target -files))
                    (set! (.. e -target -value) ""))]
    [:div (merge (style/slot-attrs slots :dropzone s-attr)
                 (drop-handlers st-atom props))
     [:input (merge (style/slot-attrs slots :input)
                    (fu/build-input-attrs st props)
                    {:ref #(reset! input-ref %) :on-change on-change})]
     [:button (merge (style/slot-attrs slots :trigger s-attr)
                     (fu/build-trigger-attrs st props)
                     {:on-click on-pick})
      (or label "Upload file")]
     (when hint
       [:div (style/slot-attrs slots :hint nil {:id (fu/hint-id id)}) hint])]))

(defn- render-body
  [{:file-upload/keys [id files errors] :as st} st-atom input-ref props]
  (let [slots (style/resolve-slots props :file-upload st)
        s-attr {:data-state (fu/data-state st props)}
        on-remove (fn [fid]
                    (let [nxt (swap! st-atom fu/remove-file fid)]
                      (dispatch-files! props nxt)))]
    [:div (style/slot-attrs slots :root s-attr)
     [render-dropzone slots st st-atom input-ref s-attr props]
     (when (seq files)
       [:ul (style/slot-attrs slots :list)
        (doall (map #(render-file-item slots % on-remove props) files))])
     (render-errors slots id errors)]))

(defn file-upload
  "Renders an accessible file upload pill/dropzone (Controlled or :rf/event)."
  [{:file-upload/keys [files] :as props}]
  (r/with-let [st-atom (r/atom (fu/init-state props))
               input-ref (atom nil)]
    (when (contains? props :file-upload/files)
      (let [cur @st-atom
            nxt (fu/reconcile-external cur files)]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-body @st-atom st-atom input-ref props)))
