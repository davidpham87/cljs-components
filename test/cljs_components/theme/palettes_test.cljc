(ns cljs-components.theme.palettes-test
  "Unit and property-based tests for theme palettes and CSS var derivation."
  (:require [cljs-components.theme.palettes :as palettes]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private required-css-vars
  ["--cc-bg-page" "--cc-surface" "--cc-surface-high"
   "--cc-text-primary" "--cc-text-secondary" "--cc-primary"
   "--cc-on-primary" "--cc-border" "--cc-border-subtle"
   "--cc-danger" "--cc-focus-ring" "--md-surface"
   "--md-primary" "--syntax-keyword"])

(deftest presets-validate-against-schema-test
  (testing "all 12 built-in presets satisfy PaletteMap"
    (is (= 12 (count palettes/theme-presets)))
    (doseq [[k pal] palettes/theme-presets]
      (is (palettes/valid-palette? pal)
          (str "Invalid palette: " k)))))

(deftest catalog-and-system-resolution-test
  (testing "catalog includes :system and all presets"
    (is (= 13 (count palettes/theme-catalog)))
    (is (palettes/valid-theme-key? :system))
    (is (= :dark (palettes/resolve-theme-key :system true)))
    (is (= :light (palettes/resolve-theme-key :system false)))
    (is (= "light dark" (palettes/color-scheme-value :system)))
    (is (= "dark" (palettes/color-scheme-value :dark)))
    (is (= "light" (palettes/color-scheme-value :light)))))

(defspec resolve-theme-key-idempotent 50
  (let [keys-gen (gen/one-of [(gen/elements (conj (keys palettes/theme-presets)
                                                  :system))
                              gen/keyword])]
    (prop/for-all [k keys-gen
                   dark? gen/boolean]
      (let [once (palettes/resolve-theme-key k dark?)
            twice (palettes/resolve-theme-key once dark?)]
        (and (= once twice)
             (contains? palettes/theme-presets once))))))

(defspec derive-cc-vars-emits-required-tokens 50
  (prop/for-all [k (gen/elements (keys palettes/theme-presets))]
    (let [vars (palettes/derive-cc-vars (get palettes/theme-presets k))]
      (every? (fn [vname]
                (let [v (get vars vname)]
                  (and (string? v) (not (str/blank? v)))))
              required-css-vars))))
