(ns cljs-components.easy
  "Ergonomic unified API facade over cljs-components. Define choice vectors
  once using {:id :label :icon :children ...} and pass a single :id key to
  retrieve state via cljs-components.rf.state (::value, ::state, ::values)."
  (:require [cljs-components.headless.choices :as ch]
            [cljs-components.ui.accordion :as acc-ui]
            [cljs-components.ui.breadcrumb :as bc-ui]
            [cljs-components.ui.checkbox :as cb-ui]
            [cljs-components.ui.combobox :as cbx-ui]
            [cljs-components.ui.command :as cmd-ui]
            [cljs-components.ui.context-menu :as cm-ui]
            [cljs-components.ui.date-picker :as dp-ui]
            [cljs-components.ui.form :as form-ui]
            [cljs-components.ui.menu :as menu-ui]
            [cljs-components.ui.navigation :as nav-ui]
            [cljs-components.ui.radio-group :as rg-ui]
            [cljs-components.ui.sidebar :as sb-ui]
            [cljs-components.ui.slider :as sl-ui]
            [cljs-components.ui.stepper :as stp-ui]
            [cljs-components.ui.switch :as sw-ui]
            [cljs-components.ui.tabs :as tabs-ui]
            [cljs-components.ui.tag-input :as ti-ui]
            [cljs-components.ui.text-input :as txt-ui]
            [cljs-components.ui.toggle-group :as tg-ui]
            [cljs-components.ui.toolbar :as tb-ui]
            [cljs-components.ui.tree :as tree-ui]))

(defn- rf-key
  [{:keys [id local?] rf-id :rf/id}]
  (when-not local? (or rf-id id)))

(defn- dom-key
  [{:keys [id dom-id] rf-id :rf/id}]
  (ch/id->dom-str (or dom-id id rf-id)))

(defn- base-props
  [props]
  (let [rk (rf-key props)]
    (cond-> (select-keys props [:skin :class :slots :slot-mode :rf/event
                                :on-change :on-select :on-close
                                :on-open-change :on-toggle-expanded])
      (some? rk) (assoc :rf/id rk))))

(defn- opt-assoc
  [m k v]
  (if (some? v) (assoc m k v) m))

(defn- opt-contains
  [m src src-k dst-k]
  (if (contains? src src-k) (assoc m dst-k (get src src-k)) m))

(defn top-bar
  "Responsive top bar with recursive tree drawer from :choices."
  [{:keys [choices brand actions default-expanded] :as props}]
  (let [d-id (dom-key props)]
    [nav-ui/top-bar
     (-> (base-props props)
         (opt-assoc :nav/id d-id)
         (opt-assoc :nav/brand brand)
         (opt-assoc :nav/actions actions)
         (opt-assoc :nav/items (ch/adapt-choices :navigation choices))
         (opt-assoc :nav/default-expanded default-expanded)
         (opt-contains props :value :nav/active-id)
         (opt-contains props :open? :nav/drawer-open?))]))

(defn nav-drawer
  "Modal <dialog> navigation drawer with recursive tree :choices."
  [{:keys [choices brand footer state open? default-expanded] :as props}]
  (let [d-id (or (dom-key props) "cc-drawer")
        st (or state {:nav/id d-id :nav/drawer-open? (boolean open?)})]
    [nav-ui/nav-drawer
     (-> (base-props props)
         (assoc :state st
                :items (ch/adapt-choices :navigation choices))
         (opt-assoc :brand brand)
         (opt-assoc :footer footer)
         (opt-assoc :nav/default-expanded default-expanded)
         (opt-contains props :value :active-id)
         (opt-contains props :expanded :expanded))]))

(defn sidebar
  "Sidebar navigation landmark from :choices."
  [{:keys [choices label] :as props}]
  [sb-ui/sidebar
   (-> (base-props props)
       (opt-assoc :nav/id (dom-key props))
       (opt-assoc :nav/aria-label label)
       (opt-assoc :nav/items (ch/adapt-choices :navigation choices))
       (opt-contains props :value :nav/active-id))])

(defn nav-tabs
  "Semantic page-navigation tabs from :choices."
  [{:keys [choices label] :as props}]
  [tabs-ui/nav-tabs
   (-> (base-props props)
       (opt-assoc :nav/aria-label label)
       (opt-assoc :nav/items (ch/adapt-choices :navigation choices))
       (opt-contains props :value :nav/active-id))])

(defn select
  "Accessible <select> from canonical :choices (auto-flattens children)."
  [{:keys [choices label helper error placeholder required? disabled?]
    :as props}]
  [form-ui/select
   (-> (base-props props)
       (opt-assoc :select/id (dom-key props))
       (opt-assoc :select/label label)
       (opt-assoc :select/helper helper)
       (opt-assoc :select/error error)
       (opt-assoc :select/placeholder placeholder)
       (opt-assoc :select/required? required?)
       (opt-assoc :select/disabled? disabled?)
       (assoc :select/options (ch/adapt-choices :select choices))
       (opt-contains props :value :select/value))])

