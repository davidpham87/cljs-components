(ns cljs-components.rf.state
  "Unified read-only Re-frame subscriptions to retrieve any component's state
  or extracted value by a single key (with optional slice disambiguation)."
  (:require [cljs-components.headless.choices :as ch]
            [re-frame.core :as rf]))

(rf/reg-sub
 ::state
 (fn [db [_ a b]]
   (if (some? b)
     (ch/lookup-state db a b)
     (ch/lookup-state db a))))

(rf/reg-sub
 ::value
 (fn [db [_ a b]]
   (if (some? b)
     (ch/lookup-value db a b)
     (ch/lookup-value db a))))

(rf/reg-sub
 ::expanded
 (fn [db [_ a b]]
   (if (some? b)
     (ch/lookup-expanded db a b)
     (ch/lookup-expanded db a))))

(rf/reg-sub
 ::values
 (fn [db [_ specs]]
   (ch/lookup-values db specs)))
