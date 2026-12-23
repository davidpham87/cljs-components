(ns cljs-components.style.core
  "Open style-as-data slot resolver powered by multimethod dispatch."
  (:require [clojure.string :as str]
            [malli.core :as m]))

(def SkinSlotMap
  "Malli schema mapping semantic slot keywords to class strings."
  [:map-of :keyword :string])

(defn join-classes
  "Joins non-blank class strings with a single space."
  [& parts]
  (->> parts
       (remove #(or (nil? %) (str/blank? (str %))))
       (map #(str/trim (str %)))
       (str/join " ")))

(defmulti resolve-skin
  "Returns a map of {slot-kw class-string} for a skin, component, and state."
  (fn [skin-id component-id _state]
    [skin-id component-id]))

(defmethod resolve-skin :default
  [_ _ _]
  {})

(defn merge-slots
  "Combines base skin slots with caller overrides (:merge or :replace)."
  ([base overrides]
   (merge-slots base overrides :merge))
  ([base overrides mode]
   (let [ov (or overrides {})]
     (if (= mode :replace)
       (merge base ov)
       (reduce-kv (fn [acc slot extra]
                    (update acc slot #(join-classes % extra)))
                  (or base {})
                  ov)))))

(defn merge-root-class
  "Appends root-class to the specified root-slot key (default :root)."
  ([slots root-class]
   (merge-root-class slots :root root-class))
  ([slots root-slot class-str]
   (let [target (or root-slot :root)
         combined (join-classes (get slots target) class-str)]
     (cond-> (or slots {})
       (not (str/blank? combined)) (assoc target combined)))))

(defn resolve-slots
  "Resolves skin slots, merging :slots overrides and root :class.
  Optional root-slot (default :root) targets non-:root containers."
  ([props component-id state]
   (resolve-slots props component-id state :root))
  ([props component-id state root-slot]
   (let [skin-id (or (:skin props) :unstyled)
         mode (or (:slot-mode props) :merge)
         base (resolve-skin skin-id component-id state)
         merged (merge-slots base (:slots props) mode)]
     (merge-root-class merged root-slot (:class props)))))

(defn slot-attrs
  "Builds Hiccup attrs with :data-slot, resolved :class, and state attrs."
  ([slots slot-kw]
   (slot-attrs slots slot-kw nil nil))
  ([slots slot-kw state-attrs]
   (slot-attrs slots slot-kw state-attrs nil))
  ([slots slot-kw state-attrs extra-attrs]
   (let [cls (get slots slot-kw "")
         base {:data-slot (name slot-kw)}]
     (cond-> (merge base state-attrs extra-attrs)
       (not (str/blank? cls)) (assoc :class cls)))))

(defn valid-slot-map?
  "Validates a slot class map against SkinSlotMap."
  [m]
  (m/validate SkinSlotMap m))
