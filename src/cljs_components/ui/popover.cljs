(ns cljs-components.ui.popover
  "Thin Reagent popover with native popover=auto and graceful fallback."
  (:require [cljs-components.headless.popover :as pop]
            [cljs-components.rf.popover :as rf-pop]
            [cljs-components.style.core :as style]
            [clojure.string :as str]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- anchor-name
  [id]
  (let [safe (str/replace (str (or id "cc-popover")) #"[^a-zA-Z0-9_-]" "-")]
    (str "--cc-pop-" safe)))

(defn- native-popover-supported?
  [^js el]
  (and el (fn? (.-showPopover el)) (fn? (.-hidePopover el))))

(defn- native-popover-open?
  [^js el]
  (try
    (boolean (and el (fn? (.-matches el)) (.matches el ":popover-open")))
    (catch :default _ false)))

(defn- sync-native-popover!
  [^js el open?]
  (when (native-popover-supported? el)
    (let [is-open? (native-popover-open? el)]
      (try
        (cond
          (and open? (not is-open?)) (.showPopover el)
          (and (not open?) is-open?) (.hidePopover el))
        (catch :default _ nil)))))

(defn- focus-trigger!
  [trigger-ref]
  (when-let [el @trigger-ref]
    (when (fn? (.-focus el))
      (.focus el))))

(defn- attach-outside-listener!
  [root-ref content-ref light-dismiss? on-close]
  (when (and light-dismiss? (exists? js/document))
    (let [handler (fn [^js e]
                    (let [root @root-ref
                          tgt (.-target e)]
                      (when (and root tgt
                                 (not (native-popover-supported? @content-ref))
                                 (not (.contains root tgt)))
                        (on-close false))))]
      (.addEventListener js/document "pointerdown" handler)
      handler)))

(defn- detach-outside-listener!
  [handler]
  (when (and handler (exists? js/document))
    (.removeEventListener js/document "pointerdown" handler)))

(defn- content-attrs
  [slots st props content-ref close!]
  (let [base (style/slot-attrs slots :content nil
                               (pop/build-content-attrs st props))
        an (anchor-name (:popover/id st))
        st-map (merge (:style base) {:positionAnchor an})]
    (merge base
           {:style st-map
            :ref (fn [el]
                   (reset! content-ref el)
                   (sync-native-popover! el (:popover/open? st)))
            :on-toggle (fn [^js e]
                         (when (and (= "closed" (.-newState e))
                                    (:popover/open? st))
                           (close! false)))
            :on-key-down (fn [^js e]
                           (let [res (pop/on-key-down st (.-key e))]
                             (when (:prevent-default? res) (.preventDefault e))
                             (when (:close? res)
                               (close! (:restore-focus? res)))))})))

(defn- render-popover-content
  [slots st props content-ref trigger-ref on-set-open children]
  (let [close! (fn [restore?]
                 (on-set-open false)
                 (when restore? (focus-trigger! trigger-ref)))
        c-attrs (content-attrs slots st props content-ref close!)]
    [:div c-attrs
     (when (not= false (:popover/show-close? props))
       [:button (style/slot-attrs
                 slots :close-btn nil
                 {:type "button"
                  :aria-label (or (:popover/close-label props) "Close")
                  :on-click #(close! true)})
        "×"])
     (into [:<>] children)]))

(defn- render-popover-body
  [st props refs on-set-open children]
  (let [{:keys [root-ref trigger-ref content-ref]} refs
        open? (boolean (:popover/open? st))
        slots (style/resolve-slots props :popover st)
        an (anchor-name (:popover/id st))
        ds {:data-state (if open? "open" "closed")
            :data-placement (name (:popover/placement st))}
        t-base (style/slot-attrs slots :trigger nil
                                 (pop/build-trigger-attrs st props))
        t-attrs (merge t-base
                       {:style (merge (:style t-base) {:anchorName an})
                        :ref #(reset! trigger-ref %)
                        :on-click #(on-set-open (not open?))})]
    [:div (merge (style/slot-attrs slots :root ds)
                 {:ref #(reset! root-ref %)})
     [:button t-attrs (or (:popover/trigger props) "Open")]
     (render-popover-content slots st props content-ref trigger-ref
                             on-set-open children)]))

(defn- render-popover
  [st on-set-open props children]
  (r/with-let [refs {:root-ref (atom nil)
                     :trigger-ref (atom nil)
                     :content-ref (atom nil)}
               outside-fn (atom nil)]
    (let [open? (boolean (:popover/open? st))
          light? (not= false (:popover/light-dismiss? st))]
      (detach-outside-listener! @outside-fn)
      (reset! outside-fn (when (and open? light?)
                           (attach-outside-listener!
                            (:root-ref refs) (:content-ref refs)
                            true on-set-open)))
      (render-popover-body st props refs on-set-open children))
    (finally (detach-outside-listener! @outside-fn))))

(defn- popover-reframe
  [rf-id props children]
  (r/with-let [_ (rf/dispatch-sync [::rf-pop/init rf-id props])]
    (when (contains? props :popover/open?)
      (rf/dispatch-sync
       [::rf-pop/reconcile rf-id (:popover/open? props) props]))
    (let [st (or @(rf/subscribe [::rf-pop/state rf-id])
                 (pop/init-state props))
          on-set (fn [open?]
                   (rf/dispatch-sync
                    [(if open? ::rf-pop/open ::rf-pop/close) rf-id props])
                   (when-let [f (:on-open-change props)] (f open?)))]
      (render-popover st on-set props children))
    (finally (rf/dispatch [::rf-pop/dispose rf-id]))))

(defn- popover-local
  [props children]
  (r/with-let [st-atom (r/atom (pop/init-state props))]
    (when (contains? props :popover/open?)
      (let [cur @st-atom
            nxt (pop/reconcile-external cur (:popover/open? props))]
        (when-not (identical? cur nxt) (reset! st-atom nxt))))
    (let [on-set (fn [open?]
                   (swap! st-atom
                          (if open? pop/open-popover pop/close-popover))
                   (when-let [f (:on-open-change props)] (f open?))
                   (when-let [ev (:rf/event props)]
                     (rf/dispatch (conj ev open?))))]
      (render-popover @st-atom on-set props children))))

(defn popover
  "Renders an accessible popover in Controlled or Re-frame mode."
  [props & children]
  (if-let [rf-id (:rf/id props)]
    [popover-reframe rf-id props children]
    [popover-local props children]))
