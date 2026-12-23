(ns cljs-components.headless.date-picker
  "Pure .cljc Gregorian calendar math, ISO-8601 codec, and ARIA builders."
  (:require [malli.core :as m]))

(def DateMap
  "Pure Gregorian date map {:year :month :day}."
  [:map {:closed false}
   [:year :int]
   [:month [:int {:min 1 :max 12}]]
   [:day [:int {:min 1 :max 31}]]])

(def DatePickerState
  "Open Malli schema for isolated date picker state."
  [:map {:closed false}
   [:date-picker/id :string]
   [:date-picker/open? :boolean]
   [:date-picker/mode [:enum :single :range]]
   [:date-picker/week-start [:enum :mon :sun]]
   [:date-picker/view-year :int]
   [:date-picker/view-month [:int {:min 1 :max 12}]]
   [:date-picker/focused-iso :string]
   [:date-picker/value :any]
   [:date-picker/last-external :any]])

(def ^:private month-lengths
  [31 28 31 30 31 30 31 31 30 31 30 31])

(def ^:private month-names
  ["January" "February" "March" "April" "May" "June"
   "July" "August" "September" "October" "November" "December"])

(def ^:private sakamoto-t
  [0 3 2 5 0 3 5 1 4 6 2 4])

(defn leap-year?
  "Returns true when Gregorian year is a leap year."
  [year]
  (and (zero? (mod year 4))
       (or (not (zero? (mod year 100)))
           (zero? (mod year 400)))))

(defn days-in-month
  "Returns number of days (28..31) in Gregorian year/month (1..12)."
  [year month]
  (if (and (= 2 month) (leap-year? year))
    29
    (nth month-lengths (dec month))))

(defn valid-date?
  "Returns true when {:year :month :day} is a valid Gregorian date."
  [{:keys [year month day]}]
  (boolean (and (integer? year) (integer? month) (integer? day)
                (<= 1 month 12)
                (<= 1 day (days-in-month year month)))))

(defn- pad2
  [n]
  (if (< n 10) (str "0" n) (str n)))

(defn- pad4
  [n]
  (cond
    (< n 10) (str "000" n)
    (< n 100) (str "00" n)
    (< n 1000) (str "0" n)
    :else (str n)))

(defn- parse-int-strict
  [s]
  #?(:clj (Integer/parseInt s 10)
     :cljs (js/parseInt s 10)))

(defn format-iso
  "Formats {:year :month :day} into ISO-8601 YYYY-MM-DD."
  [{:keys [year month day]}]
  (str (pad4 year) "-" (pad2 month) "-" (pad2 day)))

