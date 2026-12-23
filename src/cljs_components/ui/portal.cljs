(ns cljs-components.ui.portal
  "Keyed React portal target and sender (zero global collisions)."
  (:require ["react-dom" :as rdom]
            [reagent.core :as r]))

(defonce ^:private targets (r/atom {}))

(defn target-node
  "Returns the mounted DOM node registered for target-id, or nil."
  [target-id]
  (get @targets target-id))

(defn- register-target!
  [target-id el]
  (let [cur (get @targets target-id)]
    (cond
      (and el (not (identical? cur el)))
      (swap! targets assoc target-id el)
      (and (nil? el) (some? cur))
      (swap! targets dissoc target-id))))

(defn- resolve-portal-id
  [props]
  (or (:portal/id props) (:id props) :default))

(defn- portal-dom-attrs
  [props target-id ref-fn]
  (let [clean (dissoc props :portal/id)
        dom-id (or (:id clean)
                   (when (keyword? target-id)
                     (str "cc-portal-" (name target-id)))
                   (str target-id))
        tag-str (if (keyword? target-id) (name target-id) (str target-id))]
    (assoc clean :id dom-id :data-portal-target tag-str :ref ref-fn)))

(defn portal-target
  "Renders a keyed DOM mount node registered for portal-to senders."
  [props & children]
  (r/with-let [tid-atom (atom (resolve-portal-id props))
               el-atom (atom nil)
               ref-fn (fn [el]
                        (reset! el-atom el)
                        (register-target! @tid-atom el))]
    (let [target-id (resolve-portal-id props)
          prev-id @tid-atom]
      (when (not= prev-id target-id)
        (reset! tid-atom target-id)
        (register-target! prev-id nil)
        (when-let [el @el-atom]
          (register-target! target-id el)))
      (into [:div (portal-dom-attrs props target-id ref-fn)] children))
    (finally
      (register-target! @tid-atom nil))))

(defn portal-to
  "Renders children into the mounted portal-target registered at target-id."
  [target-id & children]
  (when-let [el (get @targets target-id)]
    (rdom/createPortal
     (r/as-element (into [:<>] children))
     el)))
