(ns cljs-components.headless.pagination
  "Pure .cljc pagination clamping, ellipsis window math, and ARIA builders."
  (:require [malli.core :as m]))

(def PaginationState
  "Open Malli schema for a headless pagination instance."
  [:map {:closed false}
   [:pagination/id :string]
   [:pagination/page :int]
   [:pagination/page-size :int]
   [:pagination/total-items :int]
   [:pagination/total-pages :int]
   [:pagination/last-external :any]])

(defn compute-total-pages
  "Computes total pages (>= 1) from total items and page size."
  [total-items page-size]
  (let [items (max 0 (long (or total-items 0)))
        size (max 1 (long (or page-size 10)))]
    (max 1 (long (Math/ceil (/ items size))))))

(defn clamp-page
  "Clamps page number into the inclusive range [1, total-pages]."
  [page total-pages]
  (let [tp (max 1 (long (or total-pages 1)))
        p (long (or page 1))]
    (max 1 (min tp p))))

(defn- expand-with-ellipsis
  [sorted-pages]
  (reduce
   (fn [acc p]
     (let [prev (peek acc)]
       (cond
         (nil? prev) [p]
         (= 1 (- p prev)) (conj acc p)
         (= 2 (- p prev)) (conj acc (inc prev) p)
         :else (conj acc :ellipsis p))))
   []
   sorted-pages))

(defn page-items
  "Returns vector of page ints and :ellipsis keywords."
  ([current total-pages]
   (page-items current total-pages {}))
  ([current total-pages {:keys [sibling-count boundary-count]
                         :or {sibling-count 1 boundary-count 1}}]
   (let [tp (max 1 (long (or total-pages 1)))
         cur (clamp-page current tp)
         sib (max 0 (long sibling-count))
         bnd (max 0 (long boundary-count))
         start-set (range 1 (min (inc tp) (inc bnd)))
         end-set (range (max 1 (inc (- tp bnd))) (inc tp))
         mid-set (range (max 1 (- cur sib)) (inc (min tp (+ cur sib))))
         pages (sort (distinct (concat start-set mid-set end-set)))]
     (expand-with-ellipsis pages))))

(defn init-state
  "Constructs initial pagination state from props."
  [props]
  (let [total-items (max 0 (long (or (:pagination/total-items props) 0)))
        page-size (max 1 (long (or (:pagination/page-size props) 10)))
        explicit-tp (:pagination/total-pages props)
        tp (if explicit-tp
             (max 1 (long explicit-tp))
             (compute-total-pages total-items page-size))
        ext-p (:pagination/page props)
        raw-p (or ext-p (:pagination/default-page props) 1)]
    {:pagination/id (or (:pagination/id props) "cc-pagination")
     :pagination/page (clamp-page raw-p tp)
     :pagination/page-size page-size
     :pagination/total-items total-items
     :pagination/total-pages tp
     :pagination/last-external ext-p}))

(defn go-to-page
  "Transitions state to clamped target page."
  [state page]
  (assoc state :pagination/page
         (clamp-page page (:pagination/total-pages state))))

(defn prev-page
  "Moves to previous page clamped at 1."
  [state]
  (go-to-page state (dec (:pagination/page state))))

(defn next-page
  "Moves to next page clamped at total-pages."
  [state]
  (go-to-page state (inc (:pagination/page state))))

(defn set-page-size
  "Updates page size, recomputes total-pages, and re-clamps current page."
  [state page-size]
  (let [sz (max 1 (long (or page-size 10)))
        tp (compute-total-pages (:pagination/total-items state) sz)]
    (assoc state
           :pagination/page-size sz
           :pagination/total-pages tp
           :pagination/page (clamp-page (:pagination/page state) tp))))

(defn- resolve-totals
  [state props]
  (let [sz (max 1 (long (or (:pagination/page-size props)
                            (:pagination/page-size state))))
        ti (max 0 (long (or (:pagination/total-items props)
                            (:pagination/total-items state))))
        tp (if-let [etp (:pagination/total-pages props)]
             (max 1 (long etp))
             (compute-total-pages ti sz))]
    {:size sz :total-items ti :tp tp}))

(defn reconcile-external
  "Syncs external page and optional total-pages/total-items into state."
  [state props]
  (let [{:keys [size total-items tp]} (resolve-totals state props)
        ext-p (:pagination/page props)
        chg? (and (contains? props :pagination/page)
                  (not= ext-p (:pagination/last-external state)))
        next-p (clamp-page (if chg? ext-p (:pagination/page state)) tp)
        last-ext (if chg? ext-p (:pagination/last-external state))]
    (if (and (= tp (:pagination/total-pages state))
             (= size (:pagination/page-size state))
             (= total-items (:pagination/total-items state))
             (= next-p (:pagination/page state))
             (not chg?))
      state
      (assoc state
             :pagination/page next-p :pagination/page-size size
             :pagination/total-items total-items :pagination/total-pages tp
             :pagination/last-external last-ext))))

(defn page-range-summary
  "Returns human-readable summary string, e.g. 'Showing 1-10 of 42'."
  [state]
  (let [total (:pagination/total-items state)
        page (:pagination/page state)
        sz (:pagination/page-size state)]
    (if (zero? total)
      "0 items"
      (let [start (inc (* (dec page) sz))
            end (min total (* page sz))]
        (str "Showing " start "-" end " of " total)))))

(defn build-nav-attrs
  "Builds accessible <nav> attribute map."
  [props]
  {:aria-label (or (:pagination/aria-label props) "Pagination")})

(defn build-prev-attrs
  "Builds attributes for Previous page button."
  [state props]
  (let [dis? (boolean (or (:pagination/disabled? props)
                          (<= (:pagination/page state) 1)))]
    {:type "button"
     :disabled dis?
     :aria-label (or (:pagination/prev-label props) "Previous page")
     :data-state (if dis? "disabled" "idle")}))

(defn build-next-attrs
  "Builds attributes for Next page button."
  [state props]
  (let [dis? (boolean (or (:pagination/disabled? props)
                          (>= (:pagination/page state)
                              (:pagination/total-pages state))))]
    {:type "button"
     :disabled dis?
     :aria-label (or (:pagination/next-label props) "Next page")
     :data-state (if dis? "disabled" "idle")}))

(defn build-page-attrs
  "Builds attributes for a numbered page button."
  [state n props]
  (let [active? (= n (:pagination/page state))
        dis? (boolean (:pagination/disabled? props))]
    (cond-> {:type "button"
             :disabled dis?
             :aria-label (str "Page " n)
             :data-state (if active? "active" "inactive")}
      active? (assoc :aria-current "page"))))

(defn valid-state?
  "Validates a state map against PaginationState."
  [state]
  (m/validate PaginationState state))
