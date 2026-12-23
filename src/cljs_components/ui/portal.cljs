(ns cljs-components.ui.portal
  "Keyed React portal target and sender (zero global collisions)."
  (:require ["react" :as react]
            ["react-dom" :as rdom]
            [reagent.core :as r]))

(defonce ^:private targets (r/atom {}))

(defn target-node
  "Returns the mounted DOM node registered for target-id, or nil."
  [target-id]
  (get @targets target-id))

(defn- register-target!
  [target-id el]
  (when (some? el)
    (swap! targets (fn [m]
                     (if (identical? (get m target-id) el)
                       m
                       (assoc m target-id el))))))

(defn- unregister-target!
  [target-id el]
  (when (some? el)
    (swap! targets (fn [m]
                     (if (identical? (get m target-id) el)
                       (dissoc m target-id)
                       m)))))

(defn- resolve-portal-id
  [props]
  (or (:portal/id props) (:id props) :default))

(defn- portal-dom-attrs
  [props target-id el-ref]
  (let [clean (dissoc props :portal/id)
        dom-id (or (:id clean)
                   (when (keyword? target-id)
                     (str "cc-portal-" (name target-id)))
                   (str target-id))
        tag-str (if (keyword? target-id) (name target-id) (str target-id))]
    (assoc clean :id dom-id :data-portal-target tag-str :ref el-ref)))

(defn- portal-target-inner
  [{:keys [props children]}]
  (let [el-ref (react/useRef nil)
        target-id (resolve-portal-id props)]
    (react/useEffect
     (fn []
       (let [el (.-current el-ref)]
         (register-target! target-id el)
         #(unregister-target! target-id el)))
     #js [target-id])
    (into [:div (portal-dom-attrs props target-id el-ref)] children)))

(defn portal-target
  "Renders a keyed DOM mount node registered for portal-to senders."
  [props & children]
  [:f> portal-target-inner {:props props :children children}])

(defn portal-to
  "Renders children into the mounted portal-target registered at target-id."
  [target-id & children]
  (when-let [el (get @targets target-id)]
    (rdom/createPortal
     (r/as-element (into [:<>] children))
     el)))
