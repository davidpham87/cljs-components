(ns cljs-components.headless.primitives
  "Pure .cljc attribute and metric builders for Wave 2 UI primitives."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def AlertTone
  "Supported semantic alert tones."
  [:enum :info :success :warning :danger])

(def ProgressMetrics
  "Malli schema for normalized progress bar metrics."
  [:map
   [:value [:maybe number?]]
   [:max number?]
   [:pct [:maybe [:int {:min 0 :max 100}]]]
   [:indeterminate? {:optional true} :boolean]])

(defn button-attrs
  "Builds accessible <button> attribute map with safe default :type."
  [{:keys [id type disabled loading? aria-label aria-pressed aria-busy title]}]
  (let [busy? (or (boolean loading?) (boolean aria-busy))
        dis? (or (boolean disabled) (boolean loading?))
        base {:type (or type "button")
              :disabled dis?}]
    (cond-> base
      id (assoc :id id)
      busy? (assoc :aria-busy true)
      (boolean? aria-pressed) (assoc :aria-pressed aria-pressed)
      aria-label (assoc :aria-label aria-label)
      title (assoc :title title))))

(defn icon-button-attrs
  "Builds accessible icon-only <button> attributes (requires :aria-label)."
  [{:keys [id type disabled loading? aria-label aria-pressed aria-busy title]}]
  (let [base (button-attrs {:id id :type type :disabled disabled
                            :loading? loading? :aria-label aria-label
                            :aria-pressed aria-pressed :aria-busy aria-busy
                            :title title})]
    base))

(defn help-link-attrs
  "Builds accessible external help link attributes; omits :href if disabled."
  [{:keys [href title aria-label id disabled]}]
  (let [t (or title "Help")
        lbl (or aria-label (str t " (opens in new tab)"))]
    (if disabled
      (cond-> {:role "link"
               :aria-disabled "true"
               :tab-index -1
               :title t
               :aria-label lbl}
        id (assoc :id id))
      (cond-> {:href (or href "#")
               :target "_blank"
               :rel "noopener noreferrer"
               :title t
               :aria-label lbl}
        id (assoc :id id)))))

(defn divider-attrs
  "Builds semantic separator attributes for horizontal/vertical dividers."
  [{:keys [id orientation aria-label]}]
  (let [orient (if (= :vertical orientation) :vertical :horizontal)]
    (cond-> {:role "separator"
             :aria-orientation (name orient)}
      id (assoc :id id)
      aria-label (assoc :aria-label aria-label))))

(defn skip-link-attrs
  "Builds WCAG 2.4.1 skip-to-content anchor attributes."
  [{:keys [id href aria-label]}]
  (cond-> {:href (or href "#main-content")}
    id (assoc :id id)
    aria-label (assoc :aria-label aria-label)))

(defn spinner-attrs
  "Builds polite status live-region attributes for loading spinners."
  [{:keys [id label]}]
  (let [lbl (or label "Loading...")]
    (cond-> {:role "status"
             :aria-live "polite"}
      id (assoc :id id)
      (not (str/blank? lbl)) (assoc :aria-label lbl))))

(defn skeleton-attrs
  "Builds aria-hidden placeholder attributes for skeleton loaders."
  [{:keys [id]}]
  (cond-> {:aria-hidden "true"}
    id (assoc :id id)))

(defn alert-attrs
  "Builds ARIA live role and data-tone attributes for an alert/callout."
  [props]
  (let [tone (or (:alert/tone props) :info)
        role (if (#{:danger :warning} tone) "alert" "status")]
    (cond-> {:role role
             :data-tone (name tone)}
      (:alert/id props) (assoc :id (:alert/id props)))))

(defn- clamped-progress
  [raw-val safe-max]
  (let [v (if (number? raw-val) raw-val 0)
        clamped (max 0 (min safe-max v))
        pct (int (Math/round (* 100.0 (/ (double clamped)
                                         (double safe-max)))))]
    {:value clamped
     :max safe-max
     :pct (max 0 (min 100 pct))
     :indeterminate? false}))

(defn progress-metrics
  "Clamps progress value to [0, max]; nil value yields indeterminate metrics."
  [props]
  (let [raw-val (if (contains? props :progress/value)
                  (:progress/value props)
                  (:progress/completed props))
        raw-max (or (:progress/max props) (:progress/total props) 100)
        safe-max (if (and (number? raw-max) (pos? raw-max)) raw-max 100)]
    (cond
      (nil? raw-val) {:value nil :max safe-max :pct nil :indeterminate? true}
      (not (and (number? raw-max) (pos? raw-max)))
      {:value 0 :max 100 :pct 0 :indeterminate? false}
      :else (clamped-progress raw-val safe-max))))

(defn progress-attrs
  "Builds WAI-ARIA progressbar attrs; omits aria-valuenow when indeterminate."
  [props]
  (let [{:keys [value max pct indeterminate?]} (progress-metrics props)
        lbl (:progress/label props)
        vtxt (:progress/valuetext props)
        tone (:progress/tone props)]
    (cond-> {:role "progressbar"
             :aria-valuemin 0
             :aria-valuemax max}
      (not indeterminate?) (assoc :aria-valuenow value
                                  :aria-valuetext (or vtxt (str pct "%")))
      (and indeterminate? vtxt) (assoc :aria-valuetext vtxt)
      tone (assoc :data-tone (name tone))
      (:progress/id props) (assoc :id (:progress/id props))
      (and lbl (not (str/blank? lbl))) (assoc :aria-label lbl))))

(defn valid-progress-metrics?
  "Validates a metrics map against ProgressMetrics."
  [metrics]
  (m/validate ProgressMetrics metrics))
