(ns cljs-components.headless.primitives-test
  "Unit and PBT tests for core primitives, select, card, and table."
  (:require [cljs-components.headless.card :as card]
            [cljs-components.headless.primitives :as prim]
            [cljs-components.headless.select :as sel]
            [cljs-components.headless.table :as tbl]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest button-help-alert-attrs-test
  (testing "button loading, help disabled, and alert live roles"
    (let [busy (prim/button-attrs {:loading? true})
          dis-help (prim/help-link-attrs {:href "https://x.io" :disabled true})]
      (is (= "button" (:type (prim/button-attrs {}))))
      (is (= "submit" (:type (prim/button-attrs {:type "submit"}))))
      (is (true? (:disabled busy)))
      (is (true? (:aria-busy busy)))
      (is (= "noopener noreferrer"
             (:rel (prim/help-link-attrs {:href "https://example.com"}))))
      (is (nil? (:href dis-help)))
      (is (= "true" (:aria-disabled dis-help)))
      (is (= "alert" (:role (prim/alert-attrs {:alert/tone :danger}))))
      (is (= "alert" (:role (prim/alert-attrs {:alert/tone :warning}))))
      (is (= "status" (:role (prim/alert-attrs {:alert/tone :info}))))
      (is (= "status" (:role (prim/alert-attrs {:alert/tone :success})))))))

(deftest utility-primitive-attrs-test
  (testing "icon-button, divider, skip-link, spinner, and skeleton attrs"
    (let [ib (prim/icon-button-attrs {:aria-label "Close" :loading? true})
          dv (prim/divider-attrs {:orientation :vertical})
          sk (prim/skip-link-attrs {})
          sp (prim/spinner-attrs {:label "Syncing"})
          sl (prim/skeleton-attrs {:id "sk1"})]
      (is (= "button" (:type ib)))
      (is (= "Close" (:aria-label ib)))
      (is (true? (:aria-busy ib)))
      (is (= "separator" (:role dv)))
      (is (= "vertical" (:aria-orientation dv)))
      (is (= "#main-content" (:href sk)))
      (is (= "status" (:role sp)))
      (is (= "Syncing" (:aria-label sp)))
      (is (= "true" (:aria-hidden sl))))))

(deftest progress-indeterminate-and-valuetext-test
  (testing "nil value yields indeterminate omitting aria-valuenow"
    (let [m (prim/progress-metrics {:progress/value nil :progress/max 50})
          a (prim/progress-attrs {:progress/value nil :progress/tone :info
                                  :progress/label "Working"})
          b (prim/progress-attrs {:progress/value 25 :progress/max 100
                                  :progress/valuetext "Step 1 of 4"})]
      (is (true? (:indeterminate? m)))
      (is (prim/valid-progress-metrics? m))
      (is (not (contains? a :aria-valuenow)))
      (is (= "info" (:data-tone a)))
      (is (= "Step 1 of 4" (:aria-valuetext b))))))

(deftest select-option-roundtrip-and-error-test
  (testing "collision-free encoding across 1, '1', :1, ':1', true, nil, ''"
    (let [opts [1 "1" :1 ":1" true "true" nil "" :ns/beta]
          norm (sel/normalize-options opts)
          doms (mapv :option/dom-value norm)
          s0 (sel/init-state {:select/id "s1"})
          s1 (sel/reconcile-error s0 "Required")
          s2 (sel/reconcile-error s1 nil)]
      (is (= (count opts) (count (set doms))))
      (is (= ":ns/beta" (sel/encode-dom-val :ns/beta)))
      (doseq [o norm]
        (is (= (:option/value o)
               (sel/decode-dom-val (:option/dom-value o) opts))))
      (is (false? (:select/valid? s1)))
      (is (true? (:select/valid? s2))))))

(deftest card-toggle-and-aria-test
  (testing "card trigger and panel share deterministic aria-controls/id"
    (let [s0 (card/init-state {:card/id "c1" :card/default-expanded? false})
          t0 (card/build-trigger-attrs s0 {})
          panel-0 (card/build-panel-attrs s0)
          s1 (card/toggle s0)
          t1 (card/build-trigger-attrs s1 {})]
      (is (false? (:aria-expanded t0)))
      (is (= (:aria-controls t0) (:id panel-0)))
      (is (true? (:hidden panel-0)))
      (is (true? (:aria-expanded t1)))
      (is (= s0 (card/toggle s1))))))

(deftest table-sort-state-and-aria-exclusivity-test
  (testing "aria-sort is ascending/descending only on active column"
    (let [s0 (tbl/init-sort {})
          s1 (tbl/toggle-sort s0 :name)
          s2 (tbl/toggle-sort s1 :name)
          s3 (tbl/toggle-sort s2 :score)]
      (is (nil? (tbl/aria-sort-value s0 :name)))
      (is (= "ascending" (tbl/aria-sort-value s1 :name)))
      (is (nil? (tbl/aria-sort-value s1 :score)))
      (is (= "descending" (tbl/aria-sort-value s2 :name)))
      (is (= "ascending" (tbl/aria-sort-value s3 :score)))
      (is (nil? (tbl/aria-sort-value s3 :name)))
      (is (= "Sorted by Score, ascending, 3 rows"
             (tbl/sort-announcement "Score" s3 3))))))

(defspec select-typed-codec-no-collisions 50
  (let [val-gen (gen/one-of [gen/small-integer gen/string-ascii
                             gen/keyword gen/boolean (gen/return nil)])]
    (prop/for-all [raw-vals (gen/vector val-gen 0 12)]
      ;; Dedupe explicitly: CLJS test.check 1.1.1 vector-distinct allows
      ;; duplicate nils because transient-set-contains? checks (some? -lookup).
      (let [vals (vec (distinct raw-vals))
            norm (sel/normalize-options vals)
            doms (mapv :option/dom-value norm)]
        (and (= (count vals) (count (set doms)))
             (every? (fn [o]
                       (= (:option/value o)
                          (sel/decode-dom-val (:option/dom-value o) vals)))
                     norm))))))

(defspec progress-metrics-always-clamped 50
  (prop/for-all [v (gen/one-of [gen/small-integer (gen/return -999)
                                (gen/return 999) (gen/return nil)])
                 m (gen/one-of [gen/small-integer (gen/return 0)
                                (gen/return -10)])]
    (let [metrics (prim/progress-metrics {:progress/value v :progress/max m})]
      (and (prim/valid-progress-metrics? metrics)
           (if (nil? v)
             (true? (:indeterminate? metrics))
             (<= 0 (:pct metrics) 100))))))

(defspec table-sort-preserves-count-and-orders 50
  (prop/for-all [nums (gen/vector gen/small-integer 0 20)
                 dir (gen/elements [:asc :desc])]
    (let [rows (mapv (fn [i n] {:id i :n n}) (range) nums)
          sorted (tbl/sort-rows rows {:sort/key :n :sort/dir dir} {})
          vals-out (mapv :n sorted)
          expected (if (= dir :asc) (vec (sort nums))
                       (vec (reverse (sort nums))))]
      (and (= (count rows) (count sorted))
           (= expected vals-out)))))
