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
  [{lvl :dialog/heading-level} default-tag]
  (if (contains? heading-tags lvl) lvl default-tag))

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
  [slots {id :dialog/id} {:dialog/keys [title description footer] :as props}
   el-ref on-close children]
  (let [h-tag (heading-tag props :h1)]
    [:<>
     [:div (style/slot-attrs slots :header)
      (when title
        [h-tag (style/slot-attrs slots :title nil {:id (dlg/title-id id)})
         title])
      [:button (merge (style/slot-attrs slots :close-btn nil
                                        {:type "button"
                                         :aria-label "Close dialog"})
                      {:on-click #(request-close! el-ref on-close)}) "×"]]
     (when description
       [:p (style/slot-attrs slots :description nil {:id (dlg/desc-id id)})
        description])
     (into [:div (style/slot-attrs slots :body)] children)
     (when footer [:div (style/slot-attrs slots :footer) footer])]))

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
  [slots {:dialog/keys [open?] :as state}
   {:dialog/keys [modal? closedby] cls :class :as props}
   el-ref on-close pressed-out]
  (let [is-open? (boolean open?)
        is-modal? (not= false modal?)
        light-dismiss? (and is-modal? (= :any closedby)
                            (not (closedby-supported?)))
        dlg-cls (style/join-classes (:dialog slots) cls)
        slots' (cond-> slots (seq dlg-cls) (assoc :dialog dlg-cls))]
    (merge (style/slot-attrs slots' :dialog nil
                             (dlg/build-dialog-attrs state props))
           {:ref (fn [el]
                   (reset! el-ref el)
                   (sync-native-dialog! el is-open? is-modal?))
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
  [rf-id {:keys [on-close] :as props} children]
  (r/with-let [_ (rf/dispatch-sync [::rf-dlg/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-dlg/state rf-id])
                 (dlg/init-state props))
          handle-close (fn [rv]
                         (rf/dispatch-sync [::rf-dlg/close rf-id rv props])
                         (when on-close (on-close rv)))]
      (render-dialog st handle-close props children))
    (finally (rf/dispatch [::rf-dlg/dispose rf-id]))))

(defn modal-dialog
  "Renders a native <dialog> (modal by default, :dialog/modal? false, :rf/id)."
  [{rf-id :rf/id :keys [on-close] :as props} & children]
  (if rf-id
    [modal-dialog-reframe rf-id props children]
    (render-dialog (dlg/init-state props) on-close props children)))

(defn- confirm-footer
  [{sk :skin :confirm/keys [tone label] cancel-lbl :cancel/label}]
  [:form {:method "dialog" :style {:display "flex" :gap "8px"}}
   [btn-ui/button {:skin sk :type "submit" :value "cancel" :auto-focus true}
    (or cancel-lbl "Cancel")]
   [btn-ui/button {:skin sk :variant (or tone :primary) :type "submit"
                   :value "confirm"}
    (or label "Confirm")]])

(defn- confirm-on-close
  [{:keys [on-confirm on-cancel on-close]}]
  (fn [rv]
    (if (= "confirm" rv)
      (when (fn? on-confirm) (on-confirm))
      (when (fn? on-cancel) (on-cancel)))
    (when (fn? on-close) (on-close rv))))

(defn confirm-dialog
  "Alertdialog preset with safe Cancel focus and :on-confirm/:on-cancel."
  [{:dialog/keys [role closedby heading-level footer] :as props} & children]
  (let [merged (-> props
                   (assoc :dialog/role (or role :alertdialog)
                          :dialog/closedby (or closedby :closerequest)
                          :dialog/heading-level (or heading-level :h2)
                          :dialog/footer (or footer (confirm-footer props))
                          :on-close (confirm-on-close props))
                   (dissoc :confirm/label :cancel/label :confirm/tone
                           :on-confirm :on-cancel))]
    (into [modal-dialog merged] children)))