(defn radio-group
  "Accessible radio group from canonical :choices."
  [{:keys [choices label helper error orientation disabled?] :as props}]
  [rg-ui/radio-group
   (-> (base-props props)
       (opt-assoc :radio-group/id (dom-key props))
       (opt-assoc :radio-group/legend label)
       (opt-assoc :radio-group/helper helper)
       (opt-assoc :radio-group/error error)
       (opt-assoc :radio-group/orientation orientation)
       (opt-assoc :radio-group/disabled? disabled?)
       (assoc :radio-group/options (ch/adapt-choices :radio-group choices))
       (opt-contains props :value :radio-group/value))])

(defn checkbox-group
  "Accessible checkbox group from canonical :choices."
  [{:keys [choices label helper error disabled?] :as props}]
  [cb-ui/checkbox-group
   (-> (base-props props)
       (opt-assoc :checkbox-group/id (dom-key props))
       (opt-assoc :checkbox-group/legend label)
       (opt-assoc :checkbox-group/helper helper)
       (opt-assoc :checkbox-group/error error)
       (opt-assoc :checkbox-group/disabled? disabled?)
       (assoc :checkbox-group/options
              (ch/adapt-choices :checkbox-group choices))
       (opt-contains props :value :checkbox-group/values))])

(defn toggle-group
  "Segmented toggle group from canonical :choices."
  [{:keys [choices label type orientation disabled?] :as props}]
  [tg-ui/toggle-group
   (-> (base-props props)
       (opt-assoc :toggle-group/id (dom-key props))
       (opt-assoc :toggle-group/aria-label label)
       (opt-assoc :toggle-group/type type)
       (opt-assoc :toggle-group/orientation orientation)
       (opt-assoc :toggle-group/disabled? disabled?)
       (assoc :toggle-group/options (ch/adapt-choices :toggle-group choices))
       (opt-contains props :value :toggle-group/value))])

(defn combobox
  "IME-safe combobox autocomplete from canonical :choices."
  [{:keys [choices label placeholder helper error selection-mode disabled?]
    :as props}]
  [cbx-ui/combobox
   (-> (base-props props)
       (opt-assoc :input/id (dom-key props))
       (opt-assoc :input/label label)
       (opt-assoc :input/placeholder placeholder)
       (opt-assoc :input/helper helper)
       (opt-assoc :input/error error)
       (opt-assoc :input/disabled? disabled?)
       (opt-assoc :combobox/selection-mode selection-mode)
       (assoc :combobox/options (ch/adapt-choices :combobox choices))
       (opt-contains props :value :combobox/value))])

(defn tabs
  "APG tablist from canonical :choices."
  [{:keys [choices orientation activation on-add] :as props}]
  [tabs-ui/tabs
   (-> (base-props props)
       (opt-assoc :tabs/id (dom-key props))
       (opt-assoc :tabs/orientation orientation)
       (opt-assoc :tabs/activation activation)
       (opt-assoc :on-add on-add)
       (assoc :tabs/items (ch/adapt-choices :tabs choices))
       (opt-contains props :value :tabs/active-id))])

(defn accordion
  "Accessible accordion from canonical :choices."
  [{:keys [choices multiple? collapsible?] :as props}]
  [acc-ui/accordion
   (-> (base-props props)
       (opt-assoc :accordion/id (dom-key props))
       (opt-assoc :accordion/multiple? multiple?)
       (opt-assoc :accordion/collapsible? collapsible?)
       (assoc :accordion/items (ch/adapt-choices :accordion choices))
       (opt-contains props :value :accordion/expanded))])

(defn breadcrumb
  "Accessible breadcrumb navigation from canonical :choices."
  [{:keys [choices max-items separator label] :as props}]
  [bc-ui/breadcrumb
   (-> (select-keys props [:skin :class :slots :slot-mode])
       (opt-assoc :breadcrumb/aria-label label)
       (opt-assoc :breadcrumb/max-items max-items)
       (opt-assoc :breadcrumb/separator separator)
       (assoc :breadcrumb/items (ch/adapt-choices :breadcrumb choices)))])

(defn tree-view
  "Accessible recursive tree view from canonical :choices."
  [{:keys [choices label multi? default-expanded] :as props}]
  [tree-ui/tree-view
   (-> (base-props props)
       (opt-assoc :tree/id (dom-key props))
       (opt-assoc :tree/aria-label label)
       (opt-assoc :tree/multi? multi?)
       (opt-assoc :tree/expanded default-expanded)
       (assoc :tree/nodes (ch/adapt-choices :tree-view choices))
       (opt-contains props :value :tree/selected))])

(defn stepper
  "Multi-step workflow stepper from canonical :choices."
  [{:keys [choices linear?] :as props}]
  [stp-ui/stepper
   (-> (base-props props)
       (opt-assoc :stepper/id (dom-key props))
       (opt-assoc :stepper/linear? linear?)
       (assoc :stepper/steps (ch/adapt-choices :stepper choices))
       (opt-contains props :value :stepper/current-idx))])

