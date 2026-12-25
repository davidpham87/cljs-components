(ns cljs-components.headless.controls-test
  "Unit and property-based tests for controls controls, EDN, overlay & buffer."
  (:require [cljs-components.headless.controls :as ctrl]
            [cljs-components.headless.edn-inspector :as edn-insp]
            [cljs-components.headless.overlay :as ov]
            [cljs-components.util.async-buffer :as ab]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest controls-formatting-and-reset-test
  (testing "format-range-value honors decimals/units; reset restores defaults"
    (is (= "0.25s" (ctrl/format-range-value 0.25 0.05 "s")))
    (is (= "42%" (ctrl/format-range-value 42 1 "%")))
    (let [s0 (ctrl/init-state {:controls/id "c1"
                               :controls/defaults {:gain 1.0 :mute false}})
          s1 (ctrl/set-param s0 :gain 2.5)
          s2 (ctrl/reset-params s1)]
      (is (= 2.5 (get-in s1 [:controls/params :gain])))
      (is (= 1.0 (get-in s2 [:controls/params :gain])))
      (is (ctrl/valid-state? s2)))))

(deftest edn-inspector-bounds-test
  (testing "bound-edn caps large sequences and deep nesting into valid EDN"
    (let [big-vec (vec (range 30))
          bounded (edn-insp/bound-edn big-vec)
          printed (edn-insp/safe-pprint-str {:items big-vec})
          deep-val {:a {:b {:c {:d {:e {:f {:g 1}}}}}}}
          deep-b (edn-insp/bound-edn deep-val {:edn/max-depth 4})]
      (is (= 7 (count bounded)))
      (is (= 24 (:edn/omitted (peek bounded))))
      (is (str/includes? printed ":edn/omitted"))
      (is (true? (get-in deep-b [:a :b :c :d :edn/truncated]))))))

(deftest async-buffer-coalesce-test
  (testing "coalesce-by-key tracks coalesced separately from dropped"
    (let [b0 (ab/init-buffer {:max-size 2 :strategy :coalesce-by-key
                              :key-fn :id})
          b1 (-> b0
                 (ab/push {:id :a :v 1})
                 (ab/push {:id :b :v 2})
                 (ab/push {:id :a :v 3})
                 (ab/push {:id :c :v 4}))
          {:keys [batch buffer]} (ab/drain b1)]
      (is (= [{:id :a :v 3} {:id :c :v 4}] batch))
      (is (= 1 (ab/coalesced-count b1)))
      (is (= 1 (ab/dropped-count b1)))
      (is (ab/empty-buffer? buffer))
      (is (ab/valid-buffer? buffer)))))

(deftest controls-toggle-and-clamp-test
  (testing "toggle attrs include role=switch and aria-checked; clamp-range-val"
    (let [t-on (ctrl/build-toggle-attrs "t1" true {})
          t-off (ctrl/build-toggle-attrs "t2" false {:control/disabled? true})]
      (is (= "switch" (:role t-on)))
      (is (true? (:aria-checked t-on)))
      (is (false? (:aria-checked t-off)))
      (is (true? (:disabled t-off))))
    (is (= 10.0 (ctrl/clamp-range-val 99 {:control/min 0 :control/max 10})))
    (is (= 0.0 (ctrl/clamp-range-val -5 {:control/min 0 :control/max 10})))
    (is (= 50.0 (ctrl/clamp-range-val 50 {})))
    (is (nil? (ctrl/parse-range-value "NaN" 1 0 10)))
    (is (nil? (ctrl/parse-range-value "Infinity" 1 0 10)))
    (is (nil? (ctrl/parse-range-value "-Infinity" 1 0 10)))
    (is (= 5 (ctrl/parse-range-value "5" 1 0 10)))))

(deftest overlay-adjacent-items-test
  (testing "adjacent-item-id wraps around and build-prev-next-ids handles size"
    (let [items [{:item/id :a} {:item/id :b} {:item/id :c}]]
      (is (= :c (ov/adjacent-item-id items :a -1)))
      (is (= :a (ov/adjacent-item-id items :c 1)))
      (is (= {:prev-id :c :next-id :b} (ov/build-prev-next-ids items :a)))
      (is (nil? (ov/build-prev-next-ids [{:item/id :only}] :only))))))

(defspec range-clamp-always-within-bounds 50
  (prop/for-all [raw (gen/choose -500 500)
                 lo (gen/choose -100 0)
                 hi (gen/choose 1 100)]
    (let [c (ctrl/clamp-range raw lo hi)]
      (and (<= (double lo) c) (<= c (double hi))))))

(defspec bound-edn-caps-large-collections 50
  (prop/for-all [n (gen/choose 0 50)]
    (let [v (vec (range n))
          b (edn-insp/bound-edn v {:edn/max-items 8 :edn/preview-items 6})]
      (if (> n 8)
        (= 7 (count b))
        (= n (count b))))))

(defspec overlay-transitions-always-valid 50
  (prop/for-all [mode (gen/elements [:normal :theater :fullscreen])
                 open? gen/boolean
                 pause? gen/boolean]
    (let [s0 (ov/init-state {:overlay/id "o1"})
          s1 (cond-> (ov/set-stage-mode s0 mode)
               open? (ov/toggle-controls)
               pause? (ov/toggle-paused))
          s2 (ov/set-stage-mode s1 :normal)]
      (and (ov/valid-state? s1)
           (ov/valid-state? s2)
           (false? (:overlay/controls-open? s2))))))

(defspec async-buffer-respects-max-size-and-counts 50
  (prop/for-all [max-sz (gen/choose 1 10)
                 strat (gen/elements [:drop-oldest :drop-newest
                                      :coalesce-by-key])
                 items (gen/vector gen/small-integer 0 40)]
    (let [b0 (ab/init-buffer {:max-size max-sz :strategy strat
                              :key-fn identity})
          b1 (reduce ab/push b0 items)]
      (and (ab/valid-buffer? b1)
           (<= (ab/buffer-count b1) max-sz)
           (= (count items)
              (+ (ab/buffer-count b1)
                 (ab/dropped-count b1)
                 (ab/coalesced-count b1)))))))
