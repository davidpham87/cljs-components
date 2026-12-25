(ns cljs-components.headless.layout-test
  "Unit and property-based tests for layout headless state machines."
  (:require [cljs-components.headless.dialog :as dlg]
            [cljs-components.headless.navigation :as nav]
            [cljs-components.headless.split-view :as sv]
            [cljs-components.headless.tabs :as tabs]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private sample-tabs
  [{:tab/id :a :tab/label "Alpha"}
   {:tab/id :b :tab/label "Beta" :tab/disabled? true}
   {:tab/id :c :tab/label "Gamma"}
   {:tab/id :d :tab/label "Delta"}])

(deftest tabs-manual-and-aria-test
  (testing "manual mode moves focus before Enter selects; omits aria-controls"
    (let [s0 (tabs/init-state {:tabs/id "t1" :tabs/items sample-tabs
                               :tabs/activation :manual})
          r1 (tabs/on-key-down s0 sample-tabs "ArrowRight" :horizontal)
          r2 (tabs/on-key-down (:state r1) sample-tabs "Enter" :horizontal)
          btn-attrs (tabs/build-tab-attrs (:state r2) (nth sample-tabs 2))]
      (is (= :a (:tabs/active-id (:state r1))))
      (is (= :c (:tabs/focused-id (:state r1))))
      (is (= :c (:tabs/active-id (:state r2))))
      (is (not (contains? btn-attrs :aria-controls)))
      (is (tabs/valid-state? (:state r2))))))

(deftest navigation-and-dialog-attrs-test
  (testing "nav uses aria-current; dialog omits role and aria-modal"
    (let [ns0 (nav/init-state {:nav/id "n1" :nav/active-id :home})
          ns1 (nav/toggle-drawer ns0)
          ns2 (nav/select-item ns1 :docs)
          link (nav/build-nav-link-attrs {:nav/id :docs :nav/href "/docs"}
                                         (:nav/active-id ns2))
          ds0 (dlg/init-state {:dialog/id "d1"})
          d-attrs (dlg/build-dialog-attrs (dlg/open-dialog ds0)
                                          {:dialog/title "Confirm"
                                           :dialog/closedby :any})]
      (is (true? (:nav/drawer-open? ns1)))
      (is (false? (:nav/drawer-open? ns2)))
      (is (= "page" (:aria-current link)))
      (is (not (contains? d-attrs :role)))
      (is (not (contains? d-attrs :aria-modal)))
      (is (= "d1-title" (:aria-labelledby d-attrs)))
      (is (= "any" (:closedby d-attrs)))
      (is (dlg/valid-state? (dlg/close-dialog ds0 "ok"))))))

(defspec tabs-arrow-navigation-always-lands-on-enabled-tab 50
  (prop/for-all [k (gen/elements ["ArrowRight" "ArrowLeft" "Home" "End"])
                 orient (gen/elements [:horizontal :vertical])
                 start-id (gen/elements [:a :c :d])]
    (let [items (if (= :vertical orient) sample-tabs sample-tabs)
          key-name (if (= :vertical orient)
                     ({"ArrowRight" "ArrowDown" "ArrowLeft" "ArrowUp"
                       "Home" "Home" "End" "End"} k)
                     k)
          s0 (assoc (tabs/init-state {:tabs/items items})
                    :tabs/active-id start-id
                    :tabs/focused-id start-id)
          {:keys [state focus-id]} (tabs/on-key-down s0 items key-name orient)
          enabled (set (tabs/enabled-ids items))]
      (and (contains? enabled focus-id)
           (contains? enabled (:tabs/active-id state))
           (tabs/valid-state? state)))))

(defspec split-view-transitions-always-produce-valid-state 50
  (prop/for-all [ratio (gen/elements [:1-1 :2-1 :1-2 :1-3])
                 tab (gen/elements [:left :right])
                 mode (gen/elements [:split :left :right])]
    (let [s0 (sv/init-state {:split/id "s1" :split/ratio ratio})
          s1 (-> s0
                 (sv/set-mobile-tab tab)
                 (sv/set-desktop-mode mode))]
      (and (sv/valid-state? s1)
           (= tab (:split/mobile-tab s1))
           (= mode (:split/desktop-mode s1))))))

(defspec point-outside-rect-consistent-with-bounds 50
  (prop/for-all [x (gen/choose -50 150)
                 y (gen/choose -50 150)]
    (let [rect {:left 10 :right 90 :top 20 :bottom 80}
          inside? (and (<= 10 x 90) (<= 20 y 80))]
      (= (not inside?) (dlg/point-outside-rect? x y rect)))))

(deftest split-view-set-ratio-and-reconcile-test
  (testing "set-ratio ignores invalid values; reconcile-props overlays keys"
    (let [s0 (sv/init-state {:split/id "s2" :split/ratio :1-2})
          s1 (sv/set-ratio s0 :2-1)
          s2 (sv/set-ratio s1 :bogus)
          s3 (sv/reconcile-props s2 {:split/ratio :1-3
                                     :split/desktop-mode :right
                                     :split/mobile-tab :right})]
      (is (= :2-1 (:split/ratio s1)))
      (is (= :2-1 (:split/ratio s2)))
      (is (= :1-3 (:split/ratio s3)))
      (is (= :right (:split/desktop-mode s3)))
      (is (= :right (:split/mobile-tab s3)))
      (is (sv/valid-state? s3)))))

(deftest dialog-role-and-disabled-nav-test
  (testing "dialog emits :role only when specified; disabled link omits href"
    (let [ds0 (dlg/init-state {:dialog/id "ad1"})
          a-attrs (dlg/build-dialog-attrs ds0 {:dialog/role :alertdialog
                                               :dialog/closedby :none})
          dis-link (nav/build-nav-link-attrs
                    {:nav/id :old :nav/href "/old" :nav/disabled? true} :home)]
      (is (= "alertdialog" (:role a-attrs)))
      (is (= "none" (:closedby a-attrs)))
      (is (not (contains? dis-link :href)))
      (is (= "link" (:role dis-link)))
      (is (= "true" (:aria-disabled dis-link)))
      (is (= -1 (:tab-index dis-link))))))

(deftest split-view-resizable-pct-test
  (testing "ratio->pct, clamp-pct, set-pct, step-pct, and reconcile-props"
    (let [s0 (sv/init-state {:split/id "rs" :split/ratio :1-2
                             :split/min-pct 25 :split/max-pct 75})
          s1 (sv/set-pct s0 10)
          s2 (sv/step-pct s1 10)
          s3 (sv/reconcile-props s2 {:split/pct 95})]
      (is (= 50 (sv/ratio->pct :1-1)))
      (is (= 33 (sv/ratio->pct :1-2)))
      (is (= 67 (sv/ratio->pct :2-1)))
      (is (= 25 (sv/ratio->pct :1-3)))
      (is (= 50 (sv/clamp-pct :bad)))
      (is (= 33 (:split/pct s0)))
      (is (= 25 (:split/pct s1)))
      (is (= 35 (:split/pct s2)))
      (is (= 75 (:split/pct s3))))))

(deftest split-view-handle-keys-and-aria-test
  (testing "handle-key-intent steps/resets and build-handle-attrs emits ARIA"
    (let [s0 (sv/init-state {:split/id "hk" :split/ratio :2-1 :split/pct 50})
          attrs (sv/build-handle-attrs s0 {:split/handle-label "Resize split"})]
      (is (= 45 (:split/pct (sv/handle-key-intent s0 "ArrowLeft"))))
      (is (= 60 (:split/pct (sv/handle-key-intent s0 "ArrowRight" true))))
      (is (= 20 (:split/pct (sv/handle-key-intent s0 "Home"))))
      (is (= 80 (:split/pct (sv/handle-key-intent s0 "End"))))
      (is (= 67 (:split/pct (sv/handle-key-intent s0 "Enter"))))
      (is (nil? (sv/handle-key-intent s0 "Escape")))
      (is (= "separator" (:role attrs)))
      (is (= 0 (:tab-index attrs)))
      (is (= "vertical" (:aria-orientation attrs)))
      (is (= 50 (:aria-valuenow attrs)))
      (is (= 20 (:aria-valuemin attrs)))
      (is (= 80 (:aria-valuemax attrs)))
      (is (= "Resize split" (:aria-label attrs))))))

(defspec split-view-pct-always-clamped 50
  (prop/for-all [pct (gen/choose -50 150)
                 lo (gen/choose 10 40)
                 hi (gen/choose 60 90)
                 delta (gen/choose -100 100)]
    (let [s0 (sv/init-state {:split/id "p" :split/min-pct lo :split/max-pct hi})
          s1 (-> s0 (sv/set-pct pct) (sv/step-pct delta))]
      (and (sv/valid-state? s1)
           (<= lo (:split/pct s1) hi)))))

(def ^:private sample-nav-tree
  [{:nav/id :home :nav/label "Home"}
   {:nav/id :docs :nav/label "Docs"
    :nav/children [{:nav/id :guides :nav/label "Guides"
                    :nav/children [{:nav/id :start :nav/label "Quickstart"}]}
                   {:nav/id :api :nav/label "API"}]}])

(deftest nav-tree-expand-and-ancestors-test
  (testing "toggle/set-expanded, has-children?, and ancestors-of"
    (let [s0 (nav/init-state {:nav/id "nt" :nav/default-expanded #{:docs}})
          s1 (nav/toggle-expanded s0 :guides)
          s2 (nav/toggle-expanded s1 :docs)
          s3 (nav/set-expanded s2 [:api])]
      (is (false? (nav/has-children? (first sample-nav-tree))))
      (is (true? (nav/has-children? (second sample-nav-tree))))
      (is (= #{:docs} (nav/expanded-ids s0)))
      (is (= #{:docs :guides} (nav/expanded-ids s1)))
      (is (= #{:guides} (nav/expanded-ids s2)))
      (is (= #{:api} (nav/expanded-ids s3)))
      (is (= [:docs :guides] (nav/ancestors-of sample-nav-tree :start)))
      (is (nil? (nav/ancestors-of sample-nav-tree :missing)))
      (is (nav/valid-state? s3)))))

(deftest nav-tree-flatten-and-expand-aria-test
  (testing "flatten-nav-items honors expanded set; expand btn emits ARIA"
    (let [f0 (nav/flatten-nav-items sample-nav-tree #{})
          f1 (nav/flatten-nav-items sample-nav-tree #{:docs})
          f2 (nav/flatten-nav-items sample-nav-tree #{:docs :guides})
          closed-a (nav/build-expand-btn-attrs
                    "nt" (second sample-nav-tree) false)
          open-a (nav/build-expand-btn-attrs
                  "nt" (second sample-nav-tree) true)]
      (is (= [:home :docs] (mapv #(-> % :item :nav/id) f0)))
      (is (= [:home :docs :guides :api] (mapv #(-> % :item :nav/id) f1)))
      (is (= [0 0 1 2 1] (mapv :depth f2)))
      (is (= "nt-group-docs" (:aria-controls closed-a)))
      (is (false? (:aria-expanded closed-a)))
      (is (= "Expand Docs" (:aria-label closed-a)))
      (is (true? (:aria-expanded open-a)))
      (is (= "Collapse Docs" (:aria-label open-a))))))

(defspec nav-toggle-expanded-involution-prop 50
  (prop/for-all [init-exp (gen/set (gen/elements [:a :b :c]))
                 target (gen/elements [:a :b :c :d])]
    (let [s0 (nav/init-state {:nav/id "inv" :nav/expanded init-exp})
          s1 (nav/toggle-expanded s0 target)
          s2 (nav/toggle-expanded s1 target)]
      (and (nav/valid-state? s1)
           (nav/valid-state? s2)
           (not= (contains? (nav/expanded-ids s0) target)
                 (contains? (nav/expanded-ids s1) target))
           (= (nav/expanded-ids s0) (nav/expanded-ids s2))))))


