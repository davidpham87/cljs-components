(ns cljs-components.headless.data-content-test
  "Unit and PBT tests for data & UX virtual-list, diff, markdown, stat-kpi."
  (:require [cljs-components.headless.diff :as diff]
            [cljs-components.headless.markdown :as md]
            [cljs-components.headless.stat-kpi :as sk]
            [cljs-components.headless.virtual-list :as vl]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest virtual-list-edge-cases-test
  (testing "empty list and 100k-item viewport math"
    (let [empty-w (vl/compute-window {:total-count 0 :row-height 36
                                      :viewport-height 360 :scroll-top 100})
          big-w (vl/compute-window {:total-count 100000 :row-height 40
                                    :viewport-height 400 :scroll-top 4000
                                    :overscan 2})
          ra (vl/build-row-attrs 100 100000 40)]
      (is (vl/valid-window? empty-w))
      (is (zero? (:total-height empty-w)))
      (is (zero? (:visible-count empty-w)))
      (is (vl/valid-window? big-w))
      (is (= 98 (:start-idx big-w)))
      (is (= 112 (:end-idx big-w)))
      (is (= 4000000 (:total-height big-w)))
      (is (= "listitem" (:role ra)))
      (is (= 100000 (:aria-setsize ra)))
      (is (= 101 (:aria-posinset ra))))))

(deftest diff-basic-split-and-guard-test
  (testing "unified diff, summary counts, split-rows, and huge fallback"
    (let [old-s "a\nb\nc\nd"
          new-s "a\nx\nc\nd\ne"
          entries (diff/compute-diff old-s new-s)
          summ (diff/summarize-diff entries)
          rows (diff/split-rows entries)
          big-a (str/join "\n" (map #(str "a" %) (range 520)))
          big-b (str/join "\n" (map #(str "b" %) (range 520)))
          big-e (diff/compute-diff big-a big-b)]
      (is (every? diff/valid-entry? entries))
      (is (= {:added 2 :removed 1 :unchanged 3} summ))
      (is (some #(and (= "b" (:diff/text (:left %)))
                      (= "x" (:diff/text (:right %)))) rows))
      (is (= 1040 (count big-e))))))

(deftest markdown-blocks-inline-and-xss-test
  (testing "safe-href rejects XSS schemes and blocks parse cleanly"
    (let [src (str "# Title\n\n"
                   "Hello **bold** *em* `code` "
                   "[ok](https://example.com) "
                   "[bad](javascript:alert(1))\n\n"
                   "```clojure\n(+ 1 2)\n```\n\n"
                   "- one\n- two\n\n"
                   "| A | B |\n| - | - |\n| 1 | 2 |")
          blocks (md/parse-blocks src)
          types (mapv :type blocks)
          p-nodes (:children (second blocks))]
      (is (nil? (md/safe-href "javascript:alert(1)")))
      (is (nil? (md/safe-href "data:text/html,<script>")))
      (is (nil? (md/safe-href "vbscript:msg")))
      (is (nil? (md/safe-href "//evil.example/x")))
      (is (= "https://example.com" (md/safe-href "https://example.com")))
      (is (= "/docs" (md/safe-href "/docs")))
      (is (= "#sec" (md/safe-href "#sec")))
      (is (= [:heading :paragraph :code-block :ul :table] types))
      (is (= "(+ 1 2)" (:code (nth blocks 2))))
      (is (some #(and (= :link (:type %)) (nil? (:href %))) p-nodes)))))

(deftest stat-kpi-and-chart-shell-test
  (testing "trend normalization and chart toggle/column helpers"
    (let [cols (sk/normalize-columns [{:key :month :label "Month"} :val])]
      (is (= :up (sk/normalize-trend :up)))
      (is (= :flat (sk/normalize-trend :bogus)))
      (is (= "↑" (sk/trend-symbol :up)))
      (is (= "↓" (sk/trend-symbol :down)))
      (is (= "Month" (:col/label (first cols))))
      (is (= "val" (:col/label (second cols))))
      (is (= "42" (sk/cell-value {:val 42} :val)))
      (is (true? (:aria-pressed (sk/build-toggle-attrs true)))))))

(defspec virtual-list-window-invariants 60
  (prop/for-all [total (gen/choose 0 5000)
                 rh (gen/choose 10 100)
                 vh (gen/choose 50 1000)
                 st (gen/choose 0 500000)
                 ov (gen/choose 0 10)]
    (let [w (vl/compute-window {:total-count total :row-height rh
                                :viewport-height vh :scroll-top st
                                :overscan ov})
          sum-h (+ (:top-pad w) (* (:visible-count w) rh) (:bottom-pad w))]
      (and (vl/valid-window? w)
           (<= 0 (:start-idx w) (:end-idx w) total)
           (= (:total-height w) sum-h)
           (= (:total-height w) (* total rh))))))

(defspec diff-reconstructs-both-inputs-losslessly 60
  (let [line-gen (gen/elements ["a" "b" "c" "d" "e" "x"])]
    (prop/for-all [old-ls (gen/vector line-gen 0 16)
                   new-ls (gen/vector line-gen 0 16)]
      (let [entries (diff/compute-diff (str/join "\n" old-ls)
                                       (str/join "\n" new-ls))
            re-old (->> entries
                        (filter #(#{:same :remove} (:diff/type %)))
                        (mapv :diff/text))
            re-new (->> entries
                        (filter #(#{:same :add} (:diff/type %)))
                        (mapv :diff/text))]
        (and (every? diff/valid-entry? entries)
             (= old-ls re-old)
             (= new-ls re-new))))))

(defspec markdown-safe-href-blocks-js-scheme 50
  (prop/for-all [payload gen/string-ascii]
    (and (nil? (md/safe-href (str "javascript:" payload)))
         (nil? (md/safe-href (str "DATA:" payload)))
         (nil? (md/safe-href (str "JaVaScRiPt:" payload))))))
