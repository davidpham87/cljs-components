(ns cljs-components.headless.interaction-test
  "Unit and PBT tests for context-menu, toolbar, scroll-area, form-ctrl."
  (:require [cljs-components.headless.context-menu :as cm]
            [cljs-components.headless.form-controller :as fc]
            [cljs-components.headless.scroll-area :as sa]
            [cljs-components.headless.toolbar :as tb]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private menu-items
  [{:item/id :copy :item/label "Copy"}
   {:item/id :sep :item/kind :separator}
   {:item/id :paste :item/label "Paste"}])

(def ^:private tb-items
  [{:item/id :bold :item/label "B" :item/pressed? true}
   {:item/id :sep :item/kind :separator}
   {:item/id :italic :item/label "I"}
   {:item/id :dis :item/label "X" :item/disabled? true}
   {:item/id :under :item/label "U"}])

(def ^:private user-schema
  [:map
   [:name [:string {:min 2}]]
   [:age [:int {:min 18}]]])

(deftest context-menu-open-and-clamp-test
  (testing "Shift+F10 opens and coordinates stay clamped inside viewport"
    (let [s0 (cm/init-state {:context-menu/id "cm1"})
          r1 (cm/on-target-key-down s0 menu-items {:key "F10" :shift? true}
                                    {:viewport-w 400 :viewport-h 300
                                     :menu-w 200 :menu-h 180 :padding 8})
          s2 (cm/open-at s0 menu-items 999 999
                         {:viewport-w 400 :viewport-h 300
                          :menu-w 200 :menu-h 180 :padding 8})]
      (is (cm/valid-state? s0))
      (is (true? (:menu/open? (:state r1))))
      (is (= :copy (:menu/active-id (:state r1))))
      (is (= 192 (:context-menu/x s2)))
      (is (= 112 (:context-menu/y s2)))
      (is (true? (cm/open-key? {:key "ContextMenu"})))
      (is (false? (cm/open-key? {:key "F10" :shift? false}))))))

(deftest toolbar-roving-and-rtl-test
  (testing "skips separator and disabled items, supports :dir :rtl"
    (let [s0 (tb/init-state {:toolbar/id "tb1" :toolbar/items tb-items})
          r1 (tb/on-key-down s0 tb-items "ArrowRight")
          r2 (tb/on-key-down (:state r1) tb-items "ArrowRight")
          sr (tb/init-state {:toolbar/id "tb2" :toolbar/items tb-items
                             :toolbar/dir :rtl})
          rr (tb/on-key-down sr tb-items "ArrowLeft")]
      (is (tb/valid-state? s0))
      (is (= :italic (:toolbar/active-id (:state r1))))
      (is (= :under (:toolbar/active-id (:state r2))))
      (is (= "rtl" (:dir (tb/build-toolbar-attrs sr {}))))
      (is (= :italic (:toolbar/active-id (:state rr)))))))

(deftest scroll-area-metrics-tolerance-test
  (testing "1px tolerance avoids spurious shadow flicker"
    (let [m-top (sa/scroll-metrics {:scroll-top 1 :scroll-height 500
                                    :client-height 200} 1)
          m-mid (sa/scroll-metrics {:scroll-top 50 :scroll-height 500
                                    :client-height 200
                                    :scroll-left 20 :scroll-width 600
                                    :client-width 300} 1)
          m-end (sa/scroll-metrics {:scroll-top 299 :scroll-height 500
                                    :client-height 200} 1)]
      (is (sa/valid-metrics? m-mid))
      (is (false? (:has-top? m-top)))
      (is (true? (:has-bottom? m-top)))
      (is (every? true? (vals m-mid)))
      (is (true? (:has-top? m-end)))
      (is (false? (:has-bottom? m-end))))))

(deftest form-controller-malli-and-dirty-test
  (testing "Malli validation, dirty tracking, submit, and reset"
    (let [s0 (fc/init-state {:form/id "f1"
                             :form/initial {:name "A" :age 12}})
          bad (fc/submit-form s0 user-schema)
          s1 (fc/set-field (:state bad) :name "Alice" user-schema)
          s2 (fc/set-field s1 :age 30 user-schema)
          ok (fc/submit-form s2 user-schema)
          rst (fc/reset-form (:state ok))]
      (is (fc/valid-state? s0))
      (is (false? (:valid? bad)))
      (is (contains? (:form/errors (:state bad)) :name))
      (is (contains? (:form/errors (:state bad)) :age))
      (is (true? (fc/dirty? s2)))
      (is (= #{:name :age} (fc/dirty-fields s2)))
      (is (true? (:valid? ok)))
      (is (= [[:fx/submit {:name "Alice" :age 30}]] (:effects ok)))
      (is (false? (fc/dirty? rst)))
      (is (empty? (:form/errors rst))))))

(defspec context-menu-clamp-always-in-bounds 50
  (prop/for-all [x (gen/choose -500 2000)
                 y (gen/choose -500 2000)
                 vw (gen/choose 100 1920)
                 vh (gen/choose 100 1080)
                 mw (gen/choose 50 400)
                 mh (gen/choose 50 400)]
    (let [{cx :x cy :y} (cm/clamp-position x y {:viewport-w vw :viewport-h vh
                                                :menu-w mw :menu-h mh
                                                :padding 8})]
      (and (>= cx 8) (>= cy 8)
           (<= cx (max 8 (- vw mw 8)))
           (<= cy (max 8 (- vh mh 8)))))))

(defspec scroll-metrics-never-both-false-when-overflowing 50
  (prop/for-all [sh (gen/choose 250 1000)
                 ch (gen/choose 50 200)
                 st (gen/choose 0 1000)]
    (let [clamped-st (min st (- sh ch))
          m (sa/scroll-metrics {:scroll-top clamped-st :scroll-height sh
                                :client-height ch} 1)]
      (and (sa/valid-metrics? m)
           (or (:has-top? m) (:has-bottom? m))))))

(defspec form-controller-reset-clears-dirty 50
  (prop/for-all [nm gen/string-ascii
                 age (gen/choose 0 120)]
    (let [s0 (fc/init-state {:form/id "pbt"
                             :form/initial {:name "Init" :age 25}})
          s1 (-> s0
                 (fc/set-field :name nm user-schema)
                 (fc/set-field :age age user-schema))
          sr (fc/reset-form s1)]
      (and (fc/valid-state? sr)
           (false? (fc/dirty? sr))
           (empty? (:form/errors sr))
           (empty? (:form/touched sr))))))
