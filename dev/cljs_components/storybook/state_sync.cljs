(ns cljs-components.storybook.state-sync
  "Interactive Storybook demos for Re-frame, local sync, policies, & buffers."
  (:require [cljs-components.rf.text-input :as rf-in]
            [cljs-components.storybook.bridge :as bridge]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.alert :as alert-ui]
            [cljs-components.ui.badge :as badge-ui]
            [cljs-components.ui.button :as btn-ui]
            [cljs-components.ui.code-input :as code-ui]
            [cljs-components.ui.inspector :as insp-ui]
            [cljs-components.ui.text-input :as ui]
            [cljs-components.util.async-buffer :as buf]
            [re-frame.core :as rf]
            [reagent.core :as r]))

(defn- col-style
  [gap-px]
  {:display "flex" :flexDirection "column" :gap (str gap-px "px")})

(defn- grid-style
  [min-px gap-px]
  {:display "grid"
   :gridTemplateColumns (str "repeat(auto-fit, minmax(" min-px "px, 1fr))")
   :gap (str gap-px "px")})

(defn- status-badges
  [sk st]
  [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"}}
   [badge-ui/badge {:skin sk :tone (if (:input/dirty? st) :warning :success)}
    (if (:input/dirty? st) "dirty" "clean")]
   [badge-ui/badge {:skin sk :tone (if (:input/composing? st) :info :default)}
    (if (:input/composing? st) "IME composing" "IME idle")]
   [badge-ui/badge {:skin sk
                    :tone (if (:input/debounce-pending? st) :warning :default)}
    (if (:input/debounce-pending? st) "debounce pending" "synced")]])

(defn- mode-guide
  [sk]
  [alert-ui/alert
   {:skin sk :alert/tone :info
    :alert/title "Choosing a Sync Mode"
    :alert/description
    (str "Use :rf/id for shared Re-frame state and external reconcile; "
         "pass :rf/event [:my/ev] to emit commits. Use local controlled "
         ":input/value + :on-commit when no Re-frame DB is needed. "
         "Note: :rf/sub is not implemented in src/.")}])

(defn- rf-panel-actions
  [sk rf-id ext-val counter draft]
  (let [push! #(let [v (str "Server sync #" (swap! counter inc))]
                 (reset! ext-val v)
                 (rf/dispatch-sync [::rf-in/reconcile rf-id v {}]))
        end! #(rf/dispatch-sync [::rf-in/composition-end rf-id
                                 (or draft "") {}])]
    [:div {:style {:display "flex" :flexWrap "wrap" :gap "8px"}}
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External Update"]
     [btn-ui/button {:skin sk :size :xs :variant :tonal
                     :on-click #(rf/dispatch-sync
                                 [::rf-in/composition-start rf-id {}])}
      "Start IME"]
     [btn-ui/button {:skin sk :size :xs :on-click end!} "End IME"]]))

(def ^:private rf-summary-keys
  [:input/draft :input/value :input/committed-value :input/last-external
   :input/dirty? :input/composing? :input/debounce-pending?])

(defn- rf-sync-card
  [sk ext-val counter]
  (let [rf-id :sb-sync-rf
        st @(rf/subscribe [::rf-in/state rf-id])]
    [:div {:style (col-style 10)}
     [badge-ui/badge {:skin sk :tone :info} "Re-frame Mode (:rf/id)"]
     [ui/text-field
      {:rf/id rf-id :input/id "sb-sync-rf-input"
       :input/label "Synced Text Field"
       :input/helper "Debounced commit (400ms); IME blocks overwrite."
       :input/value @ext-val :input/debounce-ms 400
       :input/clearable? true :skin sk}]
     (status-badges sk st)
     (rf-panel-actions sk rf-id ext-val counter (:input/draft st))
     [insp-ui/edn-inspector
      {:edn/title "[:cljs-components/state :text-input :sb-sync-rf]"
       :edn/value (select-keys st rf-summary-keys) :skin sk}]]))

