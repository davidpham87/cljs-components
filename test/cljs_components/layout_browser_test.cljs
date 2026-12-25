(ns cljs-components.layout-browser-test
  "Real-browser unit tests for layout layout, split-view, tabs, nav, dialog."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.rf.dialog :as rf-dlg]
            [cljs-components.rf.navigation :as rf-nav]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.dialog :as dlg-ui]
            [cljs-components.ui.icons :as icons]
            [cljs-components.ui.navigation :as nav-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.split-view :as sv-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [clojure.test :refer [async deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "layout-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "layout-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync!
  [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui!
  [f]
  (flushSync #(do (f) (r/flush))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {:host/keep true})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(defn- key-ev
  [k]
  (js/KeyboardEvent. "keydown" #js {:key k :bubbles true :cancelable true}))

(def ^:private tab-items
  [{:tab/id :a :tab/label "One" :tab/content "Panel One"}
   {:tab/id :b :tab/label "Two" :tab/disabled? true :tab/content "Disabled"}
   {:tab/id :c :tab/label "Three" :tab/content "Panel Three"}])

(deftest tabs-apg-keyboard-test
  (testing "auto mode skips disabled tab on ArrowRight and omits aria-controls"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [tabs-ui/tabs {:tabs/id "bt" :tabs/items tab-items
                                   :skin :tailwind-md3}])
      (let [t1 (.querySelector el "#bt-tab-a")]
        (is (nil? (.getAttribute t1 "aria-controls")))
        (flush-ui! #(.dispatchEvent t1 (key-ev "ArrowRight")))
        (is (= "true" (.getAttribute (.querySelector el "#bt-tab-c")
                                     "aria-selected")))
        (flush-ui! #(.dispatchEvent (.querySelector el "#bt-tab-c")
                                    (key-ev "Home")))
        (is (= "true" (.getAttribute t1 "aria-selected")))
        (flush-ui! #(.dispatchEvent t1 (key-ev "End")))
        (is (= "true" (.getAttribute (.querySelector el "#bt-tab-c")
                                     "aria-selected")))))))

(deftest tabs-manual-activation-test
  (testing "manual mode moves focus on ArrowRight and selects on Enter"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [tabs-ui/tabs {:tabs/id "mt" :tabs/items tab-items
                                   :tabs/activation :manual
                                   :skin :semantic-css}])
      (let [ta (.querySelector el "#mt-tab-a")
            tc (.querySelector el "#mt-tab-c")]
        (flush-ui! #(.dispatchEvent ta (key-ev "ArrowRight")))
        (is (= "true" (.getAttribute ta "aria-selected")))
        (is (= "0" (.getAttribute tc "tabindex")))
        (flush-ui! #(.dispatchEvent tc (key-ev "Enter")))
        (is (= "true" (.getAttribute tc "aria-selected")))))))

(deftest nav-tabs-and-sidebar-test
  (testing "nav-tabs and sidebar use aria-current=page without tablist role"
    (let [{:keys [el root]} (ensure-mount!)
          items [{:nav/id :home :nav/label "Home"}
                 {:nav/id :docs :nav/label "Docs" :nav/badge "2"}]]
      (render-sync! root
                    [:div
                     [tabs-ui/nav-tabs {:nav/items items :nav/active-id :home
                                        :skin :semantic-css}]
                     [sb-ui/sidebar {:rf/id :lay-sb :nav/items items
                                     :nav/aria-label "Guide"
                                     :skin :tailwind-md3}]])
      (is (nil? (.querySelector el "[role='tablist']")))
      (is (= "page" (.getAttribute (.querySelector el "nav button")
                                   "aria-current")))
      (let [sb-btns (.querySelectorAll el "nav[aria-label='Guide'] button")]
        (flush-ui! #(.click (aget sb-btns 1)))
        (is (= :docs (get-in @rf-db/app-db
                             [:cljs-components/state :navigation :lay-sb
                              :nav/active-id])))
        (is (true? (:host/keep @rf-db/app-db)))))))

(deftest split-view-isolation-test
  (testing "two split-view instances stay isolated; keyboard & mode work"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [:div
                     [sv-ui/split-view {:rf/id :sv1 :split/id "s1"
                                        :split/left-label "Edit"
                                        :split/right-label "View"
                                        :skin :semantic-css} "L1" "R1"]
                     [sv-ui/split-view {:rf/id :sv2 :split/id "s2"
                                        :split/left-label "Code"
                                        :split/right-label "Out"
                                        :skin :tailwind-md3} "L2" "R2"]])
      (flush-ui! #(.dispatchEvent (.querySelector el "#split-tab-s1-left")
                                  (key-ev "ArrowRight")))
      (flush-ui! #(.click (.querySelector el "[data-mode='left']")))
      (is (= :right (get-in @rf-db/app-db
                            [:cljs-components/state :split-view :sv1
                             :split/mobile-tab])))
      (is (= :left (get-in @rf-db/app-db
                           [:cljs-components/state :split-view :sv2
                            :split/mobile-tab])))
      (is (= :left (get-in @rf-db/app-db
                           [:cljs-components/state :split-view :sv1
                            :split/desktop-mode]))))))

(deftest top-bar-drawer-native-dialog-test
  (testing "top-bar opens native <dialog> drawer with no redundant ARIA"
    (let [{:keys [el root]} (ensure-mount!)
          items [{:nav/id :a :nav/label "Alpha"}]]
      (render-sync! root
                    [nav-ui/top-bar {:rf/id :lay-nav :nav/id "tb"
                                     :nav/brand "Studio"
                                     :nav/items items
                                     :skin :tailwind-md3}])
      (let [btn (.querySelector el "button[aria-controls='tb-drawer']")
            dlg (.querySelector el "#tb-drawer")]
        (is (nil? (.getAttribute dlg "role")))
        (is (nil? (.getAttribute dlg "aria-modal")))
        (flush-ui! #(.click btn))
        (is (true? (.-open dlg)))
        (is (= "true" (.getAttribute btn "aria-expanded")))))))

(defn- after-close!
  [^js dlg f]
  (let [done? (atom false)
        finish! (fn []
                  (when (compare-and-set! done? false true)
                    (f)))
        fallback (js/setTimeout finish! 1000)]
    (.addEventListener dlg "close"
                       (fn []
                         (js/clearTimeout fallback)
                         (js/setTimeout finish! 0))
                       #js {:once true})))

(deftest modal-dialog-native-lifecycle-test
  (testing "modal-dialog uses showModal, h1 title, and resets returnValue"
    (async done
      (let [{:keys [el root]} (ensure-mount!)]
        (render-sync! root
                      [dlg-ui/modal-dialog {:rf/id :lay-dlg :dialog/id "md1"
                                            :dialog/title "Delete item"
                                            :dialog/description "Cannot undo."
                                            :skin :tailwind-md3}
                       "Body"])
        (flush-ui! #(rf/dispatch-sync [::rf-dlg/open :lay-dlg {}]))
        (let [dlg (.querySelector el "#md1")]
          (is (true? (.-open dlg)))
          (is (nil? (.getAttribute dlg "role")))
          (is (nil? (.getAttribute dlg "aria-modal")))
          (is (= "md1-title" (.getAttribute dlg "aria-labelledby")))
          (is (= "H1" (.-tagName (.querySelector el "#md1-title"))))
          (after-close!
           dlg
           (fn []
             (is (= "" (.-returnValue dlg)))
             (is (= "confirm" (get-in @rf-db/app-db
                                      [:cljs-components/state :dialog :lay-dlg
                                       :dialog/return-value])))
             (done)))
          (.close dlg "confirm"))))))

(deftest layout-skin-parity-test
  (testing "tabs render cleanly across :unstyled, :semantic-css, :tailwind-md3"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [:div
                     [tabs-ui/tabs {:tabs/id "su" :tabs/items tab-items
                                    :skin :unstyled}]
                     [tabs-ui/tabs {:tabs/id "ss" :tabs/items tab-items
                                    :skin :semantic-css}]
                     [tabs-ui/tabs {:tabs/id "st" :tabs/items tab-items
                                    :skin :tailwind-md3}]])
      (is (= 3 (.-length (.querySelectorAll el "[role='tablist']"))))
      (is (= "" (.-className (.querySelector el "[data-tabs-id='su']"))))
      (is (pos? (.-length (.-className
                           (.querySelector el "[data-tabs-id='st']"))))))))

(def ^:private tree-items
  [{:nav/id :home :nav/label "Home" :nav/icon [icons/home {:size 14}]}
   {:nav/id :docs :nav/label "Docs"
    :nav/children [{:nav/id :guides :nav/label "Guides"}
                   {:nav/id :api :nav/label "API"}]}])

(deftest top-bar-tree-drawer-local-test
  (testing "drawer toggle expands children without closing; leaf selects"
    (let [{:keys [el root]} (ensure-mount!)
          sel (atom nil)
          q #(.querySelector el %)]
      (render-sync! root [nav-ui/top-bar {:nav/id "tr" :nav/items tree-items
                                          :skin :semantic-css
                                          :on-select #(reset! sel %)}])
      (let [dlg (q "#tr-drawer")]
        (flush-ui! #(.click (q "button[aria-controls='tr-drawer']")))
        (is (and (.-open dlg) (nil? (q "#tr-group-docs"))))
        (let [tog (q "button[aria-controls='tr-group-docs']")]
          (is (= "false" (.getAttribute tog "aria-expanded")))
          (flush-ui! #(.click tog))
          (is (and (.-open dlg) (= "true" (.getAttribute tog "aria-expanded"))
                   (some? (q "#tr-group-docs")))))
        (flush-ui! #(.click (aget (.querySelectorAll el "#tr-group-docs button")
                                  1)))
        (is (= :api @sel))))))

(deftest top-bar-tree-drawer-reframe-test
  (testing "re-frame drawer honors default-expanded and toggles app-db state"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root
                    [nav-ui/top-bar {:rf/id :tr-rf :nav/id "trf"
                                     :nav/items tree-items
                                     :nav/default-expanded #{:docs}
                                     :skin :tailwind-md3}])
      (let [menu-btn (.querySelector el "button[aria-controls='trf-drawer']")]
        (flush-ui! #(.click menu-btn))
        (is (some? (.querySelector el "#trf-group-docs")))
        (let [tog (.querySelector el "button[aria-controls='trf-group-docs']")]
          (flush-ui! #(.click tog))
          (is (nil? (.querySelector el "#trf-group-docs")))
          (is (= #{} (get-in @rf-db/app-db
                             [:cljs-components/state :navigation :tr-rf
                              :nav/expanded])))
          (flush-ui! #(rf/dispatch-sync [::rf-nav/set-expanded :tr-rf [:docs]]))
          (is (some? (.querySelector el "#trf-group-docs"))))))))

(deftest icons-a11y-and-skins-test
  (testing "icons render decorative/labeled SVGs and apply skin classes"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root [:div [icons/search {:id "ic-u" :skin :unstyled}]
                          [icons/search {:id "ic-s" :skin :semantic-css :size 20
                                         :class "extra-ic" :aria-label "Find"}]
                          [icons/menu {:id "ic-t" :skin :tailwind-md3
                                       :stroke-width 1.5}]])
      (let [u (.querySelector el "#ic-u")
            s (.querySelector el "#ic-s")
            t (.querySelector el "#ic-t")]
        (is (= ["icon" "true" nil]
               (mapv #(.getAttribute u %) ["data-slot" "aria-hidden" "role"])))
        (is (= ["img" "Find" "20" "cc-icon extra-ic"]
               (mapv #(.getAttribute s %)
                     ["role" "aria-label" "width" "class"])))
        (is (= "1.5" (.getAttribute t "stroke-width")))
        (is (pos? (.-length (.getAttribute t "class"))))))))

