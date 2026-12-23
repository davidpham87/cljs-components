(ns cljs-components.ui.sheet
  "Thin Reagent native <dialog> side/bottom drawer sheet adapter."
  (:require [cljs-components.headless.sheet :as sheet]
            [cljs-components.rf.sheet :as rf-sheet]
            [cljs-components.style.core :as style]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(def ^:private heading-tags
  #{:h1 :h2 :h3 :h4 :h5 :h6})

(defn- heading-tag
  [props default-tag]
  (let [lvl (:sheet/heading-level props)]
    (if (contains? heading-tags lvl) lvl default-tag)))

(defn- sync-native-dialog!
  [^js el open?]
  (when el
    (let [is-open? (boolean (.-open el))]
      (cond
        (and open? (not is-open?) (fn? (.-showModal el))) (.showModal el)
        (and (not open?) is-open? (fn? (.-close el))) (.close el)))))

(defn- outside-event?
  [^js e ^js el]
  (let [rect (.getBoundingClientRect el)]
    (sheet/point-outside-rect? (.-clientX e) (.-clientY e)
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

(defn- render-sheet-panel
  [slots st props el-ref on-close children]
  (let [id (:sheet/id st)
        h-tag (heading-tag props :h2)]
    [:div (style/slot-attrs slots :panel {:data-side (name (:sheet/side st))})
     [:div (style/slot-attrs slots :header)
      (when-let [t (:sheet/title props)]
        [h-tag (style/slot-attrs slots :title nil {:id (sheet/title-id id)}) t])
      [:button (merge (style/slot-attrs slots :close-btn nil
                                        {:type "button"
                                         :aria-label "Close sheet"})
                      {:on-click #(request-close! el-ref on-close)})
       "×"]]
     (when-let [d (:sheet/description props)]
       [:p (style/slot-attrs slots :description nil
                             {:id (sheet/desc-id id)}) d])
     (into [:div (style/slot-attrs slots :body)] children)
     (when-let [f (:sheet/footer props)]
       [:div (style/slot-attrs slots :footer) f])]))

(defn- render-sheet
  [st on-close props children]
  (r/with-let [pressed-out (atom false)
               el-ref (atom nil)]
    (let [open? (boolean (:sheet/open? st))
          closedby (or (:sheet/closedby props) :any)
          light? (and (= :any closedby) (not (closedby-supported?)))
          slots (style/resolve-slots props :sheet st :dialog)
          attrs (merge (style/slot-attrs slots :dialog nil
                                         (sheet/build-dialog-attrs st props))
                       {:ref (fn [el]
                               (reset! el-ref el)
                               (sync-native-dialog! el open?))
                        :on-cancel #(when (= :none closedby)
                                      (.preventDefault %))
                        :on-close #(handle-native-close! % on-close)}
                       (light-dismiss-handlers light? pressed-out))]
      [:dialog attrs
       (render-sheet-panel slots st props el-ref on-close children)])))

(defn- sheet-reframe
  [rf-id props children]
  (r/with-let [_ (rf/dispatch-sync [::rf-sheet/init rf-id props])]
    (when (contains? props :sheet/open?)
      (rf/dispatch-sync
       [::rf-sheet/reconcile rf-id (:sheet/open? props) props]))
    (let [st (or @(rf/subscribe [::rf-sheet/state rf-id])
                 (sheet/init-state props))
          on-close (fn [rv]
                     (rf/dispatch-sync [::rf-sheet/close rf-id rv props])
                     (when-let [f (:on-close props)] (f rv)))]
      (render-sheet st on-close props children))
    (finally (rf/dispatch [::rf-sheet/dispose rf-id]))))

(defn sheet
  "Renders a native <dialog> side/bottom drawer sheet."
  [props & children]
  (if-let [rf-id (:rf/id props)]
    [sheet-reframe rf-id props children]
    (let [st (sheet/init-state props)]
      (render-sheet st (:on-close props) props children))))
