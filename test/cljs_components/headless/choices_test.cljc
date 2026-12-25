(ns cljs-components.headless.choices-test
  "Unit and property-based tests for canonical choice data, adapters,
  and uniform DB state extraction."
  (:require [cljs-components.headless.choices :as ch]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private nav-tree
  [{:id :home :label "Home" :icon :home-ico}
   {:id :docs :label "Docs" :icon :folder-ico :badge "New"
    :children [{:id :guide :label "Guide"
                :children [{:id :start :label "Quickstart"}]}
               {:id :api :label "API" :disabled? true}]}])

(deftest normalize-choice-and-lookup-test
  (testing "accepts primitives, plain maps, aliases, and preserves open keys"
    (let [norm (ch/normalize-choices [:light {:value :dark :meta 42}
                                      {:nav/id :sys :nav/label "System"}])]
      (is (= [{:id :light :label "light"}
              {:id :dark :value :dark :label "dark" :meta 42}
              {:id :sys :nav/id :sys :nav/label "System" :label "System"}]
             norm))
      (is (ch/valid-choices? norm))
      (is (= :start (:id (ch/find-choice nav-tree :start))))
      (is (nil? (ch/find-choice nav-tree :missing)))
      (is (= [:docs :guide] (ch/choice-path nav-tree :start)))
      (is (= [] (ch/choice-path nav-tree :home))))))

(deftest flatten-choices-modes-test
  (testing "flatten-choices full vs expanded-set gated"
    (let [all (ch/flatten-choices nav-tree)
          collapsed (ch/flatten-choices nav-tree #{})
          one-open (ch/flatten-choices nav-tree #{:docs})]
      (is (= [:home :docs :guide :start :api] (mapv :id all)))
      (is (= [0 0 1 2 1] (mapv :depth all)))
      (is (= "Guide" (:parent-label (nth all 3))))
      (is (= [:home :docs] (mapv :id collapsed)))
      (is (= [:home :docs :guide :api] (mapv :id one-open))))))

(deftest adapt-choices-hierarchical-vs-flat-test
  (testing "navigation and tree-view keep recursion; select & cmd flatten"
    (let [nav (ch/adapt-choices :navigation nav-tree)
          tree (ch/adapt-choices :tree-view nav-tree)
          sel (ch/adapt-choices :select nav-tree)
          cmd (ch/adapt-choices :command-palette nav-tree)]
      (is (= :docs (:nav/id (second nav))))
      (is (= :guide (-> nav second :nav/children first :nav/id)))
      (is (= :start (-> tree second :node/children first :node/children
                        first :node/id)))
      (is (= 5 (count sel)))
      (is (= "Docs / Guide" (:option/label (nth sel 2))))
      (is (true? (:option/disabled? (nth sel 4))))
      (is (= "Guide" (:item/group (nth cmd 3)))))))

(deftest adapt-choices-widget-kinds-test
  (testing "tabs, accordion, breadcrumb, stepper, menu, toolbar adapt cleanly"
    (let [c [{:id :a :label "Alpha" :content "Body" :href "/a"
              :shortcut "Ctrl+A" :pressed? true :error? true}]
          tab (first (ch/adapt-choices :tabs c))
          acc (first (ch/adapt-choices :accordion c))
          bc (first (ch/adapt-choices :breadcrumb c))
          stp (first (ch/adapt-choices :stepper c))
          mnu (first (ch/adapt-choices :menu c))
          tb (first (ch/adapt-choices :toolbar c))]
      (is (= [:a "Alpha" "Body"] [(:tab/id tab) (:tab/label tab)
                                  (:tab/content tab)]))
      (is (= [:a "Alpha" "Body"] [(:item/id acc) (:item/title acc)
                                  (:item/content acc)]))
      (is (= ["/a"] [(:item/href bc)]))
      (is (= [:a true] [(:step/id stp) (:step/error? stp)]))
      (is (= ["Ctrl+A"] [(:item/shortcut mnu)]))
      (is (= [true] [(:item/pressed? tb)])))))

(deftest lookup-state-value-and-batch-test
  (testing "single-key lookup, disambiguation, expanded, and batch values"
    (let [db {:cljs-components/state
              {:navigation {:nav-main {:nav/active-id :guide
                                       :nav/expanded #{:docs}}}
               :select {:theme {:select/value :dark}}
               :checkbox-group {:tags {:checkbox-group/values [:a :b]}}
               :tree-view {:files {:tree/selected #{:src}
                                   :tree/expanded #{:root}}}
               :stepper {:wiz {:stepper/current-idx 2}}
               :switch {:dark? {:switch/checked? true}}}}]
      (is (= :guide (ch/lookup-value db :nav-main)))
      (is (= :guide (ch/lookup-value db :top-bar :nav-main)))
      (is (= #{:docs} (ch/lookup-expanded db :nav-main)))
      (is (= #{:root} (ch/lookup-expanded db :tree-view :files)))
      (is (= {:nav-main :guide :theme :dark :tags [:a :b] :wiz 2 :dark? true}
             (ch/lookup-values db [:nav-main :theme :tags
                                   [:stepper :wiz] :dark?]))))))

(deftest open-extension-id-dom-str-test
  (testing "id->dom-str avoids namespace collisions and adapt-choice is open"
    (is (= "app-nav" (ch/id->dom-str :app/nav)))
    (is (= "nav" (ch/id->dom-str :nav)))
    (is (= "42" (ch/id->dom-str 42)))
    (is (nil? (ch/id->dom-str nil)))))

(defspec normalize-always-valid-choice-prop 50
  (prop/for-all [entries (gen/vector
                          (gen/one-of [gen/keyword
                                       gen/string-alphanumeric
                                       (gen/hash-map
                                        :id gen/keyword
                                        :label gen/string-alphanumeric)]))]
    (let [norm (ch/normalize-choices entries)]
      (and (= (count entries) (count norm))
           (ch/valid-choices? norm)
           (every? #(and (contains? % :id) (string? (:label %))) norm)))))

(defspec flatten-expanded-subset-of-full-prop 50
  (prop/for-all [exp (gen/set (gen/elements [:home :docs :guide :start :api]))]
    (let [full-ids (set (map :id (ch/flatten-choices nav-tree)))
          exp-ids (map :id (ch/flatten-choices nav-tree exp))]
      (and (every? #(contains? full-ids %) exp-ids)
           (<= (count exp-ids) (count full-ids))))))
