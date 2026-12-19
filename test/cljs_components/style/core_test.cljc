(ns cljs-components.style.core-test
  "Unit and property-based tests for open style-as-data skin resolution."
  (:require [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private built-in-skins [:unstyled :semantic-css :tailwind-md3])
(def ^:private wave0-components [:surface :swatch])

(deftest join-classes-normalizes-test
  (testing "drops blanks/nils and trims outer spaces"
    (is (= "a b c" (style/join-classes " a " nil "" "   " "b" "c ")))))

(deftest merge-slots-modes-test
  (testing ":merge appends while :replace overwrites"
    (let [base {:root "base-r" :title "base-t"}
          ov {:root "extra-r" :body "new-b"}]
      (is (= {:root "base-r extra-r" :title "base-t" :body "new-b"}
             (style/merge-slots base ov :merge)))
      (is (= {:root "extra-r" :title "base-t" :body "new-b"}
             (style/merge-slots base ov :replace))))))

(deftest built-in-skins-valid-test
  (testing "all built-in skins resolve valid slot maps"
    (doseq [skin built-in-skins
            comp-id wave0-components]
      (let [slots (style/resolve-slots {:skin skin} comp-id {})]
        (is (style/valid-slot-map? slots))
        (is (contains? slots :root))))))

(deftest unknown-skin-open-fallback-test
  (testing "unknown skins fall back openly to empty map plus overrides"
    (is (= {:root "custom"}
           (style/resolve-slots {:skin :future-skin :class "custom"}
                                :surface {})))))

(defspec slot-attrs-always-includes-data-slot 50
  (prop/for-all [skin (gen/elements (conj built-in-skins :unknown))
                 comp-id (gen/elements wave0-components)
                 slot-kw (gen/elements [:root :title :body :chip :label])]
    (let [slots (style/resolve-slots {:skin skin} comp-id {})
          attrs (style/slot-attrs slots slot-kw {:data-state "idle"})]
      (and (= (name slot-kw) (:data-slot attrs))
           (= "idle" (:data-state attrs))
           (or (not (contains? attrs :class))
               (not (str/blank? (:class attrs))))))))
