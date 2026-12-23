(ns cljs-components.headless.p0-forms-test
  "Unit and PBT tests for P0 checkbox, radio-group, switch, pagination, upload."
  (:require [cljs-components.headless.checkbox :as cb]
            [cljs-components.headless.file-upload :as fu]
            [cljs-components.headless.pagination :as pg]
            [cljs-components.headless.radio-group :as rg]
            [cljs-components.headless.switch :as sw]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest checkbox-tristate-and-aria-test
  (testing "indeterminate clears to checked=true, ARIA reports mixed"
    (let [props {:checkbox/id "c1" :checkbox/indeterminate? true
                 :checkbox/description "Desc" :checkbox/helper "Help"
                 :checkbox/error "Required"}
          s0 (cb/init-state props)
          a0 (cb/build-input-attrs s0 props)
          s1 (cb/toggle s0)
          a1 (cb/build-input-attrs s1 props)
          s2 (cb/toggle s1)
          s3 (cb/toggle s2 true)]
      (is (cb/valid-state? s0))
      (is (= "mixed" (:aria-checked a0)))
      (is (= "indeterminate" (:data-state a0)))
      (is (= "true" (:aria-invalid a0)))
      (is (= "c1-desc c1-helper c1-error" (:aria-describedby a0)))
      (is (true? (:checkbox/checked? s1)))
      (is (false? (:checkbox/indeterminate? s1)))
      (is (= "true" (:aria-checked a1)))
      (is (false? (:checkbox/checked? s2)))
      (is (= s2 s3)))))

(deftest checkbox-group-test
  (testing "group toggle adds/removes without duplicates and sets ARIA"
    (let [props {:checkbox-group/id "g1" :checkbox-group/helper "Pick"
                 :checkbox-group/values [:a]}
          s0 (cb/init-group-state props)
          s1 (cb/toggle-group-value s0 :b)
          s2 (cb/toggle-group-value s1 :a)
          ga (cb/build-group-attrs s2 props)]
      (is (cb/valid-group-state? s0))
      (is (= [:a :b] (:checkbox-group/values s1)))
      (is (= [:b] (:checkbox-group/values s2)))
      (is (= "group" (:role ga)))
      (is (= "g1-helper" (:aria-describedby ga))))))

(deftest radio-group-roving-and-aria-test
  (testing "arrows wrap, skip disabled, select, and Space selects focus"
    (let [opts [{:value :a :label "A"}
                {:value :b :label "B" :disabled true}
                {:value :c :label "C"}
                {:value false :label "False"}
                {:value nil :label "Nil"}]
          norm (rg/normalize-options opts)
          props {:radio-group/id "r1" :radio-group/options opts
                 :radio-group/value :a}
          s0 (rg/init-state props)
          r1 (rg/on-key-down s0 norm "ArrowDown")
          r2 (rg/on-key-down (:state r1) norm "ArrowLeft")
          r3 (rg/on-key-down (rg/init-state {:radio-group/id "r2"
                                             :radio-group/options opts})
                             norm " ")
          r4 (rg/on-key-down (:state r1) norm "End")
          ga (rg/build-group-attrs s0 props)
          tabs (mapv #(:tab-index (rg/build-radio-attrs s0 norm % props))
                     norm)]
      (is (rg/valid-state? s0))
      (is (= :c (:radio-group/value (:state r1))))
      (is (= :a (:radio-group/value (:state r2))))
      (is (= :a (:radio-group/value (:state r3))))
      (is (nil? (:radio-group/value (:state r4))))
      (is (some? (:radio-group/selected-key (:state r4))))
      (is (= "radiogroup" (:role ga)))
      (is (= 1 (count (filter zero? tabs)))))))

(deftest switch-state-and-aria-test
  (testing "switch emits string aria-checked and respects disabled"
    (let [props {:switch/id "sw1" :switch/label "Dark mode"
                 :switch/description "Uses dark palette"}
          s0 (sw/init-state props)
          a0 (sw/build-control-attrs s0 props)
          s1 (sw/toggle s0)
          a1 (sw/build-control-attrs s1 props)
          s2 (sw/toggle s1 true)]
      (is (sw/valid-state? s0))
      (is (= "switch" (:role a0)))
      (is (= "false" (:aria-checked a0)))
      (is (= "sw1-label" (:aria-labelledby a0)))
      (is (= "sw1-desc" (:aria-describedby a0)))
      (is (= "true" (:aria-checked a1)))
      (is (= s1 s2)))))

(deftest pagination-window-and-aria-test
  (testing "ellipsis windowing, bounds, summary, and aria-current"
    (let [s0 (pg/init-state {:pagination/id "p1" :pagination/page 5
                             :pagination/total-pages 20
                             :pagination/total-items 200
                             :pagination/page-size 10})
          s-first (pg/go-to-page s0 0)
          s-last (pg/go-to-page s0 99)]
      (is (pg/valid-state? s0))
      (is (= [1 :ellipsis 4 5 6 :ellipsis 20] (pg/page-items 5 20)))
      (is (= [1 2 3 4 5] (pg/page-items 3 5)))
      (is (= [1 2 3 4 :ellipsis 10] (pg/page-items 3 10)))
      (is (= 1 (:pagination/page s-first)))
      (is (true? (:disabled (pg/build-prev-attrs s-first {}))))
      (is (= 20 (:pagination/page s-last)))
      (is (true? (:disabled (pg/build-next-attrs s-last {}))))
      (is (= "page" (:aria-current (pg/build-page-attrs s0 5 {}))))
      (is (nil? (:aria-current (pg/build-page-attrs s0 4 {}))))
      (is (= "Pagination" (:aria-label (pg/build-nav-attrs {}))))
      (is (= "Showing 41-50 of 200" (pg/page-range-summary s0)))
      (is (= "0 items" (pg/page-range-summary
                        (pg/init-state {:pagination/total-items 0})))))))

(deftest file-upload-validation-and-drag-test
  (testing "accept, max-size, max-files, drag-depth, and ARIA"
    (let [props {:file-upload/id "fu1" :file-upload/accept ".pdf,image/*"
                 :file-upload/max-size 1000 :file-upload/max-files 2
                 :file-upload/multiple? true :file-upload/hint "PDF/Images"}
          ok-pdf {:file/id "1" :file/name "CV.PDF" :file/size 500 :file/type ""}
          ok-img {:file/id "2" :file/name "p.png" :file/size 400
                  :file/type "image/png"}
          bad-ext {:file/id "3" :file/name "x.exe" :file/size 10
                   :file/type "application/octet-stream"}
          big-pdf {:file/id "4" :file/name "big.pdf" :file/size 2000
                   :file/type "application/pdf"}
          extra {:file/id "5" :file/name "e.pdf" :file/size 100
                 :file/type "application/pdf"}
          s0 (fu/init-state props)
          s1 (fu/add-files s0 [ok-pdf bad-ext big-pdf ok-img extra] props)
          d1 (-> s0 fu/drag-enter fu/drag-enter fu/drag-leave)
          d2 (-> d1 fu/drag-leave fu/drag-leave)
          ia (fu/build-input-attrs s1 props)
          ta (fu/build-trigger-attrs s1 props)]
      (is (fu/valid-state? s1))
      (is (= ["1" "2"] (mapv :file/id (:file-upload/files s1))))
      (is (= [:invalid-type :too-large :max-files]
             (mapv :error/code (:file-upload/errors s1))))
      (is (true? (:file-upload/dragging? d1)))
      (is (= 1 (:file-upload/drag-depth d1)))
      (is (false? (:file-upload/dragging? d2)))
      (is (= 0 (:file-upload/drag-depth d2)))
      (is (= -1 (:tab-index ia)))
      (is (= "true" (:aria-hidden ia)))
      (is (= "fu1-hint fu1-error" (:aria-describedby ta)))
      (is (= "true" (:aria-invalid ta)))
      (is (= 1 (count (:file-upload/files (fu/remove-file s1 "1"))))))))

(defspec checkbox-toggle-involution 50
  (prop/for-all [checked? gen/boolean]
    (let [s0 (cb/init-state {:checkbox/checked? checked?
                             :checkbox/indeterminate? false})
          s2 (-> s0 cb/toggle cb/toggle)]
      (and (cb/valid-state? s0)
           (cb/valid-state? s2)
           (= checked? (:checkbox/checked? s2))))))

(defspec checkbox-group-toggle-involution 50
  (prop/for-all [initial (gen/vector-distinct gen/keyword {:max-elements 8})
                 target gen/keyword]
    (let [s0 (cb/init-group-state {:checkbox-group/values initial})
          s1 (cb/toggle-group-value s0 target)
          s2 (cb/toggle-group-value s1 target)]
      (and (cb/valid-group-state? s1)
           (not= (cb/group-selected? s0 target)
                 (cb/group-selected? s1 target))
           (= (cb/group-selected? s0 target)
              (cb/group-selected? s2 target))))))

(defspec switch-double-toggle-involution 50
  (prop/for-all [checked? gen/boolean]
    (let [s0 (sw/init-state {:switch/checked? checked?})
          s2 (-> s0 sw/toggle sw/toggle)]
      (and (sw/valid-state? s2)
           (= checked? (:switch/checked? s2))))))

(defspec radio-group-never-selects-disabled 50
  (prop/for-all [flags (gen/vector gen/boolean 1 8)
                 keys-seq (gen/vector
                           (gen/elements ["ArrowDown" "ArrowUp"
                                          "ArrowLeft" "ArrowRight"
                                          "Home" "End" " "])
                           0 15)]
    (let [opts (mapv (fn [i d?] {:value i :label (str i) :disabled d?})
                     (range (count flags)) flags)
          norm (rg/normalize-options opts)
          final (reduce #(:state (rg/on-key-down %1 norm %2))
                        (rg/init-state {:radio-group/options opts})
                        keys-seq)
          sel-k (:radio-group/selected-key final)
          sel-opt (some #(when (= sel-k (:option/key %)) %) norm)]
      (and (rg/valid-state? final)
           (or (nil? sel-opt) (false? (:option/disabled? sel-opt)))))))

(defspec pagination-window-invariants 80
  (prop/for-all [total (gen/choose 1 50)
                 raw-cur (gen/choose -5 60)
                 sib (gen/choose 0 3)
                 bnd (gen/choose 0 3)]
    (let [cur (pg/clamp-page raw-cur total)
          items (pg/page-items raw-cur total {:sibling-count sib
                                              :boundary-count bnd})
          nums (filterv int? items)
          pairs (partition 2 1 items)]
      (and (<= 1 cur total)
           (or (empty? nums) (apply < nums))
           (every? #(not= [:ellipsis :ellipsis] %) pairs)
           (some #{cur} nums)
           (or (zero? bnd) (and (some #{1} nums) (some #{total} nums)))))))

(defspec file-upload-drag-depth-non-negative 50
  (prop/for-all [ops (gen/vector (gen/elements [:enter :leave :drop]) 0 30)]
    (let [apply-op (fn [st op]
                     (case op
                       :enter (fu/drag-enter st)
                       :leave (fu/drag-leave st)
                       :drop (fu/drag-drop st)))
          final (reduce apply-op (fu/init-state {}) ops)]
      (and (fu/valid-state? final)
           (>= (:file-upload/drag-depth final) 0)
           (= (:file-upload/dragging? final)
              (pos? (:file-upload/drag-depth final)))))))