(defn- local-sync-card
  [sk local-ext local-counter last-commit]
  (let [push! #(reset! local-ext
                       (str "Prop update #" (swap! local-counter inc)))]
    [:div {:style (col-style 10)}
     [badge-ui/badge {:skin sk :tone :success} "Local Controlled (r/atom)"]
     [ui/text-field
      {:input/id "sb-sync-local-input"
       :input/label "Controlled Text Field"
       :input/helper "Uses with-input-controller + local r/atom."
       :input/value @local-ext :input/debounce-ms 400
       :on-commit #(reset! last-commit %)
       :input/clearable? true :skin sk}]
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External Prop"]
     [insp-ui/edn-inspector
      {:edn/title "Local State Summary"
       :edn/value {:prop/value @local-ext :last/committed @last-commit}
       :skin sk}]]))

(def ^:private code-summary-keys
  [:input/dirty? :input/composing? :input/last-external])

(defn- code-sync-card
  [sk ext-code counter]
  (let [rf-id :sb-sync-code
        st @(rf/subscribe [::rf-in/state rf-id])
        push! #(let [n (swap! counter inc)
                     v (str "{:sync " n " :engine :overlay :ime-safe? true}")]
                 (reset! ext-code v)
                 (rf/dispatch-sync [::rf-in/reconcile rf-id v {}]))]
    [:div {:style (col-style 10)}
     [badge-ui/badge {:skin sk :tone :warning} "Code Editor Sync (code-input)"]
     [code-ui/code-input
      {:rf/id rf-id :input/id "sb-sync-code-el" :code/format :edn
       :input/value @ext-code :input/debounce-ms 300 :skin sk}]
     (status-badges sk st)
     [btn-ui/button {:skin sk :size :xs :variant :primary :on-click push!}
      "Push External EDN"]
     [insp-ui/edn-inspector
      {:edn/title "Code Slice Summary"
       :edn/value (select-keys st code-summary-keys) :skin sk}]]))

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
      [:div {:style (col-style 18)}
       (mode-guide sk)
       [:div {:style (grid-style 280 16)}
        [rf-sync-card sk ext-rf c-rf]
        [local-sync-card sk ext-local c-local last-commit]]
       [code-sync-card sk ext-code c-code]])))

(defn- policy-buttons
  [sk label opts cur on-pick]
  [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"
                 :alignItems "center"}}
   [:span {:style {:fontSize "12px" :fontWeight "600"}} label]
   (for [[val txt] opts]
     ^{:key txt}
     [btn-ui/button
      {:skin sk :size :xs :variant (if (= cur val) :primary :tonal)
       :on-click #(on-pick val)}
      txt])])

