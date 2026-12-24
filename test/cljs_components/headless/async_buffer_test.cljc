(ns cljs-components.headless.async-buffer-test
  "Property-based tests for the bounded/coalescing async buffer."
  (:require [cljs-components.util.async-buffer :as ab]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest init-buffer-defaults-test
  (testing "default max-size, strategy, and empty state"
    (let [{:buffer/keys [max-size strategy items dropped coalesced]}
          (ab/init-buffer)]
      (is (= 64 max-size))
      (is (= :drop-oldest strategy))
      (is (= [] items))
      (is (= 0 dropped))
      (is (= 0 coalesced)))))

(deftest drop-oldest-evicts-first-test
  (testing "oldest item is dropped when buffer is full"
    (let [b0 (ab/init-buffer {:max-size 2 :strategy :drop-oldest})
          b1 (-> b0 (ab/push :a) (ab/push :b) (ab/push :c))]
      (is (= [:b :c] (ab/peek-all b1)))
      (is (= 1 (ab/dropped-count b1))))))

(deftest drop-newest-rejects-new-test
  (testing "newest item is rejected when buffer is full"
    (let [b0 (ab/init-buffer {:max-size 2 :strategy :drop-newest})
          b1 (-> b0 (ab/push :a) (ab/push :b) (ab/push :c))]
      (is (= [:a :b] (ab/peek-all b1)))
      (is (= 1 (ab/dropped-count b1))))))

(deftest coalesce-by-key-replaces-test
  (testing "same key replaces in place and increments coalesced count"
    (let [b0 (ab/init-buffer {:max-size 3 :strategy :coalesce-by-key
                              :key-fn :id})
          b1 (-> b0
                 (ab/push {:id :a :v 1})
                 (ab/push {:id :b :v 2})
                 (ab/push {:id :a :v 3}))]
      (is (= [{:id :b :v 2} {:id :a :v 3}] (ab/peek-all b1)))
      (is (= 1 (ab/coalesced-count b1)))
      (is (= 0 (ab/dropped-count b1))))))

(deftest drain-returns-all-and-empties-test
  (testing "drain returns all items and leaves buffer empty"
    (let [b0 (ab/init-buffer {:max-size 5})
          b1 (-> b0 (ab/push :a) (ab/push :b) (ab/push :c))
          {:keys [batch buffer]} (ab/drain b1)]
      (is (= [:a :b :c] batch))
      (is (ab/empty-buffer? buffer))
      (is (= 0 (ab/buffer-count buffer))))))

(defspec buffer-count-never-exceeds-max 80
  (prop/for-all [max-sz (gen/choose 1 20)
                 strat (gen/elements [:drop-oldest :drop-newest
                                      :coalesce-by-key])
                 n (gen/choose 0 50)]
    (let [b0 (ab/init-buffer {:max-size max-sz :strategy strat
                              :key-fn identity})
          b1 (reduce ab/push b0 (range n))]
      (and (ab/valid-buffer? b1)
           (<= (ab/buffer-count b1) max-sz)))))

(defspec push-preserves-total-count-invariant 80
  (prop/for-all [max-sz (gen/choose 1 10)
                 strat (gen/elements [:drop-oldest :drop-newest
                                      :coalesce-by-key])
                 items (gen/vector gen/small-integer 0 40)]
    (let [b0 (ab/init-buffer {:max-size max-sz :strategy strat
                              :key-fn identity})
          b1 (reduce ab/push b0 items)]
      (= (count items)
         (+ (ab/buffer-count b1)
            (ab/dropped-count b1)
            (ab/coalesced-count b1))))))

(defspec drain-then-empty 50
  (prop/for-all [max-sz (gen/choose 1 10)
                 items (gen/vector gen/small-integer 0 30)]
    (let [b0 (ab/init-buffer {:max-size max-sz})
          b1 (reduce ab/push b0 items)
          {:keys [batch buffer]} (ab/drain b1)]
      (and (= (ab/buffer-count b1) (count batch))
           (ab/empty-buffer? buffer)
           (ab/valid-buffer? buffer)))))

(defspec pop-batch-respects-n 50
  (prop/for-all [max-sz (gen/choose 1 10)
                 items (gen/vector gen/small-integer 0 30)
                 n (gen/choose 0 40)]
    (let [b0 (ab/init-buffer {:max-size max-sz})
          b1 (reduce ab/push b0 items)
          {:keys [batch buffer]} (ab/pop-batch b1 n)]
      (and (<= (count batch) n)
           (<= (count batch) (ab/buffer-count b1))
           (= (- (ab/buffer-count b1) (count batch))
              (ab/buffer-count buffer))))))

(defspec coalesce-by-key-deduplicates 50
  (prop/for-all [keys-seq (gen/vector (gen/choose 0 5) 0 30)
                 max-sz (gen/choose 1 10)]
    (let [b0 (ab/init-buffer {:max-size max-sz
                              :strategy :coalesce-by-key
                              :key-fn identity})
          b1 (reduce ab/push b0 keys-seq)
          result (ab/peek-all b1)]
      (and (ab/valid-buffer? b1)
           (= (count result) (count (distinct result)))
           (<= (count result) max-sz)))))
