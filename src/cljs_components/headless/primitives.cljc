(ns cljs-components.headless.primitives
  "Pure .cljc attribute and metric builders for button, alert, progress."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def AlertTone
  "Supported semantic alert tones."
  [:enum :info :success :warning :danger])

(def ProgressMetrics
  "Malli schema for normalized progress bar metrics."
  [:map
   [:value number?]
   [:max number?]
   [:pct [:int {:min 0 :max 100}]]])

(defn button-attrs
  "Builds accessible <button> attribute map with safe default :type."
  [{:keys [id type disabled aria-label aria-pressed title]}]
  (let [base {:type (or type "button")
              :disabled (boolean disabled)}]
    (cond-> base
      id (assoc :id id)
      (boolean? aria-pressed) (assoc :aria-pressed aria-pressed)
      aria-label (assoc :aria-label aria-label)
      title (assoc :title title))))

(defn help-link-attrs
  "Builds accessible external help link attributes."
  [{:keys [href title aria-label id]}]
  (let [t (or title "Help")
        lbl (or aria-label (str t " (opens in new tab)"))]
    (cond-> {:href (or href "#")
             :target "_blank"
             :rel "noopener noreferrer"
             :title t
             :aria-label lbl}
      id (assoc :id id))))

(defn alert-attrs
  "Builds ARIA live role and data-tone attributes for an alert/callout."
  [props]
  (let [tone (or (:alert/tone props) :info)
        role (if (#{:danger :warning} tone) "alert" "status")]
    (cond-> {:role role
             :data-tone (name tone)}
      (:alert/id props) (assoc :id (:alert/id props)))))

(defn progress-metrics
  "Clamps progress value to [0, max] and computes rounded integer pct."
  [props]
  (let [raw-val (or (:progress/value props) (:progress/completed props) 0)
        raw-max (or (:progress/max props) (:progress/total props) 100)]
    (if (not (and (number? raw-max) (pos? raw-max)))
      {:value 0 :max 100 :pct 0}
      (let [v (if (number? raw-val) raw-val 0)
            clamped (max 0 (min raw-max v))
            pct (int (Math/round (* 100.0 (/ (double clamped)
                                             (double raw-max)))))]
        {:value clamped
         :max raw-max
         :pct (max 0 (min 100 pct))}))))

(defn progress-attrs
  "Builds WAI-ARIA progressbar attributes from normalized progress metrics."
  [props]
  (let [{:keys [value max pct]} (progress-metrics props)
        lbl (:progress/label props)]
    (cond-> {:role "progressbar"
             :aria-valuemin 0
             :aria-valuemax max
             :aria-valuenow value
             :aria-valuetext (str pct "%")}
      (:progress/id props) (assoc :id (:progress/id props))
      (and lbl (not (str/blank? lbl))) (assoc :aria-label lbl))))

(defn valid-progress-metrics?
  "Validates a metrics map against ProgressMetrics."
  [metrics]
  (m/validate ProgressMetrics metrics))
