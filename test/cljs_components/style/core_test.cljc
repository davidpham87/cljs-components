(ns cljs-components.style.core-test
  "Unit and property-based tests for open style-as-data skin resolution."
  (:require [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [clojure.set :as cset]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private built-in-skins [:unstyled :semantic-css :tailwind-md3])
(def ^:private foundation-components [:surface :swatch :icon])

(def ^:private utility-components
  #{:icon-button :copy-button :spinner :skeleton :empty-state
    :divider :skip-link :disclosure :theme-switcher})

(def ^:private forms-overlays-components
  #{:checkbox :checkbox-group :radio-group :switch :pagination :file-upload
    :popover :dropdown-menu :tooltip :toast-viewport :toast-item :combobox})

(def ^:private widgets-components
  #{:accordion :breadcrumb :avatar :slider :tag-input :toggle-group
    :inline-edit :command-palette :date-picker :tree-view :stepper :sheet})

(def ^:private data-ux-components
  #{:virtual-list :diff-viewer :markdown-view :stat-kpi :chart-shell
    :context-menu :toolbar :scroll-area :form-controller})

(def ^:private required-slot-additions
  {:controls #{:helper}
   :alert #{:dismiss}
   :table #{:root :sort-icon :empty}
   :kv-list #{:empty}
   :tabs #{:tab-wrap :close-btn :add-btn}
   :nav-tabs #{:label :badge}
   :sidebar #{:icon}
   :top-bar #{:icon :label :badge}
   :nav-drawer #{:icon :label :badge :item :toggle :group}
   :split-view #{:handle}})

(defn- registered-components
  [skin]
  (set (keep (fn [k] (when (and (vector? k) (= skin (first k))) (second k)))
             (keys (methods style/resolve-skin)))))

(def ^:private all-components
  (sort (reduce cset/union (map registered-components built-in-skins))))

(def ^:private gen-skin-state
  (gen/hash-map
   :variant (gen/elements [nil :default :primary :danger :tonal :info
                           :solid :outline :soft :circle :rect :line])
   :size (gen/elements [nil :xs :sm :md :lg])
   :tone (gen/elements [nil :default :info :success :warning :danger])
   :status (gen/elements [nil :idle :copied :error])
   :orientation (gen/elements [nil :horizontal :vertical])
   :toast/tone (gen/elements [nil :info :success :warning :danger])
   :avatar/size (gen/elements [nil :xs :sm :md :lg])
   :avatar/shape (gen/elements [nil :circle :square])
   :avatar/status (gen/elements [nil :online :offline :busy :away])
   :overlay/stage-mode (gen/elements [nil :normal :theater :fullscreen])
   :compact? gen/boolean
   :disabled? gen/boolean
   :show-label? gen/boolean
   :indeterminate? gen/boolean
   :input/valid? gen/boolean
   :select/valid? gen/boolean))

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
            comp-id foundation-components]
      (let [slots (style/resolve-slots {:skin skin} comp-id {})]
        (is (style/valid-slot-map? slots))
        (is (or (contains? slots :root) (contains? slots comp-id)))))))

(deftest unknown-skin-open-fallback-test
  (testing "unknown skins fall back openly to empty map plus overrides"
    (is (= {:root "custom"}
           (style/resolve-slots {:skin :future-skin :class "custom"}
                                :surface {})))))

(deftest required-new-components-registered-test
  (testing "all utility, form, overlay, widget, and data exist in all 3 skins"
    (let [expected (cset/union utility-components forms-overlays-components
                               widgets-components data-ux-components)]
      (doseq [skin built-in-skins]
        (is (cset/subset? expected (registered-components skin))
            (str "Missing components in " skin))))))

(deftest three-skin-exact-parity-test
  (testing "exact 1:1 74-component and slot-key parity across all 3 skins"
    (let [[u s t] (map registered-components built-in-skins)]
      (is (= 74 (count t)) "expected 74 total components")
      (is (= t s) "semantic-css vs tailwind-md3 components")
      (is (= t u) "unstyled vs tailwind-md3 components"))
    (doseq [comp-id all-components]
      (let [resolved (zipmap built-in-skins
                             (map #(style/resolve-skin % comp-id {})
                                  built-in-skins))
            keysets (into {} (map (fn [[k v]] [k (set (keys v))]) resolved))]
        (doseq [[skin smap] resolved]
          (is (style/valid-slot-map? smap) (str skin " " comp-id)))
        (is (= (:tailwind-md3 keysets) (:semantic-css keysets))
            (str "slot mismatch tailwind vs semantic on " comp-id))
        (is (= (:tailwind-md3 keysets) (:unstyled keysets))
            (str "slot mismatch tailwind vs unstyled on " comp-id))))))

(deftest required-existing-slots-test
  (testing "Required slot additions exist in all 3 skins"
    (doseq [skin built-in-skins
            [comp-id req-slots] required-slot-additions]
      (let [actual (set (keys (style/resolve-skin skin comp-id {})))]
        (is (cset/subset? req-slots actual)
            (str skin " " comp-id " missing "
                 (cset/difference req-slots actual)))))))

(deftest spinner-show-label-test
  (testing "spinner :label toggles screen-reader hiding by :show-label?"
    (let [tw-hide (:label (style/resolve-skin :tailwind-md3 :spinner
                                              {:show-label? false}))
          tw-show (:label (style/resolve-skin :tailwind-md3 :spinner
                                              {:show-label? true}))
          sm-hide (:label (style/resolve-skin :semantic-css :spinner
                                              {:show-label? false}))
          sm-show (:label (style/resolve-skin :semantic-css :spinner
                                              {:show-label? true}))]
      (is (= "sr-only" tw-hide))
      (is (not= "sr-only" tw-show))
      (is (= "cc-sr-only" sm-hide))
      (is (not= "cc-sr-only" sm-show)))))

(defspec state-driven-skin-parity-prop 100
  (prop/for-all [comp-id (gen/elements all-components)
                 st gen-skin-state]
    (let [res (map #(style/resolve-skin % comp-id st) built-in-skins)
          ksets (map (comp set keys) res)]
      (and (every? style/valid-slot-map? res)
           (apply = ksets)))))

(defspec slot-attrs-always-includes-data-slot 100
  (prop/for-all [skin (gen/elements (conj built-in-skins :unknown))
                 comp-id (gen/elements all-components)
                 st gen-skin-state]
    (let [slots (style/resolve-slots {:skin skin} comp-id st)
          slot-kw (or (first (keys slots)) :root)
          attrs (style/slot-attrs slots slot-kw {:data-state "idle"})]
      (and (= (name slot-kw) (:data-slot attrs))
           (= "idle" (:data-state attrs))
           (or (not (contains? attrs :class))
               (not (str/blank? (:class attrs))))))))

(deftest resolve-slots-custom-root-slot-test
  (testing "4-arg resolve-slots merges :class onto non-:root container slot"
    (let [props {:skin :semantic-css :class "extra-cls"}
          res (style/resolve-slots props :dialog {} :dialog)
          def-res (style/resolve-slots props :dialog {})]
      (is (= "cc-dialog extra-cls" (:dialog res)))
      (is (not (contains? res :root)))
      (is (= "extra-cls" (:root def-res)))
      (is (= {:page "p-cls"}
             (style/merge-root-class {} :page "p-cls"))))))
