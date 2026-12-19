(ns cljs-components.headless.text-input-test
  "Pure .cljc unit and property-based tests for headless text input."
  (:require [cljs-components.headless.text-input :as ti]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest numeric-draft-preservation-test
  (testing "intermediate drafts stay in :input/draft without clobbering value"
    (let [props {:input/id "n" :input/type :number :input/value 42}
          s0 (ti/init-state props)
          r1 (ti/on-change s0 "-" props)
          r2 (ti/on-change (:state r1) "3." props)
          r3 (ti/on-change (:state r2) "3.14" props)]
      (is (= "-" (get-in r1 [:state :input/draft])))
      (is (= 42 (get-in r1 [:state :input/value])))
      (is (empty? (:effects r1)))
      (is (= "3." (get-in r2 [:state :input/draft])))
      (is (= 3.0 (get-in r2 [:state :input/value])))
      (is (= 3.14 (get-in r3 [:state :input/value]))))))

(deftest ime-composition-gates-validate-and-commit-test
  (testing "compositionstart suppresses commit/errors until compositionend"
    (let [props {:input/id "ime" :input/required? true
                 :input/validate-on :change :input/commit-on #{:change}}
          s0 (ti/init-state props)
          s1 (ti/on-composition-start s0)
          r2 (ti/on-change s1 "nihon" props)
          r3 (ti/on-composition-end (:state r2) "日本" props)]
      (is (true? (get-in r2 [:state :input/composing?])))
      (is (empty? (:effects r2)))
      (is (empty? (get-in r2 [:state :input/errors])))
      (is (false? (get-in r3 [:state :input/composing?])))
      (is (= [[:fx/emit-commit "日本"]] (:effects r3))))))

(deftest ime-safe-enter-commit-test
  (testing "Enter blocked during composing?, isComposing, or keyCode 229"
    (let [props {:input/id "chat" :input/type :textarea
                 :input/commit-on #{:enter}}
          s0 (ti/init-state (assoc props :input/value "hi"))
          s-comp (ti/on-composition-start s0)]
      (is (empty? (:effects (ti/on-key-down s-comp {:key "Enter"} props))))
      (is (empty? (:effects (ti/on-key-down s0 {:key "Enter"
                                                 :is-composing? true} props))))
      (is (empty? (:effects (ti/on-key-down s0 {:key "Enter"
                                                 :key-code 229} props))))
      (is (empty? (:effects (ti/on-key-down s0 {:key "Enter"
                                                 :shift? true} props))))
      (let [ok (ti/on-key-down s0 {:key "Enter"} props)]
        (is (some #(= :fx/prevent-default (first %)) (:effects ok)))
        (is (some #(= [:fx/emit-commit "hi"] %) (:effects ok)))))))

(deftest aria-error-linked-only-when-invalid-test
  (testing "aria-invalid defaults to false; error-id omitted until invalid"
    (let [props {:input/id "mail" :input/required? true
                 :input/helper "Format: you@example.com"
                 :input/validate-on :blur}
          s0 (ti/init-state props)
          a0 (ti/build-input-attrs s0 props)
          r1 (ti/on-blur s0 props)
          a1 (ti/build-input-attrs (:state r1) props)]
      (is (= "false" (:aria-invalid a0)))
      (is (= "mail-helper" (:aria-describedby a0)))
      (is (= "true" (:aria-invalid a1)))
      (is (= "mail-helper mail-error" (:aria-describedby a1))))))

(defspec reconcile-external-idempotent 50
  (prop/for-all [ext gen/string-ascii
                 init gen/string-ascii]
    (let [props {:input/id "r" :input/value init}
          s0 (ti/init-state props)
          s1 (ti/reconcile-external s0 ext props)
          s2 (ti/reconcile-external s1 ext props)]
      (= s1 s2))))

(defspec ime-never-emits-effects-during-composition 50
  (prop/for-all [raw gen/string-ascii]
    (let [props {:input/id "p" :input/required? true
                 :input/commit-on #{:change} :input/validate-on :change}
          s0 (ti/on-composition-start (ti/init-state props))
          res (ti/on-change s0 raw props)]
      (and (empty? (:effects res))
           (= raw (get-in res [:state :input/draft]))
           (empty? (get-in res [:state :input/errors]))))))

(defspec dirty-flag-matches-uncommitted-value 50
  (prop/for-all [raw gen/string-ascii]
    (let [props {:input/id "d" :input/commit-on #{:blur} :input/value "seed"}
          s0 (ti/init-state props)
          s1 (:state (ti/on-change s0 raw props))]
      (= (:input/dirty? s1)
         (not= (:input/value s1) (:input/committed-value s1))))))

(defspec aria-invalid-always-explicit-string 50
  (prop/for-all [raw gen/string-ascii
                 req? gen/boolean]
    (let [props {:input/id "a" :input/required? req?
                 :input/validate-on :change}
          s1 (:state (ti/on-change (ti/init-state props) raw props))
          attrs (ti/build-input-attrs s1 props)
          desc (or (:aria-describedby attrs) "")]
      (and (#{"true" "false"} (:aria-invalid attrs))
           (if (= "true" (:aria-invalid attrs))
             (str/includes? desc "a-error")
             (not (str/includes? desc "a-error")))))))
