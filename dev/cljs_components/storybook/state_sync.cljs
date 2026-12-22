(ns cljs-components.storybook.state-sync
  "Interactive Storybook demo comparing Re-frame vs local input state sync."
  (:require [cljs-components.rf.text-input :as rf-in]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.badge :as badge-ui]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.code-input :as code-ui]
            [cljs-components.ui.inspector :as insp-ui]
            [cljs-components.ui.text-input :as ui]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- rf-panel-actions
  [sk rf-id ext-val counter]
  (let [push! #(let [v (str "Server sync #" (swap! counter inc))]
                 (reset! ext-val v)
                 (rf/dispatch-sync [::rf-in/reconcile rf-id v {}]))
        end! #(let [st @(rf/subscribe [::rf-in/state rf-id])]
                (rf/dispatch-sync [::rf-in/composition-end rf-id
                                   (or (:input/draft st) "") {}]))]
    [:div {:style {:display "flex" :flexWrap "wrap" :gap "8px"}}
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External Update"]
     [btn-ui/button {:skin sk :size :xs :variant :tonal
                     :on-click #(rf/dispatch-sync
                                 [::rf-in/composition-start rf-id {}])}
      "Start IME"]
     [btn-ui/button {:skin sk :size :xs :on-click end!} "End IME"]]))

(defn- rf-sync-card
  [sk ext-val counter]
  (let [rf-id :sb-sync-rf
        st @(rf/subscribe [::rf-in/state rf-id])
        shown (select-keys st [:input/draft :input/value
                               :input/committed-value :input/last-external
                               :input/dirty? :input/composing?
                               :input/debounce-pending?])]
    [:div {:style {:display "flex" :flexDirection "column" :gap "10px"}}
     [badge-ui/badge {:skin sk :tone :info} "Re-frame Mode (:rf/id)"]
     [ui/text-field
      {:rf/id rf-id :input/id "sb-sync-rf-input"
       :input/label "Synced Text Field"
       :input/helper "Debounced commit (400ms); IME blocks external overwrite."
       :input/value @ext-val :input/debounce-ms 400
       :input/clearable? true :skin sk}]
     (rf-panel-actions sk rf-id ext-val counter)
     [insp-ui/edn-inspector
      {:edn/title "[:cljs-components/state :text-input :sb-sync-rf]"
       :edn/value shown :skin sk}]]))

(defn- local-sync-card
  [sk local-ext local-counter last-commit]
  (let [push! #(reset! local-ext
                       (str "Prop update #" (swap! local-counter inc)))]
    [:div {:style {:display "flex" :flexDirection "column" :gap "10px"}}
     [badge-ui/badge {:skin sk :tone :success} "Local Controlled (r/atom)"]
     [ui/text-field
      {:input/id "sb-sync-local-input"
       :input/label "Controlled Text Field"
       :input/helper "Uses with-input-controller + local r/atom (no Re-frame)."
       :input/value @local-ext :input/debounce-ms 400
       :on-commit #(reset! last-commit %)
       :input/clearable? true :skin sk}]
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External Prop"]
     [insp-ui/edn-inspector
      {:edn/title "Local State Summary"
       :edn/value {:prop/value @local-ext :last/committed @last-commit}
       :skin sk}]]))

(defn- code-sync-card
  [sk ext-code counter]
  (let [rf-id :sb-sync-code
        st @(rf/subscribe [::rf-in/state rf-id])
        push! #(let [n (swap! counter inc)
                     v (str "{:sync " n " :engine :overlay :ime-safe? true}")]
                 (reset! ext-code v)
                 (rf/dispatch-sync [::rf-in/reconcile rf-id v {}]))]
    [:div {:style {:display "flex" :flexDirection "column" :gap "10px"}}
     [badge-ui/badge {:skin sk :tone :warning} "Code Editor Sync (code-input)"]
     [code-ui/code-input
      {:rf/id rf-id :input/id "sb-sync-code-el" :code/format :edn
       :input/value @ext-code :input/debounce-ms 300 :skin sk}]
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External EDN"]
     [insp-ui/edn-inspector
      {:edn/title "Code Slice Summary"
       :edn/value (select-keys st [:input/dirty? :input/composing?
                                   :input/last-external])
       :skin sk}]]))

(defn- state-sync-demo-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [ext-rf (r/atom "Initial RF value")
                 c-rf (atom 0)
                 ext-local (r/atom "Initial prop value")
                 c-local (atom 0)
                 last-commit (r/atom "Initial prop value")
                 ext-code (r/atom "{:sync 0 :engine :overlay :ime-safe? true}")
                 c-code (atom 0)]
      [:div {:style {:display "flex" :flexDirection "column" :gap "20px"}}
       [:div {:style {:display "grid"
                      :gridTemplateColumns "repeat(auto-fit, minmax(280px, 1fr))"
                      :gap "16px"}}
        [rf-sync-card sk ext-rf c-rf]
        [local-sync-card sk ext-local c-local last-commit]]
       [code-sync-card sk ext-code c-code]])))

(def StateSyncDemoStory (bridge/reagent->react state-sync-demo-view))
