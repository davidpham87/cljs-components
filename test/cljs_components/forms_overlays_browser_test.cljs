(ns cljs-components.forms-overlays-browser-test
  "Real-browser unit tests for forms & overlays form and overlay primitives."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.rf.toast :as rf-toast]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.checkbox :as cb-ui]
            [cljs-components.ui.combobox :as combo-ui]
            [cljs-components.ui.file-upload :as fu-ui]
            [cljs-components.ui.menu :as menu-ui]
            [cljs-components.ui.pagination :as pg-ui]
            [cljs-components.ui.popover :as pop-ui]
            [cljs-components.ui.radio-group :as rg-ui]
            [cljs-components.ui.switch :as sw-ui]
            [cljs-components.ui.toast :as toast-ui]
            [cljs-components.ui.tooltip :as tip-ui]
            [clojure.test :refer [async deftest is use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "forms-overlays-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "forms-overlays-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync! [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui! [f] (flushSync #(do (f) (r/flush))))

(defn- key-down! [el k]
  (flush-ui!
   #(.dispatchEvent el (js/KeyboardEvent. "keydown"
                                          #js {:key k :bubbles true
                                               :cancelable true}))))

(defn- pointer-down! [el]
  (flush-ui!
   #(.dispatchEvent el (js/Event. "pointerdown" #js {:bubbles true}))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {:host/keep true})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(deftest checkbox-indeterminate-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [cb-ui/checkbox {:checkbox/id "fo-cb"
                                        :checkbox/label "All"
                                        :checkbox/checked? false
                                        :checkbox/indeterminate? true
                                        :skin :semantic-css}])
    (let [cb (.querySelector el "#fo-cb")]
      (is (true? (.-indeterminate cb)))
      (is (= "mixed" (.getAttribute cb "aria-checked"))))))

