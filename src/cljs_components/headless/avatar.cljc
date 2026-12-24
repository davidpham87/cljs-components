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
  [{:avatar/keys [size shape status fallback alt] av-name :avatar/name}]
  (let [sz (if (#{:xs :sm :md :lg} size) size :md)
        sh (if (= :square shape) :square :circle)
        st (when (#{:online :offline :busy :away} status) status)
        fb (or fallback (initials (or av-name alt)))]
    {:avatar/size sz
     :avatar/shape sh
     :avatar/status st
     :avatar/initials (str fb)}))

(defn build-root-attrs
  "Builds container attributes carrying data-size, data-shape, data-state."
  [{:avatar/keys [size shape status]} img-ok?]
  (cond-> {:data-size (name size)
           :data-shape (name shape)
           :data-state (if img-ok? "image" "fallback")}
    status (assoc :data-status (name status))))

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
