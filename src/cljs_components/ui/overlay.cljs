(ns cljs-components.ui.overlay
  "Thin Reagent fullscreen stage overlay with Fullscreen API & inert lock."
  (:require [cljs-components.headless.overlay :as ov]
            [cljs-components.rf.overlay :as rf-ov]
            [cljs-components.style.core :as style]
            [cljs-components.ui.controls :as ctrl-ui]
            [cljs-components.util.dom :as dom]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- isolate-attrs
  [{:overlay/keys [isolate-events?]}]
  (when isolate-events?
    {:on-pointer-down #(.stopPropagation %)
     :on-wheel #(.stopPropagation %)}))

(defn- mini-actions
  [slots set-mode! props]
  [:div (merge (style/slot-attrs slots :mini-bar) (isolate-attrs props))
   [:button (merge (style/slot-attrs slots :btn nil
                                     {:type "button"
                                      :aria-label "Fill window"})
                   {:on-click #(set-mode! :theater)})
    "Fill"]
   [:button (merge (style/slot-attrs slots :btn nil
                                     {:type "button"
                                      :aria-label "Enter fullscreen"})
                   {:on-click #(set-mode! :fullscreen)})
    "Fullscreen"]])

(defn- toolbar-btn
  [slots attrs label on-click]
  [:button (merge (style/slot-attrs slots :btn nil attrs)
                  {:on-click on-click})
   label])

(defn- toolbar-view
  [slots {:overlay/keys [stage-mode paused?] :as state}
   set-mode! toggle-ctrl! toggle-pause!
   {:overlay/keys [aria-label] :as props}]
  (let [next-mode (if (= stage-mode :fullscreen) :theater :fullscreen)
        lbl (or aria-label "Stage controls")]
    [:div (merge (style/slot-attrs slots :toolbar nil
                                   {:role "toolbar" :aria-label lbl})
                 (isolate-attrs props))
     (toolbar-btn slots (ov/build-pause-btn-attrs state)
                  (if paused? "Resume" "Pause") toggle-pause!)
     (toolbar-btn slots (ov/build-controls-trigger-attrs state)
                  "Controls" toggle-ctrl!)
     (toolbar-btn slots {:type "button"}
                  (if (= stage-mode :fullscreen) "Window Fill" "Browser FS")
                  #(set-mode! next-mode))
     (toolbar-btn slots {:type "button" :aria-label "Exit fullscreen"}
                  "Exit" #(set-mode! :normal))]))

(defn- drawer-nav-group
  [slots {:overlay/keys [items active-id] :keys [on-select-item]}]
  (when-let [{:keys [prev-id next-id]}
             (ov/build-prev-next-ids items active-id)]
    (let [go #(when on-select-item (on-select-item %))]
      [:<>
       (toolbar-btn slots {:type "button" :aria-label "Previous item"}
                    "‹" #(go prev-id))
       (toolbar-btn slots {:type "button" :aria-label "Next item"}
                    "›" #(go next-id))])))

(defn- nested-controls-props
  [{ctrl-slots :controls/slots ctrl-mode :controls/slot-mode :as props}]
  (cond-> (select-keys props [:controls/id :controls/specs :controls/params
                              :controls/defaults :controls/reset-label
                              :controls/show-reset? :on-change-param
                              :on-reset :skin])
    ctrl-slots (assoc :slots ctrl-slots)
    ctrl-mode (assoc :slot-mode ctrl-mode)))

(defn- drawer-view
  [slots {:overlay/keys [id] :as state} toggle-ctrl!
   {:overlay/keys [title] :controls/keys [specs] :as props}]
  [:aside (merge (style/slot-attrs slots :drawer nil
                                   {:id (ov/drawer-id id)
                                    :role "region"
                                    :aria-label "Overlay controls"})
                 (isolate-attrs props))
   [:div (style/slot-attrs slots :drawer-header)
    [:strong (style/slot-attrs slots :title)
     (or title "Parameters")]
    [:div (style/slot-attrs slots :nav-group)
     (drawer-nav-group slots props)
     (toolbar-btn slots {:type "button" :aria-label "Hide controls"}
                  "×" toggle-ctrl!)]]
   (when (seq specs)
     [ctrl-ui/controls-panel (nested-controls-props props)])])

(defn- sync-fullscreen-and-inert!
  [root-el mode restore-ref set-mode!]
  (when root-el
    (let [fs-el (dom/fullscreen-element)]
      (cond
        (and (= mode :fullscreen) (not= fs-el root-el))
        (dom/request-fullscreen! root-el (fn [_] (set-mode! :theater)))
        (and (not= mode :fullscreen) (= fs-el root-el))
        (dom/exit-fullscreen!)))
    (if (not= mode :normal)
      (when (nil? @restore-ref)
        (reset! restore-ref (dom/set-siblings-inert! root-el)))
      (when-let [restore! @restore-ref]
        (reset! restore-ref nil)
        (restore!)))))

(defn- attach-overlay-listeners!
  [mode-ref set-mode!]
  (when (and (exists? js/document) (exists? js/window))
    (let [on-fs #(when (and (nil? (dom/fullscreen-element))
                            (= @mode-ref :fullscreen))
                   (set-mode! :normal))
          on-key (fn [^js e]
                   (when (and (= "Escape" (.-key e))
                              (not= @mode-ref :normal))
                     (set-mode! :normal)))]
      (.addEventListener js/document "fullscreenchange" on-fs)
      (.addEventListener js/window "keydown" on-key)
      (fn []
        (.removeEventListener js/document "fullscreenchange" on-fs)
        (.removeEventListener js/window "keydown" on-key)))))

(defn- overlay-chrome
  [slots {:overlay/keys [stage-mode controls-open?] :as state}
   set-mode! t-ctrl! t-pause! props]
  (if (= :normal stage-mode)
    (mini-actions slots set-mode! props)
    [:<>
     (toolbar-view slots state set-mode! t-ctrl! t-pause! props)
     (when controls-open?
       (drawer-view slots state t-ctrl! props))]))

(defn- init-shell-refs
  []
  {:root (atom nil) :restore (atom nil) :mode (atom :normal)
   :set-mode (atom nil) :unlisten (atom nil)})

(defn- shell-sync!
  [{:keys [mode set-mode root restore]} {:overlay/keys [stage-mode]} cur-set!]
  (reset! mode stage-mode)
  (reset! set-mode cur-set!)
  (sync-fullscreen-and-inert! @root stage-mode restore cur-set!))

(defn- shell-mount!
  [{:keys [mode set-mode unlisten] :as refs} this]
  (let [[_ cur-st cur-set!] (r/argv this)
        cb #(when-let [f @set-mode] (f %))]
    (shell-sync! refs cur-st cur-set!)
    (reset! unlisten (attach-overlay-listeners! mode cb))))

(defn- shell-render
  [{:keys [root]} {:overlay/keys [stage-mode] :as st} s-mode! tc! tp! p kids]
  (let [slots (style/resolve-slots p :overlay st)
        root-attrs (merge (style/slot-attrs
                           slots :root nil
                           {:data-stage-mode (name stage-mode)})
                          {:ref #(reset! root %)})]
    (into [:div root-attrs (overlay-chrome slots st s-mode! tc! tp! p)]
          kids)))

(defn- make-overlay-shell
  []
  (let [{:keys [unlisten restore] :as refs} (init-shell-refs)]
    (r/create-class
     {:display-name "cljs-components-overlay-shell"
      :component-did-mount #(shell-mount! refs %)
      :component-did-update
      (fn [this _]
        (let [[_ nxt-st nxt-set!] (r/argv this)]
          (shell-sync! refs nxt-st nxt-set!)))
      :component-will-unmount
      (fn [_]
        (when-let [u! @unlisten] (u!))
        (when-let [r! @restore] (r!) (reset! restore nil)))
      :reagent-render
      (fn [st s-mode! tc! tp! p kids]
        (shell-render refs st s-mode! tc! tp! p kids))})))

(defn- overlay-reframe
  [rf-id {:keys [on-mode-change on-toggle-controls on-toggle-paused] :as props}
   children]
  (r/with-let [_ (rf/dispatch-sync [::rf-ov/init rf-id props])
               shell (make-overlay-shell)]
    (let [st (or @(rf/subscribe [::rf-ov/state rf-id]) (ov/init-state props))
          set-m! #(do (rf/dispatch-sync [::rf-ov/set-stage-mode rf-id % props])
                      (when on-mode-change (on-mode-change %)))
          t-c! #(do (rf/dispatch-sync [::rf-ov/toggle-controls rf-id props])
                    (when on-toggle-controls (on-toggle-controls)))
          t-p! #(do (rf/dispatch-sync [::rf-ov/toggle-paused rf-id props])
                    (when on-toggle-paused (on-toggle-paused)))]
      [shell st set-m! t-c! t-p! props children])
    (finally (rf/dispatch [::rf-ov/dispose rf-id]))))

(defn- reconcile-local-mode
  [{:overlay/keys [last-ext-mode] :as st}
   {:overlay/keys [stage-mode] :as props}]
  (if (and (contains? props :overlay/stage-mode)
           (not= stage-mode last-ext-mode))
    (-> (ov/set-stage-mode st stage-mode)
        (assoc :overlay/last-ext-mode stage-mode))
    st))

(defn- overlay-local
  [{:keys [on-mode-change on-toggle-controls on-toggle-paused]
    :overlay/keys [stage-mode] :as props}
   children]
  (r/with-let [st-atom (r/atom (assoc (ov/init-state props)
                                      :overlay/last-ext-mode stage-mode))
               shell (make-overlay-shell)]
    (let [st (reconcile-local-mode @st-atom props)
          upd! (fn [f & args]
                 (swap! st-atom #(apply f (reconcile-local-mode % props) args)))
          set-m! #(do (upd! ov/set-stage-mode %)
                      (when on-mode-change (on-mode-change %)))
          t-c! #(do (upd! ov/toggle-controls)
                    (when on-toggle-controls (on-toggle-controls)))
          t-p! #(do (upd! ov/toggle-paused)
                    (when on-toggle-paused (on-toggle-paused)))]
      [shell st set-m! t-c! t-p! props children])))

(defn fullscreen-overlay
  "Renders normal expand actions or floating toolbar/controls drawer.
   Accepts optional stage body children after props."
  [{rf-id :rf/id :as props} & children]
  (if rf-id
    [overlay-reframe rf-id props children]
    [overlay-local props children]))
