(ns cljs-components.headless.roving-test
  "Unit and property-based tests for headless roving tabindex engine."
  (:require [cljs-components.headless.roving :as roving]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private sample-items
  [{:id :a}
   {:id :b :disabled? true}
   {:id :c}
   {:id :d}])

(deftest roving-edge-cases-test
  (testing "empty and all-disabled collections return nil safely"
    (is (= [] (roving/enabled-ids [])))
    (is (nil? (roving/first-enabled-id [])))
    (is (nil? (roving/last-enabled-id [])))
    (is (nil? (roving/next-enabled-id [] :a)))
    (is (nil? (roving/prev-enabled-id [{:id :x :disabled? true}] :x))))
  (testing "wrap? false clamps at boundaries"
    (let [opts {:wrap? false}]
      (is (= :a (roving/prev-enabled-id sample-items :a opts)))
      (is (= :d (roving/next-enabled-id sample-items :d opts)))
      (is (= :c (roving/next-enabled-id sample-items :a opts)))))
  (testing "custom :id-key, :disabled-key, and :disabled-fn"
    (let [items [{:k 1 :off? false} {:k 2 :off? true} {:k 3 :off? false}]
          opts {:id-key :k :disabled-key :off?}]
      (is (= [1 3] (roving/enabled-ids items opts)))
      (is (= 3 (roving/next-enabled-id items 1 opts)))
      (is (= [1 2] (roving/enabled-ids
                    items {:id-key :k :disabled-fn #(= 3 (:k %))}))))))

(deftest roving-orientations-test
  (testing "horizontal, vertical, and both key intents"
    (is (= :next (roving/key->intent "ArrowRight" {:orientation :horizontal})))
    (is (nil? (roving/key->intent "ArrowDown" {:orientation :horizontal})))
    (is (= :next (roving/key->intent "ArrowDown" {:orientation :vertical})))
    (is (nil? (roving/key->intent "ArrowRight" {:orientation :vertical})))
    (is (= :prev (roving/key->intent "ArrowUp" {:orientation :both})))
    (is (= :prev (roving/key->intent "ArrowLeft" {:orientation :both})))
    (is (= :first (roving/key->intent "Home" {:orientation :both})))
    (is (= :last (roving/key->intent "End" {:orientation :both})))
    (is (nil? (roving/move sample-items :a "Escape" {})))))

(defspec roving-always-lands-on-enabled-id 50
  (prop/for-all [flags (gen/vector gen/boolean 1 10)
                 orient (gen/elements [:horizontal :vertical :both])
                 wrap? gen/boolean
                 k (gen/elements ["ArrowRight" "ArrowLeft"
                                  "ArrowDown" "ArrowUp" "Home" "End"])]
    (let [items (vec (map-indexed (fn [i d?] {:id i :disabled? d?}) flags))
          opts {:orientation orient :wrap? wrap?}
          enabled (set (roving/enabled-ids items opts))
          res (roving/move items (first enabled) k opts)]
      (cond
        (empty? enabled) (nil? res)
        (nil? (roving/key->intent k opts)) (nil? res)
        :else (contains? enabled res)))))

(defspec roving-wrap-next-prev-round-trips 50
  (prop/for-all [flags (gen/vector gen/boolean 1 10)
                 idx-seed (gen/choose 0 99)]
    (let [items (vec (map-indexed (fn [i d?] {:id i :disabled? d?}) flags))
          enabled (roving/enabled-ids items)]
      (if (empty? enabled)
        (nil? (roving/next-enabled-id items 0))
        (let [cur (nth enabled (mod idx-seed (count enabled)))
              fwd (roving/next-enabled-id items cur {:wrap? true})
              back (roving/prev-enabled-id items fwd {:wrap? true})]
          (= cur back))))))
