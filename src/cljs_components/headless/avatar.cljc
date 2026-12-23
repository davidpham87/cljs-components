(ns cljs-components.headless.avatar
  "Pure .cljc avatar initials extraction, state attrs, and Malli schema."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def AvatarMeta
  "Open Malli schema for normalized avatar display metadata."
  [:map {:closed false}
   [:avatar/size [:enum :xs :sm :md :lg]]
   [:avatar/shape [:enum :circle :square]]
   [:avatar/status [:maybe [:enum :online :offline :busy :away]]]
   [:avatar/initials :string]])

(defn initials
  "Extracts 1-2 uppercase initials from a full name string."
  [full-name]
  (let [cleaned (str/trim (str (or full-name "")))]
    (if (str/blank? cleaned)
      "?"
      (let [parts (str/split cleaned #"\s+")]
        (if (= 1 (count parts))
          (str/upper-case (subs (first parts) 0 1))
          (str/upper-case
           (str (subs (first parts) 0 1)
                (subs (peek parts) 0 1))))))))

(defn normalize-props
  "Normalizes avatar size, shape, status, and fallback initials."
  [props]
  (let [sz (if (#{:xs :sm :md :lg} (:avatar/size props))
             (:avatar/size props) :md)
        sh (if (= :square (:avatar/shape props)) :square :circle)
        st (when (#{:online :offline :busy :away} (:avatar/status props))
             (:avatar/status props))
        fb (or (:avatar/fallback props)
               (initials (or (:avatar/name props) (:avatar/alt props))))]
    {:avatar/size sz
     :avatar/shape sh
     :avatar/status st
     :avatar/initials (str fb)}))

(defn build-root-attrs
  "Builds container attributes carrying data-size, data-shape, data-state."
  [meta-map img-ok?]
  (cond-> {:data-size (name (:avatar/size meta-map))
           :data-shape (name (:avatar/shape meta-map))
           :data-state (if img-ok? "image" "fallback")}
    (:avatar/status meta-map)
    (assoc :data-status (name (:avatar/status meta-map)))))

(defn build-status-attrs
  "Builds accessible status indicator attributes."
  [status]
  (let [lbl (name status)]
    {:data-status lbl
     :role "img"
     :aria-label (str "Status: " lbl)}))

(defn valid-meta?
  "Validates a metadata map against AvatarMeta."
  [m]
  (m/validate AvatarMeta m))
