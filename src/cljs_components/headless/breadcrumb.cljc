(ns cljs-components.headless.breadcrumb
  "Pure .cljc breadcrumb truncation helper and WAI-ARIA attribute builders.")

(defn visible-items
  "Returns visible breadcrumb items, truncating middle with ellipsis."
  [items max-items]
  (let [v (vec (or items []))
        n (count v)
        cap (when max-items (long max-items))]
    (cond
      (or (nil? cap) (<= n cap)) v
      (<= cap 2) (vec (take-last (max 1 cap) v))
      :else (let [tail-n (- cap 2)
                  head-item (first v)
                  tail-items (subvec v (- n tail-n))]
              (into [head-item {:item/ellipsis? true :item/label "…"}]
                    tail-items)))))

(defn build-nav-attrs
  "Builds accessible <nav> attribute map for breadcrumb."
  [{:breadcrumb/keys [aria-label]}]
  {:aria-label (or aria-label "Breadcrumb")})

(defn build-item-attrs
  "Builds attributes for the current/terminal breadcrumb item."
  [current?]
  (cond-> {:data-state (if current? "current" "idle")}
    current? (assoc :aria-current "page")))

(defn build-separator-attrs
  "Builds decorative separator attributes."
  []
  {:aria-hidden "true"})
