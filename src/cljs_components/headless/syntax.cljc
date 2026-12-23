(ns cljs-components.headless.syntax
  "Pure lossless .cljc syntax tokenizer with open multimethod dispatch."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def TokenType
  "Malli schema for supported syntax token categories."
  [:enum :keyword :key :string :number :boolean :comment
   :tag :special :symbol :bracket :punctuation :whitespace :plain])

(def Token
  "Malli schema for a single lossless token slice."
  [:map {:closed false}
   [:tok/type TokenType]
   [:tok/text :string]])

(def Tokens
  "Malli schema for a vector of tokens."
  [:vector Token])

(def ^:private edn-specials
  #{"defn" "defn-" "def" "defonce" "defmacro" "defmulti" "defmethod"
    "ns" "let" "fn" "if" "when" "cond" "case" "loop" "recur" "for"
    "doseq" "require" "import" "assoc" "dissoc" "merge" "get" "get-in"
    "map" "filter" "reduce" "->" "->>" "comp" "partial" "apply"})

(def ^:private edn-re
  (re-pattern
   (str "(?:;[^\\n]*)|(?:\"(?:\\\\.|[^\"\\\\])*\")|"
        "(?:::?[A-Za-z0-9_*!?<>=+$&-]+(?:/[A-Za-z0-9_*!?<>=+$&-]+)?)|"
        "(?:#[A-Za-z][A-Za-z0-9_-]*)|"
        "(?:[+-]?\\d+(?:\\.\\d+)?(?:/\\d+)?(?:[eE][+-]?\\d+)?)|"
        "\\b(?:true|false|nil)\\b|[()\\[\\]{}]|"
        "[A-Za-z_*!?<>=+$&-][A-Za-z0-9_*!?<>=+$.&/-]*|\\s+|[\\s\\S]")))

(def ^:private json-re
  (re-pattern
   (str "(?:\"(?:\\\\.|[^\"\\\\])*\")|"
        "-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?|"
        "\\b(?:true|false|null)\\b|[\\{\\}\\[\\]]|[:,]|\\s+|[\\s\\S]")))

(def ^:private num-re
  #"[+-]?\d+(?:\.\d+)?(?:/\d+)?(?:[eE][+-]?\d+)?")

(defmulti normalize-format
  "Normalizes syntax format keywords to registered tokenizer dialects."
  identity)

(defmethod normalize-format :edn [_] :edn)
(defmethod normalize-format :clojure [_] :edn)
(defmethod normalize-format :clj [_] :edn)
(defmethod normalize-format :cljs [_] :edn)

(defmethod normalize-format :json [_] :json)
(defmethod normalize-format :json-ld [_] :json)
(defmethod normalize-format :json-schema [_] :json)

(defmethod normalize-format :default [_] :plain)

(defn- classify-edn
  [s]
  (cond
    (str/starts-with? s ";") :comment
    (str/starts-with? s "\"") :string
    (str/starts-with? s ":") :keyword
    (str/starts-with? s "#") :tag
    (#{"true" "false" "nil"} s) :boolean
    (contains? #{"(" ")" "[" "]" "{" "}"} s) :bracket
    (str/blank? s) :whitespace
    (re-matches num-re s) :number
    (contains? edn-specials s) :special
    (re-matches #"[A-Za-z_*!?<>=+$&-].*" s) :symbol
    :else :plain))

(defn- next-colon?
  [chunks idx]
  (loop [j (inc idx)]
    (when (< j (count chunks))
      (let [nx (nth chunks j)]
        (if (str/blank? nx) (recur (inc j)) (= ":" nx))))))

(defn- classify-json
  [chunks idx s]
  (cond
    (str/starts-with? s "\"") (if (next-colon? chunks idx) :key :string)
    (#{"true" "false" "null"} s) :boolean
    (contains? #{"{" "}" "[" "]"} s) :bracket
    (contains? #{":" ","} s) :punctuation
    (str/blank? s) :whitespace
    (re-matches num-re s) :number
    :else :plain))

(defmulti tokenize-format
  "Tokenizes source text losslessly by normalized format keyword."
  (fn [fmt _src]
    (normalize-format fmt)))

(defmethod tokenize-format :edn
  [_ src]
  (let [text (or src "")]
    (if (empty? text)
      []
      (mapv (fn [chunk] {:tok/type (classify-edn chunk) :tok/text chunk})
            (re-seq edn-re text)))))

(defmethod tokenize-format :json
  [_ src]
  (let [text (or src "")]
    (if (empty? text)
      []
      (let [chunks (vec (re-seq json-re text))]
        (vec (map-indexed
              (fn [i chunk]
                {:tok/type (classify-json chunks i chunk) :tok/text chunk})
              chunks))))))

(defmethod tokenize-format :default
  [_ src]
  (let [text (or src "")]
    (if (empty? text) [] [{:tok/type :plain :tok/text text}])))

(defn tokenize
  "Returns lossless token vector for format and source string."
  [fmt src]
  (tokenize-format fmt src))

(defn line-count
  "Returns total line count (>= 1) for a source string."
  [src]
  (max 1 (count (str/split (or src "") #"\n" -1))))

(defn valid-tokens?
  "Validates a token sequence against Tokens."
  [tokens]
  (m/validate Tokens tokens))