(deftest checkbox-group-and-switch-test
  (let [{:keys [el root]} (ensure-mount!)
        sw-val (atom false)
        opts [{:option/value :email :option/label "Email"}
              {:option/value :sms :option/label "SMS" :option/disabled? true}]]
    (render-sync!
     root
     [:div
      [cb-ui/checkbox-group {:rf/id :fo-cbg :checkbox-group/id "fo-cbg"
                             :checkbox-group/legend "Channels"
                             :checkbox-group/options opts
                             :checkbox-group/values [:email]
                             :skin :tailwind-md3}]
      [sw-ui/switch {:switch/id "fo-sw" :switch/label "Alerts"
                     :switch/checked? @sw-val :on-change #(reset! sw-val %)
                     :skin :unstyled}]])
    (is (= 1 (.-length (.querySelectorAll
                        el "input[type='checkbox']:checked"))))
    (flush-ui! #(.click (.querySelector el "[role='switch']")))
    (is (true? @sw-val))))

(deftest radio-group-roving-test
  (let [{:keys [el root]} (ensure-mount!)
        picked (atom :starter)
        opts [{:option/value :starter :option/label "Starter"}
              {:option/value :legacy :option/label "Legacy"
               :option/disabled? true}
              {:option/value :pro :option/label "Pro"}]]
    (render-sync! root [rg-ui/radio-group {:radio-group/id "fo-rg"
                                           :radio-group/legend "Tier"
                                           :radio-group/orientation :horizontal
                                           :radio-group/options opts
                                           :radio-group/value @picked
                                           :on-change #(reset! picked %)
                                           :skin :tailwind-md3}])
    (let [radios (.querySelectorAll el "input[type='radio']")]
      (is (= 3 (.-length radios)))
      (.focus (aget radios 0))
      (key-down! (aget radios 0) "ArrowRight")
      (is (= :pro @picked)))))

(deftest pagination-current-page-test
  (let [{:keys [el root]} (ensure-mount!)
        page (atom 2)]
    (render-sync! root [pg-ui/pagination {:pagination/id "fo-pg"
                                          :pagination/page @page
                                          :pagination/page-size 10
                                          :pagination/total-items 50
                                          :pagination/show-summary? true
                                          :on-change #(reset! page %)
                                          :skin :semantic-css}])
    (is (= "2" (.-textContent (.querySelector el "[aria-current='page']"))))))

(deftest file-upload-seed-and-remove-test
  (let [{:keys [el root]} (ensure-mount!)
        files (atom [{:file/id "f1" :file/name "spec.pdf"
                      :file/size 1024 :file/type "application/pdf"}])]
    (render-sync! root [fu-ui/file-upload {:file-upload/id "fo-fu"
                                           :file-upload/label "Docs"
                                           :file-upload/accept ".pdf"
                                           :file-upload/files @files
                                           :on-change #(reset! files %)
                                           :skin :tailwind-md3}])
    (is (some? (.querySelector el "[data-slot='dropzone']")))
    (is (= 1 (.-length (.querySelectorAll el "[data-slot='item']"))))
    (flush-ui! #(.click (.querySelector el "[data-slot='remove-btn']")))
    (is (empty? @files))))

(deftest popover-escape-and-focus-restore-test
  (let [{:keys [el root]} (ensure-mount!)
        open-ev (atom [])]
    (render-sync! root [pop-ui/popover {:popover/id "fo-pop"
                                        :popover/trigger "Toggle"
                                        :popover/aria-label "Help"
                                        :on-open-change #(swap! open-ev conj %)
                                        :skin :tailwind-md3}
                        [:div "Popover body"]])
    (let [trig (.querySelector el "button[aria-controls]")
          content (.querySelector el "[data-slot='content']")]
      (flush-ui! #(.click trig))
      (is (= [true] @open-ev))
      (key-down! content "Escape")
      (is (= [true false] @open-ev))
      (is (= trig (.-activeElement js/document))))))

(deftest dropdown-menu-keyboard-test
  (let [{:keys [el root]} (ensure-mount!)
        selected (atom [])
        items [{:item/id :new :item/label "New"}
               {:item/id :off :item/label "Off" :item/disabled? true}
               {:item/id :save :item/label "Save"}]]
    (render-sync! root [menu-ui/dropdown-menu
                        {:menu/id "fo-menu" :menu/trigger "Actions"
                         :menu/items items
                         :on-select (fn [id _] (swap! selected conj id))
                         :skin :semantic-css}])
    (let [trig (.querySelector el "button[aria-haspopup='menu']")]
      (flush-ui! #(.click trig))
      (let [m (.querySelector el "[role='menu']")]
        (key-down! m "ArrowDown")
        (key-down! m "Enter")
        (is (= [:save] @selected))
        (flush-ui! #(.click trig))
        (key-down! m "Escape")
        (is (= "false" (.getAttribute trig "aria-expanded")))))))

(deftest dropdown-menu-outside-dismiss-test
  (async done
    (let [{:keys [el root]} (ensure-mount!)
          items [{:item/id :new :item/label "New"}]]
      (render-sync! root [:div [:button {:id "fo-m-out" :type "button"} "Out"]
                          [menu-ui/dropdown-menu
                           {:menu/id "fo-menu2" :menu/trigger "Actions"
                            :menu/items items :skin :semantic-css}]])
      (let [trig (.querySelector el "button[aria-haspopup='menu']")
            out (.querySelector el "#fo-m-out")]
        (flush-ui! #(.click trig))
        (js/setTimeout #(do (pointer-down! out)
                            (is (= "false"
                                   (.getAttribute trig "aria-expanded")))
                            (done))
                       20)))))

(deftest tooltip-focus-and-escape-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [tip-ui/tooltip {:tooltip/id "fo-tip"
                                        :tooltip/open-delay-ms 0
                                        :tooltip/close-delay-ms 0
                                        :tooltip/content "Hint"
                                        :skin :tailwind-md3}
                        [:button {:id "fo-tip-btn" :type "button"} "Info"]])
    (let [btn (.querySelector el "#fo-tip-btn")
          wrap (.querySelector el "[data-slot='root']")
          tip (.querySelector el "[role='tooltip']")]
      (flush-ui! #(.dispatchEvent btn (js/FocusEvent. "focusin"
                                                      #js {:bubbles true})))
      (is (= "open" (.getAttribute wrap "data-state")))
      (is (false? (.-hidden tip)))
      (key-down! btn "Escape")
      (is (= "closed" (.getAttribute wrap "data-state")))
      (is (true? (.-hidden tip))))))

(deftest toast-push-and-dismiss-test
  (let [{:keys [el root]} (ensure-mount!)]
    (render-sync! root [toast-ui/toast-viewport {:rf/id :fo-toasts
                                                 :toast/viewport-id "fo-vp"
                                                 :skin :semantic-css}])
    (flush-ui! #(rf/dispatch-sync
                 [::rf-toast/push :fo-toasts
                  {:toast/id "t1" :toast/title "Saved"
                   :toast/duration-ms nil}]))
    (is (= 1 (.-length (.querySelectorAll el "#fo-vp [role='status']"))))
    (flush-ui! #(rf/dispatch-sync [::rf-toast/dismiss :fo-toasts "t1"]))
    (is (= 0 (.-length (.querySelectorAll el "#fo-vp [role='status']"))))))

(deftest combobox-keyboard-select-test
  (let [{:keys [el root]} (ensure-mount!)
        picked (atom nil)
        opts [{:option/value :clj :option/label "Clojure"}
              {:option/value :rs :option/label "Rust"}]]
    (render-sync! root [combo-ui/combobox {:combobox/id "fo-combo"
                                           :combobox/label "Lang"
                                           :combobox/options opts
                                           :combobox/value @picked
                                           :on-select #(reset! picked %)
                                           :skin :tailwind-md3}])
    (let [combo (.querySelector el "[role='combobox']")]
      (flush-ui! #(.focus combo))
      (key-down! combo "ArrowDown")
      (key-down! combo "Enter")
      (is (= :clj @picked)))))
