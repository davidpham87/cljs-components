(ns cljs-components.ui.theme-switcher
  "Reusable theme toggle pills and select bound to cljs-components.theme."
  (:require [cljs-components.style.core :as style]
            [cljs-components.theme :as theme]
            [cljs-components.theme.palettes :as palettes]
            [re-frame.core :as rf]))

(defn- resolve-current
  [props]
  (if (contains? props :value)
    (or (:value props) :system)
    @(rf/subscribe [::theme/current])))

(defn- emit-theme!
  [props theme-key]
  (if-let [f (:on-change props)]
    (f theme-key)
    (rf/dispatch [::theme/set theme-key])))

(defn- catalog-for
  [props]
  (vec (or (:theme/catalog props) palettes/theme-catalog)))

(defn- quick-items-for
  [props catalog]
  (vec (or (:theme/quick-items props)
           (filter :theme/quick? catalog))))

(defn theme-select
  "Renders an accessible <select> bound to cljs-components.theme or :value."
  ([] (theme-select {}))
  ([props]
   (let [p (or props {})
         cur (resolve-current p)
         catalog (catalog-for p)
         slots (style/resolve-slots p :theme-switcher {:current cur})
         aria-lbl (or (:aria-label p) "Color theme")]
     [:select (style/slot-attrs
               slots :select nil
               {:aria-label aria-lbl
                :value (name (or cur :system))
                :on-change #(emit-theme!
                             p (keyword (.. % -target -value)))})
      (for [{:theme/keys [key label]} catalog]
        ^{:key (name key)}
        [:option {:value (name key)} label])])))

(defn- quick-pills
  [slots p cur quick]
  (when (seq quick)
    [:div (style/slot-attrs
           slots :group nil
           {:role "group"
            :aria-label (or (:theme/group-label p) "Quick theme")})
     (for [{:theme/keys [key label]} quick]
       (let [active? (= cur key)]
         ^{:key (name key)}
         [:button (style/slot-attrs
                   slots :pill
                   {:data-state (if active? "active" "inactive")}
                   {:type "button"
                    :aria-pressed active?
                    :on-click #(emit-theme! p key)})
          label]))]))

(defn theme-toggle
  "Renders quick theme pills plus optional theme-select."
  ([] (theme-toggle {}))
  ([props]
   (let [p (or props {})
         cur (resolve-current p)
         catalog (catalog-for p)
         quick (quick-items-for p catalog)
         show-sel? (not= false (:theme/show-select? p))
         slots (style/resolve-slots p :theme-switcher {:current cur})]
     [:div (style/slot-attrs slots :root)
      (quick-pills slots p cur quick)
      (when show-sel?
        [theme-select (assoc p :value cur)])])))
