(ns cljs-components.theme
  "Browser theme FX, color-scheme sync, and isolated Re-frame theme slice."
  (:require [cljs-components.theme.palettes :as palettes]
            [re-frame.core :as rf]))

(def default-storage-key
  "Default localStorage key for persisted theme overrides."
  "cljs-components/theme")

(def ^:private state-path [:cljs-components/state :theme])
(defonce ^:private active-theme (atom :system))
(defonce ^:private listeners-installed? (atom false))

(defn system-prefers-dark?
  "True when the browser prefers a dark color scheme."
  []
  (boolean
   (when (and (exists? js/window) (fn? (.-matchMedia js/window)))
     (try
       (.-matches (.matchMedia js/window "(prefers-color-scheme: dark)"))
       (catch :default _ false)))))

(defn read-persisted-theme
  "Reads persisted theme key from localStorage, or nil if unset/invalid."
  ([] (read-persisted-theme default-storage-key))
  ([storage-key]
   (when (exists? js/window)
     (try
       (when-let [raw (.getItem (.-localStorage js/window) storage-key)]
         (let [kw (keyword raw)]
           (when (palettes/valid-theme-key? kw) kw)))
       (catch :default _ nil)))))

(defn- persist-theme!
  "Persists explicit theme key, or removes entry when returning to :system."
  [storage-key theme-key]
  (when (exists? js/window)
    (try
      (let [store (.-localStorage js/window)]
        (if (= theme-key :system)
          (.removeItem store storage-key)
          (.setItem store storage-key (name theme-key))))
      (catch :default _ nil))))

(defn- ensure-color-scheme-meta!
  []
  (when (exists? js/document)
    (or (.querySelector js/document "meta[name=\"color-scheme\"]")
        (let [el (.createElement js/document "meta")]
          (.setAttribute el "name" "color-scheme")
          (.appendChild (.-head js/document) el)
          el))))

(defn- update-color-scheme-meta!
  [scheme-str]
  (when-let [meta-el (ensure-color-scheme-meta!)]
    (.setAttribute meta-el "content" scheme-str)))

(defn- set-css-vars!
  [style-obj css-vars]
  (doseq [[k v] css-vars]
    (.setProperty style-obj k v)))

(defn- handle-storage-event
  [storage-key ^js e]
  (when (= (.-key e) storage-key)
    (let [raw (.-newValue e)
          kw (if raw (keyword raw) :system)]
      (when (palettes/valid-theme-key? kw)
        (rf/dispatch [::sync kw])))))

(defn- install-listeners!
  [storage-key]
  (when (and (exists? js/window)
             (compare-and-set! listeners-installed? false true))
    (try
      (.addEventListener js/window "storage"
                         #(handle-storage-event storage-key %))
      (when (fn? (.-matchMedia js/window))
        (let [mql (.matchMedia js/window "(prefers-color-scheme: dark)")]
          (when (fn? (.-addEventListener mql))
            (.addEventListener
             mql "change"
             (fn [_]
               (when (= :system @active-theme)
                 (rf/dispatch [::sync :system])))))))
      (catch :default _ nil))))

(defn- resolve-fx-payload
  [{:theme/keys [id effective-id css-vars persist? storage-key]}]
  (let [skey (or storage-key default-storage-key)
        raw-id (if (and (nil? persist?) (some? (read-persisted-theme skey)))
                 (read-persisted-theme skey)
                 (or id :system))
        chosen (if (palettes/valid-theme-key? raw-id) raw-id :system)
        eff (if (and (= chosen id) effective-id)
              effective-id
              (palettes/resolve-theme-key chosen (system-prefers-dark?)))
        vars (if (and (= chosen id) (seq css-vars))
               css-vars
               (palettes/derive-cc-vars
                (palettes/palette-by-id eff (system-prefers-dark?))))]
    {:skey skey :chosen chosen :eff eff :vars vars
     :scheme (palettes/color-scheme-value chosen)}))

(defn apply-theme-fx!
  "Applies color-scheme meta, data-theme, CSS vars, and optional persistence."
  [{:theme/keys [persist?] :as payload}]
  (let [{:keys [skey chosen eff vars scheme]} (resolve-fx-payload payload)]
    (reset! active-theme chosen)
    (when (true? persist?)
      (persist-theme! skey chosen))
    (install-listeners! skey)
    (when (exists? js/document)
      (let [root (.-documentElement js/document)
            root-style (.-style root)]
        (.setAttribute root "data-theme" (name eff))
        (set! (.-colorScheme root-style) scheme)
        (update-color-scheme-meta! scheme)
        (set-css-vars! root-style vars)))))

(defn- theme-event-fx
  [db theme-key persist?]
  (let [chosen (if (palettes/valid-theme-key? theme-key)
                 theme-key
                 :system)
        eff (palettes/resolve-theme-key chosen (system-prefers-dark?))
        palette (palettes/palette-by-id eff (system-prefers-dark?))]
    {:db (assoc-in db state-path chosen)
     ::apply {:theme/id chosen
              :theme/effective-id eff
              :theme/scheme (palettes/theme-scheme chosen)
              :theme/persist? persist?
              :theme/css-vars (palettes/derive-cc-vars palette)}}))

(rf/reg-fx ::apply apply-theme-fx!)

(rf/reg-event-fx
 ::set
 (fn [{:keys [db]} [_ theme-key]]
   (theme-event-fx db theme-key true)))

(rf/reg-event-fx
 ::sync
 (fn [{:keys [db]} [_ theme-key]]
   (theme-event-fx db theme-key false)))

(rf/reg-sub
 ::current
 (fn [db _]
   (get-in db state-path :system)))
