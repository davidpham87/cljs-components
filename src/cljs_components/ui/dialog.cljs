(ns cljs-components.ui.dialog
  "Thin Reagent native modal <dialog> with accessible title & return value."
  (:require [cljs-components.headless.dialog :as dlg]
            [cljs-components.rf.dialog :as rf-dlg]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- sync-native-dialog!
  [^js el open?]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) (fn? (.-showModal el)))
        (.showModal el)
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
    (when on-close (on-close rv))))

(defn- render-dialog-content
  [slots state props on-close children]
  (let [id (:dialog/id state)]
    [:<>
     [:div (style/slot-attrs slots :header)
      (when-let [t (:dialog/title props)]
        [:h1 (style/slot-attrs slots :title nil {:id (dlg/title-id id)}) t])
      [:button (merge (style/slot-attrs slots :close-btn nil
                                        {:type "button"
                                         :auto-focus true
                                         :aria-label "Close dialog"})
                      {:on-click #(when on-close (on-close ""))})
       "×"]]
     (when-let [d (:dialog/description props)]
       [:p (style/slot-attrs slots :description nil {:id (dlg/desc-id id)}) d])
     (into [:div (style/slot-attrs slots :body)] children)
     (when-let [f (:dialog/footer props)]
       [:div (style/slot-attrs slots :footer) f])]))

(defn- dialog-attrs
  [slots state props on-close pressed-out]
  (let [open? (boolean (:dialog/open? state))
        light-dismiss? (and (= :any (:dialog/closedby props))
                            (not (closedby-supported?)))]
    (merge (style/slot-attrs slots :dialog nil
                             (dlg/build-dialog-attrs state props))
           {:ref #(sync-native-dialog! % open?)
            :on-close #(handle-native-close! % on-close)
            :on-pointer-down
            (fn [^js e]
              (when light-dismiss?
                (reset! pressed-out (outside-event? e (.-currentTarget e)))))
            :on-pointer-up
            (fn [^js e]
              (when (and light-dismiss? @pressed-out
                         (outside-event? e (.-currentTarget e)))
                (reset! pressed-out false)
                (.close (.-currentTarget e))))})))

(defn- render-dialog
  [state on-close props children]
  (r/with-let [pressed-out (atom false)]
    (let [slots (style/resolve-slots props :dialog state)
          attrs (dialog-attrs slots state props on-close pressed-out)]
      [:dialog attrs
       (render-dialog-content slots state props on-close children)])))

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
  "Renders a native modal <dialog> (controlled via :dialog/open? or :rf/id)."
  [props & children]
  (if-let [rf-id (:rf/id props)]
    [modal-dialog-reframe rf-id props children]
    (let [st (dlg/init-state props)]
      (render-dialog st (:on-close props) props children))))
