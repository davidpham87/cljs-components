(ns cljs-components.ui.dialog
  "Thin Reagent native <dialog> modal, non-modal, and confirm-dialog preset."
  (:require [cljs-components.headless.dialog :as dlg]
            [cljs-components.rf.dialog :as rf-dlg]
            [cljs-components.style.core :as style]
            [cljs-components.ui.button :as btn-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private heading-tags
  #{:h1 :h2 :h3 :h4 :h5 :h6})

(defn- heading-tag
  [props default-tag]
  (let [lvl (:dialog/heading-level props)]
    (if (contains? heading-tags lvl) lvl default-tag)))

(defn- sync-native-dialog!
  [^js el open? modal?]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) modal? (fn? (.-showModal el)))
        (.showModal el)
        (and open? (not is-open?) (not modal?) (fn? (.-show el)))
        (.show el)
        (and (not open?) is-open? (fn? (.-close el)))
        (.close el)))))

(defn- outside-event?
  [^js e ^js el]
  (let [rect (.getBoundingClientRect el)]
    (dlg/point-outside-rect? (.-clientX e) (.-clientY e)
                             {:left (.-left rect) :right (.-right rect)
                              :top (.-top rect) :bottom (.-bottom rect)})))

(defn- closedby-supported?
  []
  (and (exists? js/HTMLDialogElement)
       (js/Object.prototype.hasOwnProperty.call
        (.-prototype js/HTMLDialogElement) "closedBy")))

(defn- handle-native-close!
  [^js e on-close]
  (let [el (.-currentTarget e)
        rv (str (or (.-returnValue el) ""))]
    (set! (.-returnValue el) "")
    (when (fn? on-close) (on-close rv))))

(defn- request-close!
  [el-ref on-close]
  (if-let [el @el-ref]
    (if (and (.-open el) (fn? (.-close el)))
      (.close el "")
      (when (fn? on-close) (on-close "")))
    (when (fn? on-close) (on-close ""))))

(defn- render-dialog-content
  [slots state props el-ref on-close children]
  (let [id (:dialog/id state)
        h-tag (heading-tag props :h1)]
    [:<>
     [:div (style/slot-attrs slots :header)
      (when-let [t (:dialog/title props)]
        [h-tag (style/slot-attrs slots :title nil {:id (dlg/title-id id)}) t])
      [:button (merge (style/slot-attrs slots :close-btn nil
                                        {:type "button"
                                         :aria-label "Close dialog"})
                      {:on-click #(request-close! el-ref on-close)})
       "×"]]
     (when-let [d (:dialog/description props)]
       [:p (style/slot-attrs slots :description nil {:id (dlg/desc-id id)}) d])
     (into [:div (style/slot-attrs slots :body)] children)
     (when-let [f (:dialog/footer props)]
       [:div (style/slot-attrs slots :footer) f])]))

(defn- light-dismiss-handlers
  [light-dismiss? pressed-out]
  {:on-pointer-down
   (fn [^js e]
     (when light-dismiss?
       (reset! pressed-out (outside-event? e (.-currentTarget e)))))
   :on-pointer-up
   (fn [^js e]
     (when (and light-dismiss? @pressed-out
                (outside-event? e (.-currentTarget e)))
       (reset! pressed-out false)
       (.close (.-currentTarget e))))})

(defn- dialog-attrs
  [slots state props el-ref on-close pressed-out]
  (let [open? (boolean (:dialog/open? state))
        modal? (not= false (:dialog/modal? props))
        closedby (:dialog/closedby props)
        light-dismiss? (and modal? (= :any closedby)
                            (not (closedby-supported?)))
        dlg-cls (style/join-classes (:dialog slots) (:class props))
        slots' (cond-> slots (seq dlg-cls) (assoc :dialog dlg-cls))]
    (merge (style/slot-attrs slots' :dialog nil
                             (dlg/build-dialog-attrs state props))
           {:ref (fn [el]
                   (reset! el-ref el)
                   (sync-native-dialog! el open? modal?))
            :on-cancel #(when (= :none closedby) (.preventDefault %))
            :on-close #(handle-native-close! % on-close)}
           (light-dismiss-handlers light-dismiss? pressed-out))))

(defn- render-dialog
  [state on-close props children]
  (r/with-let [pressed-out (atom false)
               el-ref (atom nil)]
    (let [slots (style/resolve-slots props :dialog state)
          attrs (dialog-attrs slots state props el-ref on-close pressed-out)]
      [:dialog attrs
       (render-dialog-content slots state props el-ref on-close children)])))

(defn- modal-dialog-reframe
  [rf-id props children]
  (r/with-let [_ (rf/dispatch-sync [::rf-dlg/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-dlg/state rf-id])
                 (dlg/init-state props))
          on-close (fn [rv]
                     (rf/dispatch-sync [::rf-dlg/close rf-id rv props])
                     (when-let [f (:on-close props)] (f rv)))]
      (render-dialog st on-close props children))
    (finally (rf/dispatch [::rf-dlg/dispose rf-id]))))

(defn modal-dialog
  "Renders a native <dialog> (modal by default, :dialog/modal? false, :rf/id)."
  [props & children]
  (if-let [rf-id (:rf/id props)]
    [modal-dialog-reframe rf-id props children]
    (let [st (dlg/init-state props)]
      (render-dialog st (:on-close props) props children))))

(defn- confirm-footer
  [props]
  (let [sk (:skin props)
        tone (or (:confirm/tone props) :primary)
        c-lbl (or (:confirm/label props) "Confirm")
        x-lbl (or (:cancel/label props) "Cancel")]
    [:form {:method "dialog" :style {:display "flex" :gap "8px"}}
     [btn-ui/button {:skin sk :type "submit" :value "cancel"
                     :auto-focus true} x-lbl]
     [btn-ui/button {:skin sk :variant tone :type "submit"
                     :value "confirm"} c-lbl]]))

(defn- confirm-on-close
  [{:keys [on-confirm on-cancel on-close]}]
  (fn [rv]
    (if (= "confirm" rv)
      (when (fn? on-confirm) (on-confirm))
      (when (fn? on-cancel) (on-cancel)))
    (when (fn? on-close) (on-close rv))))

(defn confirm-dialog
  "Alertdialog preset with safe Cancel focus and :on-confirm/:on-cancel."
  [props & children]
  (let [merged (-> props
                   (assoc :dialog/role (or (:dialog/role props) :alertdialog)
                          :dialog/closedby (or (:dialog/closedby props)
                                               :closerequest)
                          :dialog/heading-level
                          (or (:dialog/heading-level props) :h2)
                          :dialog/footer (or (:dialog/footer props)
                                             (confirm-footer props))
                          :on-close (confirm-on-close props))
                   (dissoc :confirm/label :cancel/label :confirm/tone
                           :on-confirm :on-cancel))]
    (into [modal-dialog merged] children)))
