(ns cljs-components.ui.overlay
  "Thin Reagent fullscreen stage overlay reusing Wave 4 controls-panel."
  (:require [cljs-components.headless.overlay :as ov]
            [cljs-components.rf.overlay :as rf-ov]
            [cljs-components.style.core :as style]
            [cljs-components.ui.controls :as ctrl-ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- mini-actions
  [slots set-mode!]
  [:div (style/slot-attrs slots :mini-bar)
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
  [slots state set-mode! toggle-ctrl! toggle-pause! props]
  (let [mode (:overlay/stage-mode state)
        paused? (:overlay/paused? state)
        next-mode (if (= mode :fullscreen) :theater :fullscreen)
        lbl (or (:overlay/aria-label props) "Stage controls")]
    [:div (style/slot-attrs slots :toolbar nil
                            {:role "toolbar" :aria-label lbl})
     (toolbar-btn slots (ov/build-pause-btn-attrs state)
                  (if paused? "Resume" "Pause") toggle-pause!)
     (toolbar-btn slots (ov/build-controls-trigger-attrs state)
                  "Controls" toggle-ctrl!)
     (toolbar-btn slots {:type "button"}
                  (if (= mode :fullscreen) "Window Fill" "Browser FS")
                  #(set-mode! next-mode))
     (toolbar-btn slots {:type "button" :aria-label "Exit fullscreen"}
                  "Exit" #(set-mode! :normal))]))

(defn- drawer-view
  [slots state toggle-ctrl! props]
  [:aside (style/slot-attrs slots :drawer nil
                            {:id (ov/drawer-id (:overlay/id state))
                             :role "region"
                             :aria-label "Overlay controls"})
   [:div (style/slot-attrs slots :drawer-header)
    [:strong (style/slot-attrs slots :title)
     (or (:overlay/title props) "Parameters")]
    [:button (merge (style/slot-attrs slots :btn nil
                                      {:type "button"
                                       :aria-label "Hide controls"})
                    {:on-click toggle-ctrl!})
     "×"]]
   (when (seq (:controls/specs props))
     [ctrl-ui/controls-panel
      (select-keys props [:controls/id :controls/specs :controls/params
                          :controls/defaults :on-change-param :on-reset
                          :skin :slots :slot-mode])])])

(defn- render-overlay
  [state set-mode! toggle-ctrl! toggle-pause! props]
  (let [slots (style/resolve-slots props :overlay state)
        mode (:overlay/stage-mode state)]
    [:div (style/slot-attrs slots :root nil
                            {:data-stage-mode (name mode)})
     (if (= :normal mode)
       (mini-actions slots set-mode!)
       [:<>
        (toolbar-view slots state set-mode! toggle-ctrl! toggle-pause! props)
        (when (:overlay/controls-open? state)
          (drawer-view slots state toggle-ctrl! props))])]))

(defn- overlay-reframe
  [rf-id props]
  (r/with-let [_ (rf/dispatch-sync [::rf-ov/init rf-id props])]
    (let [st (or @(rf/subscribe [::rf-ov/state rf-id]) (ov/init-state props))
          set-mode! #(rf/dispatch-sync [::rf-ov/set-stage-mode rf-id % props])
          t-ctrl! #(rf/dispatch-sync [::rf-ov/toggle-controls rf-id props])
          t-pause! #(rf/dispatch-sync [::rf-ov/toggle-paused rf-id props])]
      (render-overlay st set-mode! t-ctrl! t-pause! props))
    (finally (rf/dispatch [::rf-ov/dispose rf-id]))))

(defn fullscreen-overlay
  "Renders normal expand actions or floating toolbar/controls drawer."
  [props]
  (if-let [rf-id (:rf/id props)]
    [overlay-reframe rf-id props]
    (r/with-let [st-atom (r/atom (ov/init-state props))]
      (let [set-mode! #(swap! st-atom ov/set-stage-mode %)
            t-ctrl! #(swap! st-atom ov/toggle-controls)
            t-pause! #(swap! st-atom ov/toggle-paused)]
        (render-overlay @st-atom set-mode! t-ctrl! t-pause! props)))))
