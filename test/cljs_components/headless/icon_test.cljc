(ns cljs-components.headless.icon-test
  "Unit and property-based tests for pure SVG icon attribute builders."
  (:require [cljs-components.headless.icon :as icon]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(deftest icon-decorative-defaults-test
  (testing "decorative icons omit role and set aria-hidden=true"
    (let [attrs (icon/build-svg-attrs nil)]
      (is (= "0 0 24 24" (:view-box attrs)))
      (is (= 16 (:width attrs)))
      (is (= 16 (:height attrs)))
      (is (= "none" (:fill attrs)))
      (is (= "currentColor" (:stroke attrs)))
      (is (= 2 (:stroke-width attrs)))
      (is (= "icon" (:data-slot attrs)))
      (is (= "true" (:aria-hidden attrs)))
      (is (not (contains? attrs :role)))
      (is (not (contains? attrs :aria-label))))))

(deftest icon-labeled-and-passthrough-test
  (testing "aria-label or title sets role=img; passthrough keys survive"
    (let [attrs (icon/build-svg-attrs {:size 24
                                       :stroke-width 1.5
                                       :aria-label "Search"
                                       :data-testid "mag"
                                       :aria-live "polite"
                                       :id "ico-1"
                                       :style {:color "red"}
                                       :extra-ignored true})]
      (is (= 24 (:width attrs)))
      (is (= 1.5 (:stroke-width attrs)))
      (is (= "img" (:role attrs)))
      (is (= "Search" (:aria-label attrs)))
      (is (not (contains? attrs :aria-hidden)))
      (is (= "mag" (:data-testid attrs)))
      (is (= "polite" (:aria-live attrs)))
      (is (= "ico-1" (:id attrs)))
      (is (not (contains? attrs :extra-ignored))))))

(deftest icon-title-fallback-and-open-schema-test
  (testing "title acts as label fallback and IconProps allows open keys"
    (let [attrs (icon/build-svg-attrs {:title "Close"})]
      (is (= "img" (:role attrs)))
      (is (= "Close" (:aria-label attrs)))
      (is (icon/valid-props? {}))
      (is (icon/valid-props? {:size 20 :custom/meta true}))
      (is (icon/valid-props? {:size "1.25rem" :stroke-width "1.5"}))
      (is (not (icon/valid-props? {:size 0}))))))

(defspec icon-a11y-exclusivity-prop 50
  (prop/for-all [size (gen/choose 1 128)
                 label (gen/one-of [(gen/return nil) gen/string-alphanumeric])]
    (let [props (cond-> {:size size} label (assoc :aria-label label))
          attrs (icon/build-svg-attrs props)
          has-label? (boolean label)]
      (and (icon/valid-props? props)
           (= size (:width attrs) (:height attrs))
           (if has-label?
             (and (= "img" (:role attrs))
                  (= label (:aria-label attrs))
                  (not (contains? attrs :aria-hidden)))
             (and (= "true" (:aria-hidden attrs))
                  (not (contains? attrs :role))))))))
