(ns cljs-components.headless.p1-widgets-test
  "Unit and PBT tests for command, date-picker, tree, stepper, and sheet."
  (:require [cljs-components.headless.command :as cmd]
            [cljs-components.headless.date-picker :as dp]
            [cljs-components.headless.sheet :as sheet]
            [cljs-components.headless.stepper :as stp]
            [cljs-components.headless.tree :as tree]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private cmd-items
  [{:item/id :new :item/label "New Document" :item/group "File"}
   {:item/id :save :item/label "Save File" :item/group "File"}
   {:item/id :dis :item/label "Disabled Cmd" :item/disabled? true}
   {:item/id :theme :item/label "Toggle Theme" :item/group "View"
    :item/keywords ["dark" "light"]}])

(def ^:private tree-nodes
  [{:node/id :src :node/label "src"
    :node/children [{:node/id :core :node/label "core.cljc"}
                    {:node/id :dis :node/label "skip" :node/disabled? true}]}
   {:node/id :test :node/label "test"
    :node/children [{:node/id :t1 :node/label "app_test.cljc"}]}
   {:node/id :readme :node/label "README.md"}])

(def ^:private step-defs
  [{:step/id :a :step/label "Account"}
   {:step/id :b :step/label "Profile"}
   {:step/id :c :step/label "Review"}])

(deftest command-fuzzy-and-nav-test
  (testing "fuzzy ranking, recent boost, groups, and Escape/Enter"
    (let [s0 (cmd/open-palette (cmd/init-state {:command/id "c1"}) cmd-items)
          s1 (cmd/set-query s0 "nd" cmd-items)
          s2 (cmd/set-query s0 "dark" cmd-items)
          sel (cmd/on-key-down s2 "Enter" cmd-items)
          esc (cmd/on-key-down s0 "Escape" cmd-items)
          rec (cmd/filter-items cmd-items "" [:theme])]
      (is (cmd/valid-state? s0))
      (is (= :new (:command/active-id s1)))
      (is (= :theme (:command/active-id s2)))
      (is (= :select (:action sel)))
      (is (= [:theme] (:command/recent-ids (:state sel))))
      (is (= :theme (:item/id (first rec))))
      (is (= :close (:action esc)))
      (is (false? (:command/open? (:state esc))))
      (is (= 3 (count (cmd/group-items cmd-items)))))))

(deftest date-picker-leap-and-range-test
  (testing "leap years 1900/2000/2024/2100, bounds, and range ordering"
    (let [s0 (dp/init-state {:date-picker/id "dp1"
                             :date-picker/mode :range
                             :date-picker/default-focus "2024-02-15"})
          s1 (dp/select-date s0 "2024-02-29" {})
          s2 (dp/select-date s1 "2024-02-10" {})
          bad (dp/select-date s0 "2023-02-29" {})
          oob (dp/select-date s0 "2024-03-10"
                              {:date-picker/max "2024-03-01"})]
      (is (false? (dp/leap-year? 1900)))
      (is (true? (dp/leap-year? 2000)))
      (is (true? (dp/leap-year? 2024)))
      (is (false? (dp/leap-year? 2100)))
      (is (nil? (dp/parse-iso "1900-02-29")))
      (is (= {:year 2024 :month 2 :day 29} (dp/parse-iso "2024-02-29")))
      (is (= {:start "2024-02-10" :end "2024-02-29"} (:date-picker/value s2)))
      (is (= s0 bad))
      (is (= s0 oob))
      (is (= 6 (dp/day-of-week {:year 2000 :month 1 :day 1}))))))

(deftest tree-flatten-and-keys-test
  (testing "expand/collapse, ArrowRight/Left, and * expand siblings"
    (let [s0 (tree/init-state {:tree/id "t1" :tree/nodes tree-nodes})
          r1 (tree/on-key-down s0 tree-nodes "ArrowRight")
          r2 (tree/on-key-down (:state r1) tree-nodes "ArrowRight")
          r3 (tree/on-key-down (:state r2) tree-nodes "ArrowLeft")
          r4 (tree/on-key-down (:state r3) tree-nodes "ArrowLeft")
          rs (tree/on-key-down s0 tree-nodes "*")
          exp-s (:tree/expanded (:state rs))
          flat-all (tree/flatten-visible tree-nodes exp-s)]
      (is (tree/valid-state? s0))
      (is (= 3 (count (tree/flatten-visible tree-nodes #{}))))
      (is (contains? (:tree/expanded (:state r1)) :src))
      (is (= :core (:tree/active-id (:state r2))))
      (is (= :src (:tree/active-id (:state r3))))
      (is (not (contains? (:tree/expanded (:state r4)) :src)))
      (is (= #{:src :test} (:tree/expanded (:state rs))))
      (is (= 6 (count flat-all))))))

(deftest stepper-linear-guard-test
  (testing "linear stepper blocks skipping ahead and advancing past errors"
    (let [s0 (stp/init-state {:stepper/id "st1"
                              :stepper/steps step-defs
                              :stepper/linear? true})
          s-err (stp/mark-error s0 :a true)
          s-ok (stp/go-next s0 step-defs)]
      (is (stp/valid-state? s0))
      (is (false? (stp/can-go-to? s0 step-defs 2)))
      (is (false? (stp/can-advance? s-err step-defs)))
      (is (= 1 (:stepper/current-idx s-ok)))
      (is (= :completed (stp/step-status s-ok (first step-defs) 0)))
      (is (= "step" (:aria-current (stp/build-step-attrs
                                    s-ok (second step-defs) 1))))
      (is (= 0 (:stepper/current-idx (stp/go-prev s-ok step-defs)))))))

(deftest sheet-open-close-and-aria-test
  (testing "sheet side, closedby, aria linkage, and close return value"
    (let [s0 (sheet/init-state {:sheet/id "sh1" :sheet/side :start})
          s1 (sheet/open-sheet s0)
          s2 (sheet/close-sheet s1 "saved")
          a1 (sheet/build-dialog-attrs s1 {:sheet/title "Filters"
                                           :sheet/closedby :closerequest})]
      (is (sheet/valid-state? s0))
      (is (= "start" (:data-side a1)))
      (is (= "closerequest" (:closedby a1)))
      (is (= "sh1-title" (:aria-labelledby a1)))
      (is (false? (:sheet/open? s2)))
      (is (= "saved" (:sheet/return-value s2))))))

(defspec iso-date-roundtrip-and-epoch-invariant 50
  (prop/for-all [y (gen/choose 1900 2200)
                 m (gen/choose 1 12)
                 d (gen/choose 1 31)]
    (let [clamped (min d (dp/days-in-month y m))
          dm {:year y :month m :day clamped}
          iso (dp/format-iso dm)]
      (and (dp/valid-date? dm)
           (= dm (dp/parse-iso iso))
           (= dm (dp/epoch-day->date (dp/date->epoch-day dm)))))))

(defspec calendar-grid-always-42-cells 50
  (prop/for-all [y (gen/choose 1900 2200)
                 m (gen/choose 1 12)
                 ws (gen/elements [:mon :sun])]
    (let [cells (dp/calendar-grid y m ws)
          in-m (filter :in-month? cells)]
      (and (= 42 (count cells))
           (= (dp/days-in-month y m) (count in-m))
           (every? #(dp/valid-date? (:date %)) cells)))))

(defspec tree-flatten-levels-and-order-invariant 50
  (prop/for-all [exp (gen/fmap set (gen/vector (gen/elements [:src :test])
                                               0 2))]
    (let [rows (tree/flatten-visible tree-nodes exp)]
      (and (every? #(>= (:level %) 1) rows)
           (every? #(<= 1 (:pos-in-set %) (:set-size %)) rows)
           (= (count rows) (count (distinct (map :node/id rows))))))))

(defspec command-fuzzy-exact-scores-highest 50
  (prop/for-all [item (gen/elements cmd-items)]
    (let [lbl (:item/label item)
          exact (:score (cmd/fuzzy-score lbl lbl))
          vis (cmd/filter-items cmd-items lbl [])]
      (and (= 1000 exact)
           (= (:item/id item) (:item/id (first vis)))))))

(defspec stepper-idx-always-in-bounds 50
  (prop/for-all [linear? gen/boolean
                 moves (gen/vector (gen/choose -2 5) 1 15)]
    (let [s0 (stp/init-state {:stepper/id "pbt"
                              :stepper/steps step-defs
                              :stepper/linear? linear?})
          sf (reduce #(stp/go-to %1 step-defs %2) s0 moves)]
      (and (stp/valid-state? sf)
           (<= 0 (:stepper/current-idx sf) (dec (count step-defs)))))))
