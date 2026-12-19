(ns cljs-components.theme-browser-test
  "Real-browser unit tests for theme DOM sync, isolation, and skin rendering."
  (:require ["react-dom" :refer [flushSync]]
            [cljs-components.style.core :as style]
            [cljs-components.style.semantic-css]
            [cljs-components.style.tailwind-md3]
            [cljs-components.style.unstyled]
            [cljs-components.theme :as theme]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [re-frame.core :as rf]
            [re-frame.db :as rf-db]
            [reagent.dom.client :as rdc]))

(defonce ^:private mount-state (atom nil))

(defn- ensure-mount!
  []
  (let [el (or (.getElementById js/document "test-mount")
               (let [d (.createElement js/document "div")]
                 (set! (.-id d) "test-mount")
                 (.appendChild (.-body js/document) d)
                 d))
        root (or (:root @mount-state) (rdc/create-root el))]
    (reset! mount-state {:el el :root root})
    @mount-state))

(defn- render-sync!
  [root hiccup]
  (flushSync #(rdc/render root hiccup)))

(defn- clear-theme-storage!
  []
  (try
    (.removeItem (.-localStorage js/window) theme/default-storage-key)
    (catch :default _ nil)))

(use-fixtures :each
  {:before (fn []
             (clear-theme-storage!)
             (reset! rf-db/app-db {:host/sentinel "keep-me"}))
   :after (fn []
            (clear-theme-storage!)
            (when-let [root (:root @mount-state)]
              (render-sync! root [:<>])))})

(deftest apply-theme-dark-and-system-dom-test
  (testing "dark pins meta/attr/vars/storage; system removes storage key"
    (theme/apply-theme-fx! {:theme/id :dark :theme/persist? true})
    (let [root (.-documentElement js/document)
          meta-el (.querySelector js/document "meta[name=\"color-scheme\"]")
          bg (.getPropertyValue (.-style root) "--cc-bg-page")]
      (is (= "dark" (.getAttribute root "data-theme")))
      (is (= "dark" (.getAttribute meta-el "content")))
      (is (= "#2e3440" bg))
      (is (= :dark (theme/read-persisted-theme))))
    (theme/apply-theme-fx! {:theme/id :system :theme/persist? true})
    (let [meta-el (.querySelector js/document "meta[name=\"color-scheme\"]")]
      (is (= "light dark" (.getAttribute meta-el "content")))
      (is (nil? (theme/read-persisted-theme))))))

(deftest re-frame-theme-slice-isolation-test
  (testing "theme event writes strictly inside [:cljs-components/state :theme]"
    (rf/dispatch-sync [::theme/set :nord])
    (is (= "keep-me" (:host/sentinel @rf-db/app-db)))
    (is (= :nord (get-in @rf-db/app-db [:cljs-components/state :theme])))
    (is (= :nord @(rf/subscribe [::theme/current])))))

(defn- sample-surface
  [{:keys [skin title]}]
  (let [slots (style/resolve-slots {:skin skin} :surface {})]
    [:section (style/slot-attrs slots :root {:data-state "idle"})
     [:div (style/slot-attrs slots :header)
      [:h2 (style/slot-attrs slots :title) title]]]))

(deftest skin-rendering-dom-parity-test
  (testing "all three skins preserve data-slot and structure in real DOM"
    (let [{:keys [el root]} (ensure-mount!)]
      (doseq [skin [:unstyled :semantic-css :tailwind-md3]]
        (render-sync! root [sample-surface {:skin skin :title "Parity"}])
        (let [node (.querySelector el "[data-slot=\"root\"]")
              title-node (.querySelector el "[data-slot=\"title\"]")]
          (is (some? node))
          (is (some? title-node)))))))
