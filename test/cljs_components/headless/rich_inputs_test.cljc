(ns cljs-components.headless.rich-inputs-test
  "Unit and PBT tests for widgets & pickers inputs, navigation, and display."
  (:require [cljs-components.headless.accordion :as acc]
            [cljs-components.headless.avatar :as av]
            [cljs-components.headless.breadcrumb :as bc]
            [cljs-components.headless.inline-edit :as ie]
            [cljs-components.headless.slider :as sl]
            [cljs-components.headless.tag-input :as ti]
            [cljs-components.headless.toggle-group :as tg]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest accordion-single-and-multi-test
  (testing "single non-collapsible vs multiple and roving nav"
    (let [items [{:item/id :a :item/title "A"}
                 {:item/id :b :item/title "B" :item/disabled? true}
                 {:item/id :c :item/title "C"}]
          s0 (acc/init-state {:accordion/id "ac1" :accordion/items items
                              :accordion/default-expanded [:a]
                              :accordion/collapsible? false})
          s1 (acc/toggle-item s0 items :a)
          s2 (acc/toggle-item s0 items :c)
          m0 (acc/init-state {:accordion/items items
                              :accordion/multiple? true})
          m1 (-> m0 (acc/toggle-item items :a) (acc/toggle-item items :c))
          rk (acc/on-key-down s0 items "ArrowDown")]
      (is (acc/valid-state? s0))
      (is (= #{:a} (:accordion/expanded s1)))
      (is (= #{:c} (:accordion/expanded s2)))
      (is (= #{:a :c} (:accordion/expanded m1)))
      (is (= :c (:focus-id rk)))
      (is (= "ac1-panel-a"
             (:aria-controls (acc/build-trigger-attrs s0 (first items)))))
      (is (true? (:hidden (acc/build-panel-attrs s0 (last items))))))))

(deftest breadcrumb-and-avatar-test
  (testing "breadcrumb truncation & aria-current; avatar initials"
    (let [items (mapv #(hash-map :item/label (str "P" %)) (range 1 6))
          vis (bc/visible-items items 3)
          meta-m (av/normalize-props {:avatar/name "Ada Lovelace"
                                      :avatar/size :lg :avatar/shape :square
                                      :avatar/status :online})]
      (is (= 3 (count vis)))
      (is (true? (:item/ellipsis? (second vis))))
      (is (= "P5" (:item/label (last vis))))
      (is (= "page" (:aria-current (bc/build-item-attrs true))))
      (is (= "Breadcrumb" (:aria-label (bc/build-nav-attrs {}))))
      (is (= "AL" (av/initials "Ada  Lovelace")))
      (is (= "A" (av/initials "Ada")))
      (is (= "?" (av/initials "   ")))
      (is (av/valid-meta? meta-m)))))

(deftest slider-single-and-range-test
  (testing "step snap, range non-crossing, and keyboard nav"
    (let [s0 (sl/init-state {:slider/id "sl1" :slider/min 0 :slider/max 100
                             :slider/step 5 :slider/default-value 50})
          s1 (:state (sl/on-key-down s0 0 "ArrowRight"))
          s2 (:state (sl/on-key-down s0 0 "End"))
          r0 (sl/init-state {:slider/mode :range :slider/min 0 :slider/max 100
                             :slider/step 10 :slider/value [20 60]})
          r1 (sl/set-thumb r0 0 90)
          r2 (sl/set-thumb r0 1 10)
          a0 (sl/build-thumb-attrs r0 0 {})]
      (is (sl/valid-state? s0))
      (is (= 55 (:slider/value s1)))
      (is (= 100 (:slider/value s2)))
      (is (= [60 60] (:slider/value r1)))
      (is (= [20 20] (:slider/value r2)))
      (is (= "slider" (:role a0)))
      (is (= 60 (:aria-valuemax a0))))))

(deftest tag-input-and-toggle-group-test
  (testing "tag dedupe/max/backspace; toggle-group RTL roving"
    (let [t0 (ti/init-state {:tag-input/id "ti1" :tag-input/tags ["clj"]})
          t1 (ti/add-tag t0 "CLJ" {})
          t2 (ti/add-tag t0 "cljs" {:tag-input/max-tags 2})
          t3 (ti/add-tag t2 "reagent" {:tag-input/max-tags 2})
          tk (ti/on-key-down t2 "Backspace" {})
          opts [{:value :l :label "L"} {:value :c :label "C"}
                {:value :r :label "R"}]
          norm (tg/normalize-options opts)
          g0 (tg/init-state {:toggle-group/options opts
                             :toggle-group/default-value :l})
          gl (tg/on-key-down g0 norm "ArrowLeft" {:toggle-group/dir :rtl})]
      (is (ti/valid-state? t2))
      (is (false? (:tag-input/valid? t1)))
      (is (= ["clj" "cljs"] (:tag-input/tags t2)))
      (is (false? (:tag-input/valid? t3)))
      (is (= ["clj"] (:tag-input/tags (:state tk))))
      (is (= ["cljs" "babashka"]
             (ti/filtered-suggestions t0 ["CLJ" "cljs" "babashka"])))
      (is (= ["cljs"]
             (ti/filtered-suggestions (ti/set-draft t0 "cl")
                                      ["CLJ" "cljs" "babashka"])))
      (is (tg/valid-state? g0))
      (is (= :c (:toggle-group/value (:state gl)))))))

(deftest inline-edit-lifecycle-test
  (testing "view -> edit -> invalid rejected -> valid commit / Escape cancel"
    (let [props {:inline-edit/id "ie1" :inline-edit/value "Alpha"
                 :input/required? true}
          s0 (ie/init-state props)
          s1 (ie/start-edit s0 props)
          s-bad (ie/set-draft s1 "   ")
          bad-res (ie/commit-edit s-bad props)
          s-ok (ie/set-draft (:state bad-res) "Beta")
          ok-res (ie/commit-edit s-ok props)
          esc-res (ie/on-key-down s-bad "Escape" props)]
      (is (ie/valid-state? s0))
      (is (true? (:inline-edit/editing? s1)))
      (is (false? (:committed? bad-res)))
      (is (false? (:inline-edit/valid? (:state bad-res))))
      (is (true? (:committed? ok-res)))
      (is (= "Beta" (:value ok-res)))
      (is (false? (:inline-edit/editing? (:state esc-res))))
      (is (= "Alpha" (:inline-edit/draft (:state esc-res)))))))

(defspec slider-range-never-crosses 60
  (prop/for-all [raw-a (gen/choose -50 150)
                 raw-b (gen/choose -50 150)
                 step (gen/elements [1 5 10])
                 ops (gen/vector (gen/tuple (gen/elements [0 1])
                                            (gen/choose -20 120)) 0 15)]
    (let [init (sl/init-state {:slider/mode :range :slider/min 0
                               :slider/max 100 :slider/step step
                               :slider/value [raw-a raw-b]})
          final (reduce (fn [st [i v]] (sl/set-thumb st i v)) init ops)
          [lo hi] (:slider/value final)]
      (and (sl/valid-state? final)
           (<= 0 lo hi 100)))))

(defspec tag-input-dedupe-and-max-invariant 50
  (prop/for-all [inputs (gen/vector (gen/elements ["a" "A" "b" "c" " " "d"])
                                    0 15)
                 cap (gen/choose 1 4)]
    (let [props {:tag-input/max-tags cap :tag-input/allow-duplicates? false}
          final (reduce #(ti/add-tag %1 %2 props) (ti/init-state props) inputs)
          tags (:tag-input/tags final)
          lc (map clojure.string/lower-case tags)]
      (and (ti/valid-state? final)
           (<= (count tags) cap)
           (= (count lc) (count (set lc)))))))

(defspec breadcrumb-truncation-bounded 50
  (prop/for-all [n (gen/choose 0 12)
                 cap (gen/choose 2 8)]
    (let [items (mapv #(hash-map :item/label (str %)) (range n))
          vis (bc/visible-items items cap)]
      (and (<= (count vis) cap)
           (or (zero? n) (= (last items) (last vis)))))))

(defspec avatar-initials-non-empty 50
  (prop/for-all [s gen/string-ascii]
    (let [res (av/initials s)]
      (and (string? res) (<= 1 (count res) 2)))))

(defspec toggle-group-never-selects-disabled 50
  (prop/for-all [flags (gen/vector gen/boolean 1 6)
                 keys-seq (gen/vector (gen/elements ["ArrowLeft" "ArrowRight"
                                                     "Home" "End" " "]) 0 12)
                 dir (gen/elements [:ltr :rtl])]
    (let [opts (mapv (fn [i d?] {:value i :label (str i) :disabled d?})
                     (range (count flags)) flags)
          norm (tg/normalize-options opts)
          props {:toggle-group/options opts :toggle-group/dir dir}
          final (reduce #(:state (tg/on-key-down %1 norm %2 props))
                        (tg/init-state props) keys-seq)
          v (:toggle-group/value final)
          match (some #(when (= v (:option/value %)) %) norm)]
      (and (tg/valid-state? final)
           (or (nil? match) (false? (:option/disabled? match)))))))
