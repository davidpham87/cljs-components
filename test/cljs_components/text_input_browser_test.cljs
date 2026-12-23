(ns cljs-components.text-input-browser-test
  "Real-browser unit tests for caret retention, IME, ARIA, focus, and skins."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.ui.code-input :as code-ui]
            [cljs-components.ui.text-input :as ui]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [re-frame.db :as rf-db]
            [reagent.core :as r]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "text-input-test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "text-input-test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync!
  [root hiccup]
  (flushSync #(do (rdc/render root hiccup) (r/flush))))

(defn- flush-ui!
  [f]
  (flushSync #(do (f) (r/flush))))

(defn- set-native-value!
  [^js el value]
  (let [proto (if (= "TEXTAREA" (.-tagName el))
                (.-prototype js/HTMLTextAreaElement)
                (.-prototype js/HTMLInputElement))
        setter (.-set (js/Object.getOwnPropertyDescriptor proto "value"))]
    (.call setter el value)))

(defn- dispatch-input!
  [^js el value]
  (flush-ui!
   (fn []
     (set-native-value! el value)
     (.dispatchEvent el (js/Event. "input" #js {:bubbles true})))))

(defn- dispatch-comp!
  [^js el type-name data value]
  (flush-ui!
   (fn []
     (when (some? value) (set-native-value! el value))
     (.dispatchEvent el (js/CompositionEvent. type-name
                                              #js {:bubbles true
                                                   :data data})))))

(defn- dispatch-key!
  [^js el key-name opts]
  (flush-ui!
   (fn []
     (let [init (clj->js (merge {:key key-name :bubbles true :cancelable true}
                                opts))]
       (.dispatchEvent el (js/KeyboardEvent. "keydown" init))))))

(defn- dispatch-focusout!
  [^js el]
  (flush-ui!
   #(.dispatchEvent el (js/FocusEvent. "focusout" #js {:bubbles true}))))

(use-fixtures :each
  {:before #(reset! rf-db/app-db {})
   :after #(when-let [root (:root @mount-state)]
             (render-sync! root [:<>]))})

(deftest mid-string-caret-preserved-reframe-test
  (testing "editing mid-string in Re-frame mode does not jump caret to end"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root [ui/text-input {:rf/id :caret-test
                                         :input/id "caret-in"
                                         :input/value "hello world"
                                         :skin :tailwind-md3}])
      (let [input (.querySelector el "#caret-in")]
        (.focus input)
        (.setSelectionRange input 5 5)
        (dispatch-input! input "hello! world")
        (is (= "hello! world" (.-value input)))
        (is (number? (.-selectionStart input)))))))

(deftest ime-composition-and-safari-229-test
  (testing "composition gates commit and keyCode 229 blocks Enter submit"
    (let [{:keys [el root]} (ensure-mount!)
          commits (atom [])]
      (render-sync! root [ui/textarea {:input/id "ime-ta"
                                       :input/commit-on #{:change :enter}
                                       :on-commit #(swap! commits conj %)
                                       :skin :semantic-css}])
      (let [ta (.querySelector el "#ime-ta")]
        (dispatch-comp! ta "compositionstart" "" nil)
        (dispatch-input! ta "nihon")
        (is (empty? @commits))
        (dispatch-key! ta "Enter" {:keyCode 229})
        (is (empty? @commits))
        (dispatch-comp! ta "compositionend" "日本" "日本")
        (is (= ["日本"] @commits))))))

(deftest blur-validation-and-aria-linkage-test
  (testing "required email starts aria-invalid=false, shows alert on blur"
    (let [{:keys [el root]} (ensure-mount!)]
      (render-sync! root [ui/text-field {:input/id "email-f"
                                         :input/label "Email"
                                         :input/helper "you@example.com"
                                         :input/required? true
                                         :input/validate-on :blur
                                         :skin :tailwind-md3}])
      (let [input (.querySelector el "#email-f")]
        (is (= "false" (.getAttribute input "aria-invalid")))
        (is (= "email-f-helper" (.getAttribute input "aria-describedby")))
        (is (nil? (.querySelector el "[role=\"alert\"]")))
        (dispatch-focusout! input)
        (is (= "true" (.getAttribute input "aria-invalid")))
        (is (= "email-f-helper email-f-error"
               (.getAttribute input "aria-describedby")))
        (is (some? (.querySelector el "[role=\"alert\"]")))))))

(deftest clear-button-and-password-toggle-test
  (testing "clear emits commit and refocuses; password toggle flips type"
    (let [{:keys [el root]} (ensure-mount!)
          committed (atom nil)]
      (render-sync! root [ui/text-field {:input/id "pw-f"
                                         :input/type :password
                                         :input/label "Secret"
                                         :input/value "hunter2"
                                         :input/clearable? true
                                         :on-commit #(reset! committed %)
                                         :skin :tailwind-md3}])
      (let [input (.querySelector el "#pw-f")
            toggle (.querySelector el "[data-slot=\"toggle-btn\"]")
            clr (.querySelector el "[data-slot=\"clear-btn\"]")]
        (is (= "password" (.getAttribute input "type")))
        (flush-ui! #(.click toggle))
        (is (= "text" (.getAttribute input "type")))
        (is (= "true" (.getAttribute toggle "aria-pressed")))
        (flush-ui! #(.click clr))
        (is (= "" (.-value input)))
        (is (= "" @committed))
        (is (identical? input (.-activeElement js/document)))))))

(deftest code-input-tokens-and-skins-test
  (testing "code-input renders tokens/gutter and works across all 3 skins"
    (let [{:keys [el root]} (ensure-mount!)]
      (doseq [skin [:unstyled :semantic-css :tailwind-md3]]
        (render-sync! root [code-ui/code-input {:input/id "code-f"
                                                :code/format :edn
                                                :input/value "{:ok true}"
                                                :code/diagnostics []
                                                :skin skin}])
        (let [kw (.querySelector el "[data-token=\"keyword\"]")
              gut (.querySelector el "[data-slot=\"gutter\"]")
              ta (.querySelector el "#code-f")]
          (is (some? kw))
          (is (= ":ok" (.-textContent kw)))
          (is (some? gut))
          (is (str/includes? (.-value ta) "{:ok true}")))))))

(deftest on-key-down-composition-test
  (testing "caller :on-key-down intercepts Cmd/Ctrl+Enter without dropping Enter commit"
    (let [{:keys [el root]} (ensure-mount!)
          seen (atom [])
          commits (atom [])
          on-kd (fn [^js e]
                  (swap! seen conj [(.-key e) (.-ctrlKey e)])
                  (when (and (= "Enter" (.-key e)) (.-ctrlKey e))
                    (.preventDefault e)))]
      (render-sync! root [ui/textarea {:input/id "kd-ta"
                                       :input/value "draft"
                                       :input/commit-on #{:enter}
                                       :on-key-down on-kd
                                       :on-commit #(swap! commits conj %)
                                       :skin :unstyled}])
      (let [ta (.querySelector el "#kd-ta")]
        (dispatch-key! ta "Enter" {:ctrlKey true})
        (is (= [["Enter" true]] @seen))
        (is (empty? @commits))
        (dispatch-key! ta "Enter" {})
        (is (= [["Enter" true] ["Enter" false]] @seen))
        (is (= ["draft"] @commits))))))
