(ns cljs-components.headless.overlays-test
  "Unit and PBT tests for popover, menu, tooltip, toast, and combobox."
  (:require [cljs-components.headless.combobox :as cb]
            [cljs-components.headless.menu :as menu]
            [cljs-components.headless.popover :as pop]
            [cljs-components.headless.toast :as toast]
            [cljs-components.headless.tooltip :as tip]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]))

(def ^:private sample-menu-items
  [{:item/id :new :item/label "New File"}
   {:item/id :sep1 :item/kind :separator}
   {:item/id :open :item/label "Open"}
   {:item/id :disabled :item/label "Disabled" :item/disabled? true}
   {:item/id :save :item/label "Save"}
   {:item/id :save-as :item/label "Save As"}])

(deftest popover-aria-and-escape-test
  (testing "aria-expanded, aria-controls, popover=auto, Escape focus restore"
    (let [s0 (pop/init-state {:popover/id "pop1" :popover/placement :end})
          t0 (pop/build-trigger-attrs s0 {})
          c0 (pop/build-content-attrs s0 {})
          s1 (pop/open-popover s0)
          t1 (pop/build-trigger-attrs s1 {})
          c1 (pop/build-content-attrs s1 {})
          esc (pop/on-key-down s1 "Escape")
          out (pop/on-outside-interact s1)
          s-man (pop/init-state {:popover/id "pop2"
                                 :popover/open? true
                                 :popover/light-dismiss? false})]
      (is (pop/valid-state? s0))
      (is (false? (:aria-expanded t0)))
      (is (= (:aria-controls t0) (:id c0)))
      (is (= "auto" (:popover c0)))
      (is (= "end" (:data-placement c0)))
      (is (true? (:aria-expanded t1)))
      (is (nil? (:hidden c1)))
      (is (true? (:close? esc)))
      (is (true? (:restore-focus? esc)))
      (is (false? (:popover/open? (:state esc))))
      (is (true? (:close? out)))
      (is (= "manual" (:popover (pop/build-content-attrs s-man {}))))
      (is (false? (:close? (pop/on-outside-interact s-man)))))))

(deftest menu-roving-typeahead-and-escape-test
  (testing "skips separators and disabled items, supports typeahead & Escape"
    (let [s0 (menu/init-state {:menu/id "m1"})
          r-open (menu/on-trigger-key-down s0 sample-menu-items "ArrowDown")
          s1 (:state r-open)
          r-dn (menu/on-menu-key-down s1 sample-menu-items "ArrowDown")
          r-dn2 (menu/on-menu-key-down (:state r-dn) sample-menu-items
                                       "ArrowDown")
          r-end (menu/on-menu-key-down s1 sample-menu-items "End")
          r-ta (menu/on-menu-key-down s1 sample-menu-items "s" 100)
          r-ta2 (menu/on-menu-key-down (:state r-ta) sample-menu-items "s" 200)
          r-sel (menu/on-menu-key-down (:state r-dn) sample-menu-items "Enter")
          r-esc (menu/on-menu-key-down s1 sample-menu-items "Escape")]
      (is (menu/valid-state? s0))
      (is (= :new (:menu/active-id s1)))
      (is (= :open (:menu/active-id (:state r-dn))))
      (is (= :save (:menu/active-id (:state r-dn2))))
      (is (= :save-as (:menu/active-id (:state r-end))))
      (is (= :save (:menu/active-id (:state r-ta))))
      (is (= :save-as (:menu/active-id (:state r-ta2))))
      (is (= :select (:action r-sel)))
      (is (= :open (:item/id (:item r-sel))))
      (is (true? (:restore-focus? r-sel)))
      (is (= :close (:action r-esc)))
      (is (true? (:restore-focus? r-esc)))
      (is (= "separator" (:role (menu/build-item-attrs
                                 s1 {:item/id :s :item/kind :separator}))))
      (is (= "menuitem" (:role (menu/build-item-attrs
                                s1 (first sample-menu-items))))))))

(deftest tooltip-wcag-1413-test
  (testing "delays, hoverable content, focus/blur, and Escape dismiss"
    (let [s0 (tip/init-state {:tooltip/id "t1"
                              :tooltip/open-delay-ms 200
                              :tooltip/close-delay-ms 100})
          r-ent (tip/on-trigger-enter s0)
          r-open (tip/on-open-timer (:state r-ent))
          r-lv (tip/on-trigger-leave (:state r-open))
          r-ce (tip/on-content-enter (:state r-lv))
          r-ct (tip/on-close-timer (:state r-ce))
          r-esc (tip/on-escape (:state r-ce))
          ta (tip/build-trigger-attrs (:state r-open) {})
          ca (tip/build-content-attrs (:state r-open) {})]
      (is (tip/valid-state? s0))
      (is (= [[:fx/cancel-close] [:fx/schedule-open 200]] (:effects r-ent)))
      (is (true? (:tooltip/open? (:state r-open))))
      (is (= (:aria-describedby ta) (:id ca)))
      (is (= "tooltip" (:role ca)))
      (is (= [[:fx/cancel-close]] (:effects r-ce)))
      (is (true? (:tooltip/open? (:state r-ct))))
      (is (false? (:tooltip/open? (:state r-esc))))
      (is (true? (:tooltip/dismissed? (:state r-esc)))))))

