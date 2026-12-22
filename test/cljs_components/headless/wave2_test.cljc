(ns cljs-components.headless.wave2-test
  "Unit and PBT tests for Wave 2 primitives, select, card, and table."
  (:require [cljs-components.headless.card :as card]
            [cljs-components.headless.primitives :as prim]
            [cljs-components.headless.select :as sel]
            [cljs-components.headless.table :as tbl]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest button-help-alert-attrs-test
  (testing "default button type, safe help rel, and alert live roles"
    (is (= "button" (:type (prim/button-attrs {}))))
    (is (= "submit" (:type (prim/button-attrs {:type "submit"}))))
    (is (= "noopener noreferrer"
           (:rel (prim/help-link-attrs {:href "https://example.com"}))))
    (is (= "alert" (:role (prim/alert-attrs {:alert/tone :danger}))))
    (is (= "alert" (:role (prim/alert-attrs {:alert/tone :warning}))))
    (is (= "status" (:role (prim/alert-attrs {:alert/tone :info}))))
    (is (= "status" (:role (prim/alert-attrs {:alert/tone :success}))))))

(deftest select-option-roundtrip-test
  (testing "encodes and decodes keyword, namespaced keyword, string, number"
    (let [opts [:alpha :ns/beta "gamma" 42]
          norm (sel/normalize-options opts)]
      (is (= 4 (count norm)))
      (doseq [o norm]
        (is (= (:option/value o)
               (sel/decode-dom-val (:option/dom-value o) opts)))))))

(deftest card-toggle-and-aria-test
  (testing "card trigger and panel share deterministic aria-controls/id"
    (let [s0 (card/init-state {:card/id "c1" :card/default-expanded? false})
          t0 (card/build-trigger-attrs s0 {})
          p0 (card/build-panel-attrs s0)
          s1 (card/toggle s0)
          t1 (card/build-trigger-attrs s1 {})]
      (is (false? (:aria-expanded t0)))
      (is (= (:aria-controls t0) (:id p0)))
      (is (true? (:hidden p0)))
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

(defspec progress-metrics-always-clamped 50
  (prop/for-all [v (gen/one-of [gen/small-integer (gen/return -999)
                                (gen/return 999)])
                 m (gen/one-of [gen/small-integer (gen/return 0)
                                (gen/return -10)])]
    (let [metrics (prim/progress-metrics {:progress/value v :progress/max m})]
      (and (prim/valid-progress-metrics? metrics)
           (<= 0 (:pct metrics) 100)))))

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
