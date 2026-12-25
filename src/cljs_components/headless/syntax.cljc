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
        "(?:##?(?:Inf|-Inf|NaN))|"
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

(def ^:private tex-re
  (re-pattern
   (str "(?:%[^\\n]*)|(?:\\\\[A-Za-z@]+)|"
        "(?:\"(?:\\\\.|[^\"\\\\])*\")|[\\{\\}\\[\\]]|\\s+|[\\s\\S]")))

(def ^:private html-re
  (re-pattern
   (str "(?:<!--[\\s\\S]*?-->)|"
        "(?:<\\/?[A-Za-z][A-Za-z0-9:-]*)|"
        "(?:\\/?>)|"
        "(?:\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')|"
        "(?:[A-Za-z_:][A-Za-z0-9_.:-]*(?=\\s*=))|"
        "[\\{\\}\\[\\];:=]|\\s+|[\\s\\S]")))

(def ^:private md-re
  (re-pattern
   (str "(?:^#{1,6}[^\\n]*)|"
        "(?:`[^`\\n]+`)|"
        "(?:\\[[^\\]]+\\]\\([^)]+\\))|"
        "(?:\\*\\*[^*\\n]+\\*\\*)|"
        "\\s+|[\\s\\S]")))

(def ^:private kv-re
  (re-pattern
   (str "(?:[#%][^\\n]*)|"
        "(?:@[A-Za-z]+)|"
        "(?:\"(?:\\\\.|[^\"\\\\])*\")|"
        "(?:[A-Za-z0-9_./-]+(?=\\s*[:=]))|"
        "\\b(?:true|false|null)\\b|"
        "[+-]?\\d+(?:\\.\\d+)?|"
        "[\\{\\}\\[\\]:=,]|\\s+|[\\s\\S]")))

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
(defmethod normalize-format :csl-json [_] :json)

(defmethod normalize-format :latex [_] :latex)
(defmethod normalize-format :tex [_] :latex)

(defmethod normalize-format :html [_] :html)
(defmethod normalize-format :htm [_] :html)

(defmethod normalize-format :markdown [_] :markdown)
(defmethod normalize-format :md [_] :markdown)

(defmethod normalize-format :yaml [_] :yaml)
(defmethod normalize-format :yml [_] :yaml)
(defmethod normalize-format :text-kv [_] :yaml)
(defmethod normalize-format :bibtex [_] :yaml)
(defmethod normalize-format :bib [_] :yaml)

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

(defn- classify-tex
  [s]
  (cond
    (str/starts-with? s "%") :comment
    (str/starts-with? s "\\") :keyword
    (str/starts-with? s "\"") :string
    (contains? #{"{" "}" "[" "]"} s) :bracket
    (str/blank? s) :whitespace
    :else :plain))

(defn- classify-html
  [s]
  (cond
    (str/starts-with? s "<!--") :comment
    (or (str/starts-with? s "<") (#{">" "/>"} s)) :tag
    (or (str/starts-with? s "\"") (str/starts-with? s "'")) :string
    (contains? #{"{" "}" "[" "]"} s) :bracket
    (contains? #{";" ":" "="} s) :punctuation
    (str/blank? s) :whitespace
    (re-matches #"[A-Za-z_:][A-Za-z0-9_.:-]*" s) :key
    :else :plain))

(defn- classify-md
  [s]
  (cond
    (str/starts-with? s "#") :keyword
    (str/starts-with? s "`") :string
    (str/starts-with? s "[") :tag
    (str/starts-with? s "**") :special
    (str/blank? s) :whitespace
    :else :plain))

(defn- classify-kv
  [s]
  (cond
    (or (str/starts-with? s "#") (str/starts-with? s "%")) :comment
    (str/starts-with? s "@") :keyword
    (str/starts-with? s "\"") :string
    (#{"true" "false" "null"} s) :boolean
    (contains? #{"{" "}" "[" "]"} s) :bracket
    (contains? #{":" "=" ","} s) :punctuation
    (str/blank? s) :whitespace
    (re-matches num-re s) :number
    (re-matches #"[A-Za-z0-9_./-]+" s) :key
    :else :plain))

(defn- tokenize-src
  [re classify-fn src]
  (let [text (or src "")]
    (if (empty? text)
      []
      (mapv (fn [chunk] {:tok/type (classify-fn chunk) :tok/text chunk})
            (re-seq re text)))))

(defmulti tokenize-format
  "Tokenizes source text losslessly by normalized format keyword."
  (fn [fmt _src]
    (normalize-format fmt)))

(defmethod tokenize-format :edn
  [_ src]
  (tokenize-src edn-re classify-edn src))

(defmethod tokenize-format :json
  [_ src]
  (let [text (or src "")]
    (if (empty? text)
      []
      (let [chunks (vec (re-seq json-re text))]
        (into []
              (map-indexed
               (fn [i chunk]
                 {:tok/type (classify-json chunks i chunk) :tok/text chunk}))
              chunks)))))

(defmethod tokenize-format :latex
  [_ src]
  (tokenize-src tex-re classify-tex src))

(defmethod tokenize-format :html
  [_ src]
  (tokenize-src html-re classify-html src))

(defmethod tokenize-format :markdown
  [_ src]
  (tokenize-src md-re classify-md src))

(defmethod tokenize-format :yaml
  [_ src]
  (tokenize-src kv-re classify-kv src))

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
