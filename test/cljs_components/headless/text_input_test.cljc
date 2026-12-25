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

(deftest tel-and-date-types-supported-test
  (testing ":tel and :date produce matching HTML input type attrs"
    (doseq [t [:tel :date]]
      (let [props {:input/id (name t) :input/type t}
            attrs (ti/build-input-attrs (ti/init-state props) props)]
        (is (= (name t) (:type attrs)))))))

(deftest initial-error-prop-test
  (testing ":input/error seeds invalid state and touched flag on init"
    (let [props {:input/id "e" :input/error "Already taken"}
          st (ti/init-state props)
          attrs (ti/build-input-attrs st props)]
      (is (false? (:input/valid? st)))
      (is (true? (:input/touched? st)))
      (is (= "Already taken" (:error/message (first (:input/errors st)))))
      (is (= "true" (:aria-invalid attrs))))))

(deftest ime-pending-external-update-test
  (testing "external update stashed during IME applies when cancelled"
    (let [props {:input/id "ime" :input/value "old"}
          s1 (-> (ti/init-state props)
                 (ti/on-composition-start)
                 (ti/reconcile-external "server-new" props))
          r-cancel (ti/on-composition-end s1 "old" props)
          r-commit (ti/on-composition-end s1 "日本" props)]
      (is (= "old" (:input/draft s1)))
      (is (true? (:input/pending-external? s1)))
      (is (= "server-new" (get-in r-cancel [:state :input/draft])))
      (is (not (get-in r-cancel [:state :input/pending-external?])))
      (is (= "日本" (get-in r-commit [:state :input/draft]))))))

(deftest parse-fail-cancels-pending-debounce-test
  (testing "invalid parse cancels an earlier valid debounced commit"
    (let [props {:input/id "num" :input/type :number :input/debounce-ms 200
                 :input/commit-on #{:change}}
          r1 (ti/on-change (ti/init-state props) "12" props)
          r2 (ti/on-change (:state r1) "12x" props)]
      (is (true? (get-in r1 [:state :input/debounce-pending?])))
      (is (false? (get-in r2 [:state :input/debounce-pending?])))
      (is (= [[:fx/cancel-debounce]] (:effects r2))))))

(defspec ime-composition-round-trip-preserves-draft 50
  (prop/for-all [initial gen/string-ascii
                 during gen/string-ascii]
    (let [props {:input/id "ime" :input/value initial}
          s0 (ti/init-state props)
          s1 (ti/on-composition-start s0)
          s2 (:state (ti/on-change s1 during props))
          s3 (:state (ti/on-composition-end s2 during props))]
      (and (ti/valid-state? s3)
           (false? (:input/composing? s3))
           (nil? (:input/pending-external? s3))))))

(defspec clear-resets-to-empty 50
  (prop/for-all [initial gen/string-ascii]
    (let [props {:input/id "c" :input/value initial}
          s0 (ti/init-state props)
          {:keys [state effects]} (ti/clear s0 props)]
      (and (ti/valid-state? state)
           (= "" (:input/draft state))
           (false? (:input/dirty? state))
           (some #(= :fx/emit-commit (first %)) effects)
           (some #(= :fx/focus-input (first %)) effects)))))

(defspec toggle-password-involution 50
  (prop/for-all [_ gen/boolean]
    (let [s0 (ti/init-state {:input/id "pw" :input/type :password})
          s2 (-> s0 ti/toggle-password ti/toggle-password)]
      (= (:input/password-shown? s0) (:input/password-shown? s2)))))

(defspec reset-restores-value 50
  (prop/for-all [v1 gen/string-ascii
                 v2 gen/string-ascii]
    (let [props {:input/id "r" :input/value v1}
          s0 (ti/init-state props)
          s1 (ti/reset s0 v2 props)]
      (and (ti/valid-state? s1)
           (= v2 (:input/value s1))
           (= v2 (:input/committed-value s1))
           (false? (:input/dirty? s1))))))

(deftest commit-debounced-guards-test
  (testing "commit-debounced skips stale, composing, and non-pending states"
    (let [props {:input/id "deb" :input/value "a" :input/debounce-ms 100}
          s0 (ti/init-state props)
          {:keys [state]} (ti/on-change s0 "ab" props)
          ok (ti/commit-debounced state "ab")
          stale (ti/commit-debounced state "a")
          comp-st (ti/on-composition-start state)
          composing (ti/commit-debounced comp-st "ab")
          cleared (:state (ti/clear state props))
          after-clr (ti/commit-debounced cleared "ab")]
      (is (= [[:fx/emit-commit "ab"]] (:effects ok)))
      (is (false? (get-in ok [:state :input/dirty?])))
      (is (false? (get-in ok [:state :input/debounce-pending?])))
      (is (empty? (:effects stale)))
      (is (true? (get-in stale [:state :input/debounce-pending?])))
      (is (empty? (:effects composing)))
      (is (empty? (:effects after-clr)))))
  (testing "nil :number commit, on-blur flush, and external sync clear pending"
    (let [np {:input/id "n" :input/type :number :input/value 5
              :input/debounce-ms 100}
          n0 (ti/init-state np)
          n1 (:state (ti/on-change n0 "" np))
          n-ok (ti/commit-debounced n1 nil)
          blurred (:state (ti/on-blur n1 np))
          ext (ti/reconcile-external n1 nil np)]
      (is (= [[:fx/emit-commit nil]] (:effects n-ok)))
      (is (empty? (:effects (ti/commit-debounced blurred nil))))
      (is (false? (:input/debounce-pending? ext)))
      (is (empty? (:effects (ti/commit-debounced ext nil)))))))
