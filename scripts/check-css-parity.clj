#!/usr/bin/env bb
(ns check-css-parity
  "Verifies every cc-* class emitted by semantic_css*.cljc is defined in CSS."
  (:require [babashka.fs :as fs]
            [clojure.set :as cset]
            [clojure.string :as str]))

(defn- files-with-ext
  [dir ext]
  (->> (fs/glob dir (str "*." ext))
       (filter fs/regular-file?)
       (map str)
       sort))

(defn- used-cc-classes
  []
  (->> (files-with-ext "src/cljs_components/style" "cljc")
       (filter #(str/includes? % "semantic_css"))
       (mapcat #(re-seq #"(?<![a-zA-Z0-9_-])cc-[a-z0-9-]+" (slurp %)))
       set))

(defn- strip-css-comments
  [s]
  (str/replace s #"(?s)/\*.*?\*/" ""))

(defn- defined-cc-classes
  []
  (->> (files-with-ext "resources/cljs_components" "css")
       (mapcat #(re-seq #"\.(cc-[a-z0-9-]+)" (strip-css-comments (slurp %))))
       (map second)
       set))

(let [used (used-cc-classes)
      defined (defined-cc-classes)
      missing (sort (cset/difference used defined))]
  (if (seq missing)
    (do
      (binding [*out* *err*]
        (println "Missing semantic CSS definitions:" (pr-str missing)))
      (System/exit 1))
    (println (str "CSS parity OK: " (count used) " classes defined."))))
