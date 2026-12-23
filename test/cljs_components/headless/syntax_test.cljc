(ns cljs-components.headless.syntax-test
  "Unit and lossless round-trip PBT tests for headless syntax tokenizer."
  (:require [cljs-components.headless.syntax :as syntax]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest tokenize-edn-recognizes-kinds-test
  (testing "classifies keywords, strings, numbers, comments, brackets"
    (let [tokens (syntax/tokenize :edn "{:a \"hi\" 42} ; note")
          types (set (map :tok/type tokens))]
      (is (syntax/valid-tokens? tokens))
      (is (contains? types :keyword))
      (is (contains? types :string))
      (is (contains? types :number))
      (is (contains? types :comment))
      (is (contains? types :bracket)))))

(deftest line-count-baseline-test
  (testing "line-count returns at least 1 and counts trailing newlines"
    (is (= 1 (syntax/line-count "")))
    (is (= 1 (syntax/line-count "abc")))
    (is (= 3 (syntax/line-count "a\nb\n")))))

(defspec tokenize-lossless-round-trip 50
  (prop/for-all [fmt (gen/elements [:edn :json :plain :latex
                                    :html :markdown :yaml])
                 src gen/string-ascii]
    (let [tokens (syntax/tokenize fmt src)]
      (and (syntax/valid-tokens? tokens)
           (= src (apply str (map :tok/text tokens)))))))

(deftest edn-symbolic-values-test
  (testing "EDN ##Inf, ##-Inf, and ##NaN tokenize as :tag"
    (let [tokens (syntax/tokenize :edn "[##Inf ##-Inf ##NaN]")
          tags (set (map :tok/text (filter #(= :tag (:tok/type %)) tokens)))]
      (is (syntax/valid-tokens? tokens))
      (is (= #{"##Inf" "##-Inf" "##NaN"} tags)))))

(deftest normalize-format-open-multimethod-test
  (testing "aliases map cleanly and custom dialects extend via accretion"
    (is (= :edn (syntax/normalize-format :cljs)))
    (is (= :json (syntax/normalize-format :json-ld)))
    (is (= :json (syntax/normalize-format :csl-json)))
    (is (= :latex (syntax/normalize-format :tex)))
    (is (= :html (syntax/normalize-format :htm)))
    (is (= :markdown (syntax/normalize-format :md)))
    (is (= :yaml (syntax/normalize-format :text-kv)))
    (is (= :yaml (syntax/normalize-format :yml)))
    (is (= :yaml (syntax/normalize-format :bibtex)))
    (is (= :plain (syntax/normalize-format :unknown-fmt)))
    (defmethod syntax/normalize-format :x-toy-fmt [_] :x-toy)
    (defmethod syntax/tokenize-format :x-toy [_ src]
      [{:tok/type :special :tok/text (or src "")}])
    (try
      (is (= :x-toy (syntax/normalize-format :x-toy-fmt)))
      (is (= [{:tok/type :special :tok/text "ok"}]
             (syntax/tokenize :x-toy-fmt "ok")))
      (finally
        (remove-method syntax/normalize-format :x-toy-fmt)
        (remove-method syntax/tokenize-format :x-toy)))))