(def ^:private commit-options
  [[#{:change} ":change"] [#{:blur} ":blur"]
   [#{:enter} ":enter"] [#{:blur :enter} ":blur + :enter"]])

(def ^:private validate-options
  [[:change ":change"] [:blur ":blur"]
   [:touched ":touched"] [:submit ":submit"]])

(defn- policy-controls
  [sk commit-on validate-on log]
  [:div {:style (col-style 8)}
   (policy-buttons sk "commit-on:" commit-options @commit-on
                   #(reset! commit-on %))
   (policy-buttons sk "validate-on:" validate-options @validate-on
                   #(reset! validate-on %))
   [btn-ui/button {:skin sk :size :xs :on-click #(reset! log [])}
    "Clear Commit Log"]])

(defn- policy-field
  [sk rf-id commit-on validate-on log]
  [ui/text-field
   {:rf/id rf-id :input/id "sb-sync-policy-input"
    :input/label "Policy-driven Field (min 4 chars)"
    :input/helper "Edit, press Enter, or blur to inspect policy."
    :input/commit-on @commit-on :input/validate-on @validate-on
    :input/validate (fn [v _raw]
                      (when (< (count (or v "")) 4)
                        {:error/code :too-short
                         :error/message "Need at least 4 characters."}))
    :on-commit #(swap! log conj {:value % :policy @commit-on})
    :skin sk}])

(defn- state-sync-policies-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)
        rf-id :sb-sync-policy]
    (r/with-let [commit-on (r/atom #{:blur :enter})
                 validate-on (r/atom :blur)
                 log (r/atom [])]
      (let [st @(rf/subscribe [::rf-in/state rf-id])]
        [:div {:style (grid-style 280 16)}
         [:div {:style (col-style 10)}
          (policy-controls sk commit-on validate-on log)
          (policy-field sk rf-id commit-on validate-on log)
          (status-badges sk st)]
         [insp-ui/edn-inspector
          {:edn/title "Commit Log" :edn/value @log :skin sk}]]))))

(defn- buffer-actions
  [sk b-atom seq-atom last-batch]
  (let [push-k! (fn [k]
                  (let [n (swap! seq-atom inc)]
                    (swap! b-atom buf/push {:key k :seq n})))
        pop2! #(let [{:keys [batch buffer]} (buf/pop-batch @b-atom 2)]
                 (reset! b-atom buffer) (reset! last-batch batch))
        drain! #(let [{:keys [batch buffer]} (buf/drain @b-atom)]
                  (reset! b-atom buffer) (reset! last-batch batch))]
    [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"}}
     [btn-ui/button {:skin sk :size :xs :variant :primary
                     :on-click #(push-k! :alpha)} "Push :alpha"]
     [btn-ui/button {:skin sk :size :xs :variant :primary
                     :on-click #(push-k! :beta)} "Push :beta"]
     [btn-ui/button {:skin sk :size :xs :variant :tonal
                     :on-click #(doseq [k [:a :b :c :d]] (push-k! k))}
      "Burst 4"]
     [btn-ui/button {:skin sk :size :xs :on-click pop2!} "Pop 2"]
     [btn-ui/button {:skin sk :size :xs :on-click drain!} "Drain"]]))

(defn- buffer-strategy-bar
  [sk strategy b-atom last-batch]
  (let [switch! (fn [s]
                  (reset! strategy s)
                  (reset! b-atom (buf/init-buffer
                                  {:max-size 3 :strategy s :key-fn :key}))
                  (reset! last-batch []))]
    [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"}}
     (for [s [:drop-oldest :drop-newest :coalesce-by-key]]
       ^{:key (name s)}
       [btn-ui/button
        {:skin sk :size :xs :variant (if (= @strategy s) :primary :tonal)
         :on-click #(switch! s)}
        (str ":" (name s))])]))

(defn- buffer-badges
  [sk b-atom]
  [:div {:style {:display "flex" :flexWrap "wrap" :gap "6px"}}
   [badge-ui/badge {:skin sk :tone :info}
    (str "queued: " (buf/buffer-count @b-atom) " / 3")]
   [badge-ui/badge {:skin sk :tone :warning}
    (str "dropped: " (buf/dropped-count @b-atom))]])

(defn- async-buffer-demo-view
  [{:keys [skin]}]
  (let [sk (or skin :tailwind-md3)]
    (r/with-let [strategy (r/atom :coalesce-by-key)
                 seq-atom (atom 0)
                 last-batch (r/atom [])
                 b-atom (r/atom (buf/init-buffer
                                 {:max-size 3 :strategy :coalesce-by-key
                                  :key-fn :key}))]
      [:div {:style (grid-style 280 16)}
       [:div {:style (col-style 10)}
        (buffer-strategy-bar sk strategy b-atom last-batch)
        (buffer-badges sk b-atom)
        (buffer-actions sk b-atom seq-atom last-batch)]
       [insp-ui/edn-inspector
        {:edn/title "Buffer Snapshot"
         :edn/value {:strategy @strategy :items (buf/peek-all @b-atom)
                     :dropped (buf/dropped-count @b-atom)
                     :last-batch @last-batch}
         :skin sk}]])))

(def StateSyncDemoStory (bridge/reagent->react state-sync-demo-view))
(def StateSyncPoliciesStory (bridge/reagent->react state-sync-policies-view))
(def AsyncBufferDemoStory (bridge/reagent->react async-buffer-demo-view))
