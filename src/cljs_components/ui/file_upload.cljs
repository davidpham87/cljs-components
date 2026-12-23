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
  [props nxt]
  (let [files (:file-upload/files nxt)
        errs (:file-upload/errors nxt)]
    (when-let [f (:on-change props)]
      (f files))
    (when-let [ev (:rf/event props)]
      (rf/dispatch (conj ev files)))
    (when (and (seq errs) (fn? (:on-error props)))
      ((:on-error props) errs))
    (when (and (seq errs) (:rf/error-event props))
      (rf/dispatch (conj (:rf/error-event props) errs)))))

(defn- handle-incoming!
  [st-atom props ^js file-list]
  (when-not (:file-upload/disabled? props)
    (let [metas (file-list->metas file-list)
          nxt (swap! st-atom #(-> % fu/drag-drop (fu/add-files metas props)))]
      (dispatch-files! props nxt))))

(defn- render-file-item
  [slots file on-remove props]
  ^{:key (:file/id file)}
  [:li (style/slot-attrs slots :item)
   [:span (style/slot-attrs slots :item-name) (:file/name file)]
   [:span (style/slot-attrs slots :item-size)
    (fu/format-bytes (:file/size file))]
   [:button (merge (style/slot-attrs slots :remove-btn)
                   (fu/build-remove-attrs file props)
                   {:on-click #(on-remove (:file/id file))})
    (or (:file-upload/remove-label props) "Remove")]])

(defn- render-errors
  [slots id errors]
  (when (seq errors)
    [:div (style/slot-attrs slots :error nil
                            {:id (fu/error-id id) :role "alert"})
     (for [[idx err] (map-indexed vector errors)]
       ^{:key idx}
       [:div (str (:error/message err))])]))

(defn- drop-handlers
  [st-atom props]
  {:on-drag-enter (fn [^js e]
                    (.preventDefault e)
                    (when-not (:file-upload/disabled? props)
                      (swap! st-atom fu/drag-enter)))
   :on-drag-over (fn [^js e]
                   (.preventDefault e))
   :on-drag-leave (fn [^js e]
                    (.preventDefault e)
                    (when-not (:file-upload/disabled? props)
                      (swap! st-atom fu/drag-leave)))
   :on-drop (fn [^js e]
              (.preventDefault e)
              (handle-incoming! st-atom props
                                (.. e -dataTransfer -files)))})

(defn- render-dropzone
  [slots st st-atom input-ref s-attr props]
  (let [id (:file-upload/id st)
        on-pick #(when-let [^js el @input-ref] (.click el))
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
      (or (:file-upload/label props) "Upload file")]
     (when-let [hint (:file-upload/hint props)]
       [:div (style/slot-attrs slots :hint nil {:id (fu/hint-id id)}) hint])]))

(defn- render-body
  [st st-atom input-ref props]
  (let [slots (style/resolve-slots props :file-upload st)
        id (:file-upload/id st)
        s-attr {:data-state (fu/data-state st props)}
        on-remove (fn [fid]
                    (let [nxt (swap! st-atom fu/remove-file fid)]
                      (dispatch-files! props nxt)))]
    [:div (style/slot-attrs slots :root s-attr)
     [render-dropzone slots st st-atom input-ref s-attr props]
     (when (seq (:file-upload/files st))
       [:ul (style/slot-attrs slots :list)
        (doall
         (map #(render-file-item slots % on-remove props)
              (:file-upload/files st)))])
     (render-errors slots id (:file-upload/errors st))]))

(defn file-upload
  "Renders an accessible file upload pill/dropzone (Controlled or :rf/event)."
  [props]
  (r/with-let [st-atom (r/atom (fu/init-state props))
               input-ref (atom nil)]
    (when (contains? props :file-upload/files)
      (let [cur @st-atom
            nxt (fu/reconcile-external cur (:file-upload/files props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (render-body @st-atom st-atom input-ref props)))
