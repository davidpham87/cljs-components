(ns cljs-components.headless.stat-kpi
  "Pure .cljc helpers for stat-kpi trends and chart-shell fallback tables.")

(defn normalize-trend
  "Normalizes trend keyword to :up, :down, or :flat."
  [trend]
  (if (#{:up :down :flat} trend) trend :flat))

(defn trend-symbol
  "Returns directional glyph for trend state."
  [trend]
  (case (normalize-trend trend)
    :up "↑"
    :down "↓"
    "→"))

(defn normalize-columns
  "Normalizes chart fallback table columns into {:col/key :col/label}."
  [cols]
  (mapv (fn [c]
          (if (map? c)
            (let [{col-k :col/key col-l :col/label
                   plain-k :key plain-l :label} c
                  k (or col-k plain-k)]
              {:col/key k
               :col/label (str (or col-l plain-l (some-> col-k name) ""))})
            {:col/key c :col/label (if (keyword? c) (name c) (str c))}))
        (or cols [])))

(defn cell-value
  "Reads a cell value for column col-key from row."
  [row col-key]
  (let [v (get row col-key)]
    (if (nil? v) "" (str v))))

(defn build-toggle-attrs
  "Builds attributes for the chart/table view toggle button."
  [table-view?]
  {:type "button"
   :aria-pressed (boolean table-view?)
   :data-state (if table-view? "table" "chart")})