(defn parse-iso
  "Parses strict ISO-8601 YYYY-MM-DD into {:year :month :day} or nil."
  [s]
  (when (string? s)
    (when-let [[_ ys ms ds] (re-matches #"^(\d{4})-(\d{2})-(\d{2})$" s)]
      (let [d {:year (parse-int-strict ys)
               :month (parse-int-strict ms)
               :day (parse-int-strict ds)}]
        (when (valid-date? d) d)))))

(defn compare-dates
  "Compares two date maps returning -1, 0, or 1."
  [a b]
  (compare [(:year a) (:month a) (:day a)]
           [(:year b) (:month b) (:day b)]))

(defn day-of-week
  "Returns 0 (Sun) through 6 (Sat) via Sakamoto's algorithm."
  [{:keys [year month day]}]
  (let [y (if (< month 3) (dec year) year)]
    (mod (+ y (quot y 4) (- (quot y 100)) (quot y 400)
            (nth sakamoto-t (dec month)) day)
         7)))

(defn date->epoch-day
  "Converts Gregorian date map to days since 1970-01-01 (Hinnant)."
  [{:keys [year month day]}]
  (let [y (if (<= month 2) (dec year) year)
        era (quot (if (>= y 0) y (- y 399)) 400)
        yoe (- y (* era 400))
        mp (+ month (if (> month 2) -3 9))
        doy (+ (quot (+ (* 153 mp) 2) 5) day -1)
        doe (+ (* yoe 365) (quot yoe 4) (- (quot yoe 100)) doy)]
    (+ (* era 146097) doe -719468)))

(defn epoch-day->date
  "Converts days since 1970-01-01 to Gregorian date map (Hinnant)."
  [z]
  (let [z' (+ z 719468)
        era (quot (if (>= z' 0) z' (- z' 146096)) 146097)
        doe (- z' (* era 146097))
        yoe (quot (+ doe (- (quot doe 1460)) (quot doe 36524)
                     (- (quot doe 146096)))
                  365)
        y (+ yoe (* era 400))
        doy (- doe (+ (* 365 yoe) (quot yoe 4) (- (quot yoe 100))))
        mp (quot (+ (* 5 doy) 2) 153)
        d (+ (- doy (quot (+ (* 153 mp) 2) 5)) 1)
        m (+ mp (if (< mp 10) 3 -9))]
    {:year (if (<= m 2) (inc y) y) :month m :day d}))

(defn add-days
  "Adds integer delta days to date map."
  [date delta]
  (epoch-day->date (+ (date->epoch-day date) delta)))

(defn add-months
  "Adds integer delta months to date map, clamping day to month end."
  [{:keys [year month day]} delta]
  (let [total (+ (* year 12) (dec month) delta)
        ny (quot total 12)
        nm (inc (mod total 12))
        nd (min day (days-in-month ny nm))]
    {:year ny :month nm :day nd}))

(defn weekday-headers
  "Returns 7 weekday header strings ordered by :mon or :sun start."
  [week-start]
  (if (= :sun week-start)
    ["Sun" "Mon" "Tue" "Wed" "Thu" "Fri" "Sat"]
    ["Mon" "Tue" "Wed" "Thu" "Fri" "Sat" "Sun"]))

(defn month-label
  "Returns human-readable month and year string."
  [year month]
  (str (nth month-names (dec month)) " " year))

(defn calendar-grid
  "Returns exactly 42 cell maps (6x7) covering year/month."
  [year month week-start]
  (let [first-d {:year year :month month :day 1}
        dow (day-of-week first-d)
        offset (if (= :sun week-start) dow (mod (dec dow) 7))
        start-d (add-days first-d (- offset))]
    (mapv (fn [i]
            (let [d (add-days start-d i)]
              {:date d
               :iso (format-iso d)
               :in-month? (and (= year (:year d)) (= month (:month d)))}))
          (range 42))))

(defn in-bounds?
  "Returns true when iso string falls within optional min/max ISO bounds."
  [iso min-iso max-iso]
  (let [d (parse-iso iso)
        mn (parse-iso min-iso)
        mx (parse-iso max-iso)]
    (boolean (and d
                  (or (nil? mn) (>= (compare-dates d mn) 0))
                  (or (nil? mx) (<= (compare-dates d mx) 0))))))

(defn trigger-id
  "Deterministic DOM id for the date picker trigger."
  [id]
  (str id "-trigger"))

(defn grid-id
  "Deterministic DOM id for the calendar grid."
  [id]
  (str id "-grid"))

(defn- initial-focus-date
  [props]
  (let [v (:date-picker/value props)
        cand (cond
               (string? v) v
               (map? v) (:start v)
               :else (:date-picker/default-focus props))]
    (or (parse-iso cand) {:year 2026 :month 1 :day 1})))

(defn init-state
  "Constructs initial date picker state from open-map props."
  [props]
  (let [fd (initial-focus-date props)
        mode (if (= :range (:date-picker/mode props)) :range :single)
        ws (if (= :sun (:date-picker/week-start props)) :sun :mon)]
    {:date-picker/id (or (:date-picker/id props) "cc-date-picker")
     :date-picker/open? (boolean (or (:date-picker/inline? props)
                                     (:date-picker/open? props)))
     :date-picker/mode mode
     :date-picker/week-start ws
     :date-picker/view-year (:year fd)
     :date-picker/view-month (:month fd)
     :date-picker/focused-iso (format-iso fd)
     :date-picker/value (:date-picker/value props)
     :date-picker/last-external (:date-picker/value props)}))

(defn shift-month
  "Shifts displayed month by delta (+1 / -1)."
  [state delta]
  (let [d (add-months {:year (:date-picker/view-year state)
                       :month (:date-picker/view-month state) :day 1} delta)]
    (assoc state
           :date-picker/view-year (:year d)
           :date-picker/view-month (:month d))))

(defn set-focus-date
  "Moves focused date and shifts displayed month if needed."
  [state date]
  (assoc state
         :date-picker/focused-iso (format-iso date)
         :date-picker/view-year (:year date)
         :date-picker/view-month (:month date)))

(defn- select-range
  [state iso inline?]
  (let [{:keys [start end]} (:date-picker/value state)]
    (if (or (nil? start) (some? end))
      (assoc state :date-picker/value {:start iso :end nil}
             :date-picker/focused-iso iso)
      (let [[lo hi] (if (neg? (compare-dates (parse-iso iso) (parse-iso start)))
                      [iso start] [start iso])]
        (cond-> (assoc state :date-picker/value {:start lo :end hi}
                       :date-picker/focused-iso iso)
          (not inline?) (assoc :date-picker/open? false))))))

(defn select-date
  "Selects ISO date in :single or :range mode respecting bounds."
  [state iso props]
  (if-not (in-bounds? iso (:date-picker/min props) (:date-picker/max props))
    state
    (let [inline? (boolean (:date-picker/inline? props))]
      (if (= :range (:date-picker/mode state))
        (select-range state iso inline?)
        (cond-> (assoc state :date-picker/value iso
                       :date-picker/focused-iso iso)
          (not inline?) (assoc :date-picker/open? false))))))

(defn- week-offset
  [date week-start end?]
  (let [dow (day-of-week date)
        idx (if (= :sun week-start) dow (mod (dec dow) 7))]
    (if end? (- 6 idx) (- idx))))

(defn- nav-target-date
  [state cur key-name shift?]
  (let [ws (:date-picker/week-start state)]
    (case key-name
      "ArrowLeft" (add-days cur -1)
      "ArrowRight" (add-days cur 1)
      "ArrowUp" (add-days cur -7)
      "ArrowDown" (add-days cur 7)
      "Home" (add-days cur (week-offset cur ws false))
      "End" (add-days cur (week-offset cur ws true))
      "PageUp" (add-months cur (if shift? -12 -1))
      "PageDown" (add-months cur (if shift? 12 1))
      nil)))

(defn- grid-cur-date
  [state]
  (or (parse-iso (:date-picker/focused-iso state))
      {:year (:date-picker/view-year state)
       :month (:date-picker/view-month state) :day 1}))

(defn on-grid-key-down
  "Pure keyboard handler for calendar grid navigation and selection."
  [state key-evt props]
  (let [k (if (string? key-evt) key-evt (:key key-evt))
        sh? (and (map? key-evt) (boolean (:shift? key-evt)))
        cur (grid-cur-date state)
        inline? (boolean (:date-picker/inline? props))]
    (cond
      (= "Escape" k)
      {:state (if inline? state (assoc state :date-picker/open? false))
       :prevent-default? true :restore-focus? (not inline?)}
      (#{"Enter" " "} k)
      {:state (select-date state (format-iso cur) props)
       :prevent-default? true :selected? true}
      :else
      (if-let [tgt (nav-target-date state cur k sh?)]
        {:state (set-focus-date state tgt) :prevent-default? true}
        {:state state :prevent-default? false}))))

(defn reconcile-external
  "Syncs controlled :date-picker/value when it changes."
  [state ext-val]
  (if (= ext-val (:date-picker/last-external state))
    state
    (let [s1 (assoc state :date-picker/value ext-val
                    :date-picker/last-external ext-val)
          iso (if (map? ext-val) (:start ext-val) ext-val)]
      (if-let [d (parse-iso iso)]
        (set-focus-date s1 d)
        s1))))

(defn- selected-cell?
  [state iso]
  (let [v (:date-picker/value state)]
    (if (= :range (:date-picker/mode state))
      (boolean (or (= iso (:start v)) (= iso (:end v))))
      (= iso v))))

(defn- in-range?
  [state iso]
  (when (= :range (:date-picker/mode state))
    (let [{:keys [start end]} (:date-picker/value state)]
      (when (and start end)
        (let [d (parse-iso iso)
              s (parse-iso start)
              e (parse-iso end)]
          (boolean (and d s e
                        (>= (compare-dates d s) 0)
                        (<= (compare-dates d e) 0))))))))

(defn build-day-attrs
  "Builds ARIA gridcell attrs for a calendar day cell."
  [state cell props]
  (let [iso (:iso cell)
        disabled? (not (in-bounds? iso (:date-picker/min props)
                                   (:date-picker/max props)))
        sel? (selected-cell? state iso)
        foc? (= iso (:date-picker/focused-iso state))
        rng? (boolean (in-range? state iso))]
    (cond-> {:role "gridcell"
             :type "button"
             :aria-selected (boolean sel?)
             :aria-label iso
             :tab-index (if foc? 0 -1)
             :disabled disabled?
             :data-in-month (if (:in-month? cell) "true" "false")
             :data-in-range (if rng? "true" "false")
             :data-state (cond disabled? "disabled" sel? "selected"
                               rng? "in-range" foc? "focused" :else "idle")}
      disabled? (assoc :aria-disabled "true"))))

(defn valid-state?
  "Validates a state map against DatePickerState."
  [state]
  (m/validate DatePickerState state))