(defn dropdown-menu
  "Dropdown action menu from canonical :choices."
  [{:keys [choices label trigger] :as props}]
  [menu-ui/dropdown-menu
   (-> (base-props props)
       (opt-assoc :menu/id (dom-key props))
       (opt-assoc :menu/trigger (or trigger label))
       (assoc :menu/items (ch/adapt-choices :menu choices))
       (opt-contains props :open? :menu/open?))])

(defn context-menu
  "Right-click / Shift+F10 context menu from canonical :choices."
  [{:keys [choices] :as props} & children]
  (into [cm-ui/context-menu
         (-> (base-props props)
             (opt-assoc :menu/id (dom-key props))
             (assoc :menu/items (ch/adapt-choices :menu choices))
             (opt-contains props :open? :menu/open?))]
        children))

(defn command-palette
  "Fuzzy-search command palette from canonical :choices (groups by parent)."
  [{:keys [choices placeholder empty-text] :as props}]
  [cmd-ui/command-palette
   (-> (base-props props)
       (opt-assoc :command/id (dom-key props))
       (opt-assoc :command/placeholder placeholder)
       (opt-assoc :command/empty-text empty-text)
       (assoc :command/items (ch/adapt-choices :command-palette choices))
       (opt-contains props :open? :command/open?))])

(defn toolbar
  "Roving-focus toolbar from canonical :choices."
  [{:keys [choices label orientation] :as props}]
  [tb-ui/toolbar
   (-> (select-keys props [:skin :class :slots :slot-mode :on-select])
       (opt-assoc :toolbar/id (dom-key props))
       (opt-assoc :toolbar/aria-label label)
       (opt-assoc :toolbar/orientation orientation)
       (assoc :toolbar/items (ch/adapt-choices :toolbar choices)))])

(defn text-field
  "IME-safe text field using :id, :label, :value, and :on-change."
  [{:keys [label placeholder helper error type required? disabled?] :as props}]
  [txt-ui/text-field
   (-> (base-props props)
       (opt-assoc :input/id (dom-key props))
       (opt-assoc :input/label label)
       (opt-assoc :input/placeholder placeholder)
       (opt-assoc :input/helper helper)
       (opt-assoc :input/error error)
       (opt-assoc :input/type type)
       (opt-assoc :input/required? required?)
       (opt-assoc :input/disabled? disabled?)
       (opt-contains props :value :input/value))])

(defn switch
  "Toggle switch using :id, :label, :value, and :on-change."
  [{:keys [label disabled?] :as props}]
  [sw-ui/switch
   (-> (base-props props)
       (opt-assoc :switch/id (dom-key props))
       (opt-assoc :switch/label label)
       (opt-assoc :switch/disabled? disabled?)
       (opt-contains props :value :switch/checked?))])

(defn checkbox
  "Tri-state checkbox using :id, :label, :value, and :on-change."
  [{:keys [label description disabled? indeterminate?] :as props}]
  [cb-ui/checkbox
   (-> (base-props props)
       (opt-assoc :checkbox/id (dom-key props))
       (opt-assoc :checkbox/label label)
       (opt-assoc :checkbox/description description)
       (opt-assoc :checkbox/disabled? disabled?)
       (opt-assoc :checkbox/indeterminate? indeterminate?)
       (opt-contains props :value :checkbox/checked?))])

(defn slider
  "Range slider using :id, :label, :min, :max, :step, and :value."
  [{:keys [label min max step disabled?] :as props}]
  [sl-ui/slider
   (-> (base-props props)
       (opt-assoc :slider/id (dom-key props))
       (opt-assoc :slider/label label)
       (opt-assoc :slider/min min)
       (opt-assoc :slider/max max)
       (opt-assoc :slider/step step)
       (opt-assoc :slider/disabled? disabled?)
       (opt-contains props :value :slider/value))])

(defn date-picker
  "Date picker using :id, :label, :value, and :on-change."
  [{:keys [label placeholder disabled?] :as props}]
  [dp-ui/date-picker
   (-> (base-props props)
       (opt-assoc :date-picker/id (dom-key props))
       (opt-assoc :date-picker/label label)
       (opt-assoc :date-picker/placeholder placeholder)
       (opt-assoc :date-picker/disabled? disabled?)
       (opt-contains props :value :date-picker/value))])

(defn tag-input
  "Tag input using :id, :label, :value (vector of tags), and :on-change."
  [{:keys [label placeholder max-tags disabled?] :as props}]
  [ti-ui/tag-input
   (-> (base-props props)
       (opt-assoc :tag-input/id (dom-key props))
       (opt-assoc :tag-input/label label)
       (opt-assoc :tag-input/placeholder placeholder)
       (opt-assoc :tag-input/max-tags max-tags)
       (opt-assoc :tag-input/disabled? disabled?)
       (opt-contains props :value :tag-input/tags))])
