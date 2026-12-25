(ns cljs-components.util.dom
  "Safe browser DOM boundary helpers for fullscreen, motion, and inertness.")

(defn prefers-reduced-motion?
  "Returns true when the user prefers reduced motion, else false."
  []
  (boolean
   (when (and (exists? js/window) (fn? (.-matchMedia js/window)))
     (some-> js/window
             (.matchMedia "(prefers-reduced-motion: reduce)")
             .-matches))))

(defn fullscreen-supported?
  "Returns true when the browser exposes the Fullscreen API."
  []
  (boolean
   (when (exists? js/document)
     (or (.-fullscreenEnabled js/document)
         (some-> (.-documentElement js/document)
                 .-requestFullscreen
                 fn?)))))

(defn fullscreen-element
  "Returns the active fullscreen Element or nil when unavailable."
  []
  (when (exists? js/document)
    (.-fullscreenElement js/document)))

(defn request-fullscreen!
  "Requests fullscreen on el; calls optional on-error on rejection."
  ([el] (request-fullscreen! el nil))
  ([^js el on-error]
   (if (and el (exists? js/document) (fn? (.-requestFullscreen el)))
     (try
       (when-let [p (.requestFullscreen el)]
         (when (fn? (.-catch p))
           (.catch p #(when on-error (on-error %)))))
       true
       (catch :default err
         (when on-error (on-error err))
         false))
     (do
       (when on-error (on-error nil))
       false))))

(defn exit-fullscreen!
  "Exits fullscreen when active; calls optional on-error on rejection."
  ([] (exit-fullscreen! nil))
  ([on-error]
   (when (fullscreen-element)
     (when (fn? (.-exitFullscreen js/document))
       (try
         (when-let [p (.exitFullscreen js/document)]
           (when (fn? (.-catch p))
             (.catch p #(when on-error (on-error %)))))
         true
         (catch :default err
           (when on-error (on-error err))
           false))))))

(defn- collect-siblings-to-inert
  [^js el]
  (when (and el (exists? js/document))
    (let [body (.-body js/document)]
      (loop [node el acc []]
        (let [parent (when node (.-parentElement node))]
          (if (or (nil? parent) (= node body))
            acc
            (let [sibs (array-seq (.-children parent))
                  others (remove #(identical? % node) sibs)]
              (recur parent (into acc others)))))))))

(defn set-siblings-inert!
  "Sets inert=true on siblings along el's ancestor chain to body.
   Returns a 0-arg restore function reinstating previous inert values."
  [^js el]
  (let [sibs (collect-siblings-to-inert el)]
    (if (seq sibs)
      (let [saved (mapv (fn [^js s] [s (boolean (.-inert s))]) sibs)]
        (doseq [[^js s _] saved]
          (set! (.-inert s) true))
        (fn []
          (doseq [[^js s prev?] saved]
            (set! (.-inert s) prev?))))
      (fn [] nil))))

(defn add-media-query-listener!
  "Subscribes on-change to matchMedia query; returns a 0-arg cleanup fn."
  [query on-change]
  (if (and (exists? js/window) (fn? (.-matchMedia js/window)) on-change)
    (let [^js mql (.matchMedia js/window query)
          handler (fn [^js evt] (on-change (boolean (.-matches evt))))]
      (if (fn? (.-addEventListener mql))
        (do
          (.addEventListener mql "change" handler)
          #(.removeEventListener mql "change" handler))
        (do
          (when (fn? (.-addListener mql))
            (.addListener mql handler))
          #(when (fn? (.-removeListener mql))
             (.removeListener mql handler)))))
    (fn [] nil)))

(defn focus-by-id!
  "Focuses the DOM element with dom-id when available; returns boolean."
  [dom-id]
  (boolean
   (when (and dom-id (exists? js/document))
     (when-let [^js el (.getElementById js/document dom-id)]
       (when (fn? (.-focus el))
         (.focus el)
         true)))))

(defn after-render!
  "Schedules f after the next frame via rAF, falling back to setTimeout 0."
  [f]
  (when (fn? f)
    (if (and (exists? js/requestAnimationFrame)
             (fn? js/requestAnimationFrame))
      (js/requestAnimationFrame (fn [_] (f)))
      (js/setTimeout f 0))))

(defn add-outside-pointerdown-listener!
  "Calls on-outside on document pointerdown outside root-ref; returns cleanup."
  ([root-ref on-outside]
   (add-outside-pointerdown-listener! root-ref on-outside nil))
  ([root-ref on-outside {:keys [enabled? should-close?]
                         :or {enabled? true}}]
   (if (and enabled? (exists? js/document) (fn? on-outside))
     (let [handler (fn [^js e]
                     (let [root @root-ref
                           tgt (.-target e)]
                       (when (and root tgt
                                  (or (nil? should-close?) (should-close?))
                                  (not (.contains root tgt)))
                         (on-outside))))]
       (.addEventListener js/document "pointerdown" handler)
       #(.removeEventListener js/document "pointerdown" handler))
     (fn [] nil))))