(deftest toast-fifo-roles-and-pause-test
  (testing "bounded FIFO queue, danger role=alert, pause/resume timers"
    (let [s0 (toast/init-state {:toast/max-toasts 2
                                :toast/default-duration-ms 3000})
          r1 (toast/enqueue s0 {:toast/id 1 :toast/tone :info})
          r2 (toast/enqueue (:state r1) {:toast/id 2 :toast/tone :success})
          r3 (toast/enqueue (:state r2) {:toast/id 3 :toast/tone :danger})
          rp (toast/pause (:state r3) 3)
          rr (toast/resume (:state rp) 3)
          rc (toast/clear (:state rr))]
      (is (toast/valid-state? s0))
      (is (= [2 3] (mapv :toast/id (:toast/items (:state r3)))))
      (is (some #(= [:fx/cancel-timer 1] %) (:effects r3)))
      (is (= "status" (toast/toast-role :info)))
      (is (= "status" (toast/toast-role :success)))
      (is (= "status" (toast/toast-role :warning)))
      (is (= "alert" (toast/toast-role :danger)))
      (is (= [[:fx/cancel-timer 3]] (:effects rp)))
      (is (= [[:fx/schedule-timer 3 3000]] (:effects rr)))
      (is (empty? (:toast/items (:state rc)))))))

(def ^:private fruit-opts
  [{:value :apple :label "Apple"}
   {:value :apricot :label "Apricot" :disabled true}
   {:value :banana :label "Banana"}
   {:value :cherry :label "Cherry"}])

(deftest combobox-ime-and-modes-test
  (testing "IME composition gates filter/commit; strict reverts on blur"
    (let [s0 (cb/init-state {:combobox/id "cb1"
                             :combobox/options fruit-opts})
          s-comp (cb/on-composition-start s0)
          r-mid (cb/on-input-change s-comp "ap" fruit-opts {})
          r-ime-enter (cb/on-key-down (:state r-mid) {:key "Enter"}
                                      fruit-opts {})
          r-end (cb/on-composition-end (:state r-mid) "ap" fruit-opts {})
          r-sel (cb/on-key-down (:state r-end) {:key "Enter"} fruit-opts {})
          r-blur (cb/on-blur (:state (cb/on-input-change
                                      (:state r-sel) "zzz" fruit-opts {}))
                             fruit-opts {})
          ia (cb/build-input-attrs (:state r-end) {})]
      (is (cb/valid-state? s0))
      (is (true? (:input/composing? (:state r-mid))))
      (is (false? (:combobox/open? (:state r-mid))))
      (is (empty? (:effects r-ime-enter)))
      (is (true? (:combobox/open? (:state r-end))))
      (is (= "combobox" (:role ia)))
      (is (= "list" (:aria-autocomplete ia)))
      (is (= :apple (:combobox/selected-value (:state r-sel))))
      (is (= "Apple" (:input/draft (:state r-sel))))
      (is (= "Apple" (:input/draft (:state r-blur)))))))

(defspec popover-open-close-toggle-invariant 50
  (prop/for-all [open? gen/boolean
                 pl (gen/elements [:top :bottom :start :end :invalid])]
    (let [s0 (pop/init-state {:popover/open? open? :popover/placement pl})
          t1 (pop/toggle-popover s0)
          t2 (pop/toggle-popover t1)]
      (and (pop/valid-state? s0)
           (= (:popover/open? s0) (:popover/open? t2))
           (not= (:popover/open? s0) (:popover/open? t1))))))

(defspec menu-active-always-selectable 50
  (prop/for-all [keys (gen/vector (gen/elements ["ArrowDown" "ArrowUp"
                                                 "Home" "End"]) 1 20)]
    (let [enabled (set (menu/enabled-ids sample-menu-items))
          s0 (menu/open-menu (menu/init-state {:menu/id "m"})
                             sample-menu-items :first)
          sf (reduce (fn [s k]
                       (:state (menu/on-menu-key-down s sample-menu-items k)))
                     s0 keys)]
      (and (menu/valid-state? sf)
           (contains? enabled (:menu/active-id sf))))))

(defspec toast-queue-bounded-fifo 50
  (prop/for-all [max-n (gen/choose 1 6)
                 ids (gen/vector-distinct gen/small-integer
                                          {:min-elements 1 :max-elements 15})]
    (let [s0 (toast/init-state {:toast/max-toasts max-n})
          sf (reduce (fn [s id]
                       (:state (toast/enqueue s {:toast/id id
                                                 :toast/tone :info})))
                     s0 ids)
          expected (vec (take-last max-n ids))]
      (and (toast/valid-state? sf)
           (<= (count (:toast/items sf)) max-n)
           (= expected (mapv :toast/id (:toast/items sf)))))))

(defspec tooltip-escape-always-closes 50
  (prop/for-all [hov? gen/boolean
                 foc? gen/boolean
                 delay (gen/choose 0 500)]
    (let [s0 (assoc (tip/init-state {:tooltip/open-delay-ms delay})
                    :tooltip/trigger-hovered? hov?
                    :tooltip/focused? foc?
                    :tooltip/open? (or hov? foc?))
          esc (:state (tip/on-escape s0))]
      (and (tip/valid-state? esc)
           (false? (:tooltip/open? esc))
           (true? (:tooltip/dismissed? esc))))))

(defspec combobox-free-solo-preserves-draft 50
  (prop/for-all [draft gen/string-ascii]
    (let [s0 (cb/init-state {:combobox/id "fs"
                             :combobox/selection-mode :free-solo
                             :combobox/options fruit-opts})
          r1 (cb/on-input-change s0 draft fruit-opts {})
          rb (cb/on-blur (:state r1) fruit-opts {})]
      (and (cb/valid-state? (:state rb))
           (= draft (:input/draft (:state rb)))
           (= draft (:combobox/selected-value (:state rb)))))))

(deftest combobox-ime-pending-external-and-pd-test
  (testing "stashed external value applies on cancel; :prevent-default? set"
    (let [s0 (cb/init-state {:combobox/id "cb-ime"
                             :combobox/value :apple
                             :combobox/options fruit-opts})
          s-comp (cb/on-composition-start s0)
          s-ext (cb/reconcile-external s-comp :banana fruit-opts)
          s-cancel (:state (cb/on-composition-end s-ext "Apple" fruit-opts {}))
          s-typed (:state (cb/on-composition-end s-ext "ch" fruit-opts {}))
          r-arr (cb/on-key-down s0 {:key "ArrowDown"} fruit-opts {})
          r-chr (cb/on-key-down s0 {:key "a"} fruit-opts {})
          r-ime (cb/on-key-down s-comp {:key "Enter"} fruit-opts {})]
      (is (true? (:input/pending-external? s-ext)))
      (is (= :banana (:combobox/selected-value s-cancel)))
      (is (= "Banana" (:input/draft s-cancel)))
      (is (nil? (:input/pending-external? s-cancel)))
      (is (= "ch" (:input/draft s-typed)))
      (is (nil? (:input/pending-external? s-typed)))
      (is (true? (:prevent-default? r-arr)))
      (is (false? (:prevent-default? r-chr)))
      (is (false? (:prevent-default? r-ime))))))

(deftest toast-item-escape-dismiss-test
  (testing "bare Escape dismisses toast item; modified or other keys ignored"
    (let [ok (toast/on-item-key-down :t1 {:key "Escape"})
          ok-str (toast/on-item-key-down :t1 "Escape")
          sh (toast/on-item-key-down :t1 {:key "Escape" :shift? true})
          ct (toast/on-item-key-down :t1 {:key "Escape" :ctrl? true})
          mt (toast/on-item-key-down :t1 {:key "Escape" :meta? true})
          al (toast/on-item-key-down :t1 {:key "Escape" :alt? true})
          ot (toast/on-item-key-down :t1 {:key "Enter"})]
      (is (true? (:dismiss? ok)))
      (is (= :t1 (:toast-id ok)))
      (is (true? (:prevent-default? ok)))
      (is (true? (:dismiss? ok-str)))
      (is (every? #(false? (:dismiss? %)) [sh ct mt al ot])))))

(defspec combobox-pending-external-invariant 50
  (prop/for-all [opt (gen/elements fruit-opts)]
    (let [s0 (cb/init-state {:combobox/id "cb-pbt"
                             :combobox/value :apple
                             :combobox/options fruit-opts})
          s-comp (cb/on-composition-start s0)
          s-ext (cb/reconcile-external s-comp (:value opt) fruit-opts)
          res (cb/on-composition-end s-ext "Apple" fruit-opts {})
          sf (:state res)]
      (and (cb/valid-state? sf)
           (false? (:input/composing? sf))
           (= (:value opt) (:combobox/selected-value sf))
           (= (:label opt) (:input/draft sf))))))
