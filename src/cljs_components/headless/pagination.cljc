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
  [{:pagination/keys [id total-items page-size total-pages page default-page]}]
  (let [ti (max 0 (long (or total-items 0)))
        sz (max 1 (long (or page-size 10)))
        tp (if total-pages
             (max 1 (long total-pages))
             (compute-total-pages ti sz))
        raw-p (or page default-page 1)]
    {:pagination/id (or id "cc-pagination")
     :pagination/page (clamp-page raw-p tp)
     :pagination/page-size sz
     :pagination/total-items ti
     :pagination/total-pages tp
     :pagination/last-external page}))

(defn go-to-page
  "Transitions state to clamped target page."
  [{:pagination/keys [total-pages] :as state} page]
  (assoc state :pagination/page (clamp-page page total-pages)))

(defn prev-page
  "Moves to previous page clamped at 1."
  [{:pagination/keys [page] :as state}]
  (go-to-page state (dec page)))

(defn next-page
  "Moves to next page clamped at total-pages."
  [{:pagination/keys [page] :as state}]
  (go-to-page state (inc page)))

(defn set-page-size
  "Updates page size, recomputes total-pages, and re-clamps current page."
  [{:pagination/keys [total-items page] :as state} page-size]
  (let [sz (max 1 (long (or page-size 10)))
        tp (compute-total-pages total-items sz)]
    (assoc state
           :pagination/page-size sz
           :pagination/total-pages tp
           :pagination/page (clamp-page page tp))))

(defn- resolve-totals
  [{st-sz :pagination/page-size st-ti :pagination/total-items}
   {:pagination/keys [page-size total-items total-pages]}]
  (let [sz (max 1 (long (or page-size st-sz)))
        ti (max 0 (long (or total-items st-ti)))
        tp (if total-pages
             (max 1 (long total-pages))
             (compute-total-pages ti sz))]
    {:size sz :total-items ti :tp tp}))

(defn reconcile-external
  "Syncs external page and optional total-pages/total-items into state."
  [{st-tp :pagination/total-pages st-sz :pagination/page-size
    st-ti :pagination/total-items st-p :pagination/page
    st-ext :pagination/last-external :as state}
   {ext-p :pagination/page :as props}]
  (let [{:keys [size total-items tp]} (resolve-totals state props)
        chg? (and (contains? props :pagination/page) (not= ext-p st-ext))
        next-p (clamp-page (if chg? ext-p st-p) tp)
        last-ext (if chg? ext-p st-ext)]
    (if (and (= tp st-tp) (= size st-sz) (= total-items st-ti)
             (= next-p st-p) (not chg?))
      state
      (assoc state
             :pagination/page next-p :pagination/page-size size
             :pagination/total-items total-items :pagination/total-pages tp
             :pagination/last-external last-ext))))

(defn page-range-summary
  "Returns human-readable summary string, e.g. 'Showing 1-10 of 42'."
  [{:pagination/keys [total-items page page-size]}]
  (if (zero? total-items)
    "0 items"
    (let [start (inc (* (dec page) page-size))
          end (min total-items (* page page-size))]
      (str "Showing " start "-" end " of " total-items))))

(defn build-nav-attrs
  "Builds accessible <nav> attribute map."
  [{:pagination/keys [aria-label]}]
  {:aria-label (or aria-label "Pagination")})

(defn build-prev-attrs
  "Builds attributes for Previous page button."
  [{:pagination/keys [page]} {:pagination/keys [disabled? prev-label]}]
  (let [dis? (boolean (or disabled? (<= page 1)))]
    {:type "button"
     :disabled dis?
     :aria-label (or prev-label "Previous page")
     :data-state (if dis? "disabled" "idle")}))

(defn build-next-attrs
  "Builds attributes for Next page button."
  [{:pagination/keys [page total-pages]}
   {:pagination/keys [disabled? next-label]}]
  (let [dis? (boolean (or disabled? (>= page total-pages)))]
    {:type "button"
     :disabled dis?
     :aria-label (or next-label "Next page")
     :data-state (if dis? "disabled" "idle")}))

(defn build-page-attrs
  "Builds attributes for a numbered page button."
  [{:pagination/keys [page]} n {:pagination/keys [disabled?]}]
  (let [active? (= n page)]
    (cond-> {:type "button"
             :disabled (boolean disabled?)
             :aria-label (str "Page " n)
             :data-state (if active? "active" "inactive")}
      active? (assoc :aria-current "page"))))

(defn valid-state?
  "Validates a state map against PaginationState."
  [state]
  (m/validate PaginationState state))
