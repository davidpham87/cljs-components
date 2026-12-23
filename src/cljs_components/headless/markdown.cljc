(ns cljs-components.headless.markdown
  "Pure .cljc safe Markdown AST parser (zero dangerouslySetInnerHTML)."
  (:require [clojure.string :as str]))

(def ^:private safe-prefixes
  ["http://" "https://" "mailto:" "/" "#"])

(defn safe-href
  "Allows only http/https/mailto/relative-root/hash URLs; else nil."
  [url]
  (let [raw (str/trim (str (or url "")))
        stripped (str/replace raw #"[\u0000-\u0020\u007f]+" "")
        lc (str/lower-case stripped)]
    (when (and (not (str/blank? raw))
               (not (str/starts-with? lc "//"))
               (some #(str/starts-with? lc %) safe-prefixes))
      raw)))

(defn- match-inline-token
  [s]
  (or
   (when-let [[m code] (re-find #"^`([^`]+)`" s)]
     {:len (count m) :node {:type :code :text code}})
   (when-let [[m lbl url] (re-find #"^\[([^\]]+)\]\(([^)\s]+)\)" s)]
     {:len (count m) :node {:type :link :label lbl :href (safe-href url)}})
   (when-let [[m txt] (re-find #"^\*\*([^*]+)\*\*" s)]
     {:len (count m) :node {:type :strong :text txt}})
   (when-let [[m txt] (re-find #"^\*([^*]+)\*" s)]
     {:len (count m) :node {:type :em :text txt}})))

(defn- append-text
  [nodes ch]
  (if (string? (peek nodes))
    (conj (pop nodes) (str (peek nodes) ch))
    (conj nodes (str ch))))

(defn parse-inline
  "Parses inline code, bold, italic, and safe links into AST nodes."
  [text]
  (let [s (str (or text ""))
        n (count s)]
    (loop [i 0 acc []]
      (if (>= i n)
        acc
        (let [tail (subs s i)]
          (if-let [{:keys [len node]} (match-inline-token tail)]
            (recur (+ i len) (conj acc node))
            (recur (inc i) (append-text acc (subs s i (inc i))))))))))

(defn- split-table-row
  [line]
  (let [trimmed (-> (str/trim line)
                    (str/replace #"^\|" "")
                    (str/replace #"\|$" ""))]
    (mapv #(parse-inline (str/trim %)) (str/split trimmed #"\|"))))

(defn- table-sep-line?
  [line]
  (boolean (re-matches #"^\s*\|?(?:\s*:?-+:?\s*\|)+\s*:?-+:?\s*\|?\s*$" line)))

(defn- heading-node
  [line]
  (when-let [[_ hashes txt] (re-matches #"^(#{1,6})\s+(.*)$" line)]
    {:type :heading :level (count hashes) :children (parse-inline txt)}))

(defn- hr-line?
  [line]
  (boolean (re-matches #"^\s*(?:-{3,}|\*{3,}|_{3,})\s*$" line)))

(defn- fence-lang
  [line]
  (when-let [[_ lang] (re-matches #"^\s*```([a-zA-Z0-9_-]*)\s*$" line)]
    (str/lower-case lang)))

(defn- take-code-block
  [lines idx]
  (let [lang (fence-lang (nth lines idx))
        n (count lines)]
    (loop [j (inc idx) body []]
      (cond
        (>= j n)
        {:next-idx j :node {:type :code-block :lang lang
                            :code (str/join "\n" body)}}
        (re-matches #"^\s*```\s*$" (nth lines j))
        {:next-idx (inc j) :node {:type :code-block :lang lang
                                  :code (str/join "\n" body)}}
        :else (recur (inc j) (conj body (nth lines j)))))))

(defn- take-list
  [lines idx re list-type]
  (let [n (count lines)]
    (loop [j idx items []]
      (if (< j n)
        (if-let [[_ txt] (re-matches re (nth lines j))]
          (recur (inc j) (conj items (parse-inline txt)))
          {:next-idx j :node {:type list-type :items items}})
        {:next-idx j :node {:type list-type :items items}}))))

(defn- take-blockquote
  [lines idx]
  (let [n (count lines)]
    (loop [j idx body []]
      (if (< j n)
        (if-let [[_ txt] (re-matches #"^\s*>\s?(.*)$" (nth lines j))]
          (recur (inc j) (conj body txt))
          {:next-idx j :node {:type :blockquote
                              :children (parse-inline (str/join " " body))}})
        {:next-idx j :node {:type :blockquote
                            :children (parse-inline (str/join " " body))}}))))

(defn- take-table
  [lines idx]
  (let [n (count lines)
        hdr (split-table-row (nth lines idx))]
    (loop [j (+ idx 2) rows []]
      (if (and (< j n) (str/includes? (nth lines j) "|")
               (not (str/blank? (nth lines j))))
        (recur (inc j) (conj rows (split-table-row (nth lines j))))
        {:next-idx j :node {:type :table :header hdr :rows rows}}))))

(defn- block-boundary?
  [lines j]
  (let [ln (nth lines j)]
    (or (str/blank? ln) (some? (fence-lang ln)) (some? (heading-node ln))
        (hr-line? ln) (boolean (re-matches #"^\s*>\s?.*$" ln))
        (boolean (re-matches #"^\s*[-*]\s+.*$" ln))
        (boolean (re-matches #"^\s*\d+\.\s+.*$" ln)))))

(defn- take-paragraph
  [lines idx]
  (let [n (count lines)]
    (loop [j idx parts []]
      (if (and (< j n) (or (= j idx) (not (block-boundary? lines j))))
        (recur (inc j) (conj parts (str/trim (nth lines j))))
        {:next-idx j :node {:type :paragraph
                            :children (parse-inline (str/join " " parts))}}))))

(defn- parse-step
  [lines idx]
  (let [ln (nth lines idx)
        next-ln (when (< (inc idx) (count lines)) (nth lines (inc idx)))]
    (cond
      (str/blank? ln) {:next-idx (inc idx)}
      (some? (fence-lang ln)) (take-code-block lines idx)
      (heading-node ln) {:next-idx (inc idx) :node (heading-node ln)}
      (hr-line? ln) {:next-idx (inc idx) :node {:type :hr}}
      (re-matches #"^\s*>\s?.*$" ln) (take-blockquote lines idx)
      (re-matches #"^\s*[-*]\s+.*$" ln)
      (take-list lines idx #"^\s*[-*]\s+(.*)$" :ul)
      (re-matches #"^\s*\d+\.\s+.*$" ln)
      (take-list lines idx #"^\s*\d+\.\s+(.*)$" :ol)
      (and (str/includes? ln "|") next-ln (table-sep-line? next-ln))
      (take-table lines idx)
      :else (take-paragraph lines idx))))

(defn parse-blocks
  "Parses Markdown text into a vector of safe block AST maps."
  [text]
  (let [raw (str (or text ""))
        lines (if (= "" raw) [] (str/split raw #"\r?\n" -1))
        n (count lines)]
    (loop [i 0 out []]
      (if (>= i n)
        out
        (let [{:keys [next-idx node]} (parse-step lines i)]
          (recur (max (inc i) next-idx)
                 (if node (conj out node) out)))))))
