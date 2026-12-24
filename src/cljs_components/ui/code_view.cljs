(ns cljs-components.ui.code-view
  "Thin Reagent read-only syntax-highlighted code block component."
  (:require [cljs-components.headless.syntax :as syntax]
            [cljs-components.style.core :as style]))

(def ^:private token-color-vars
  {:keyword "var(--syntax-keyword)"
   :key "var(--syntax-key)"
   :string "var(--syntax-string)"
   :number "var(--syntax-number)"
   :boolean "var(--syntax-boolean)"
   :comment "var(--syntax-comment)"
   :tag "var(--syntax-tag)"
   :special "var(--syntax-tag)"
   :bracket "var(--syntax-bracket)"
   :punctuation "var(--syntax-comment)"
   :symbol "var(--cc-text-primary)"
   :whitespace "inherit"
   :plain "var(--cc-text-primary)"})

(defn- token-style
  [ttype]
  (let [col (get token-color-vars ttype "var(--cc-text-primary)")]
    (cond-> {:color col}
      (#{:keyword :key :boolean :special} ttype)
      (assoc :fontWeight "600"))))

(defn highlighted-code
  "Returns a <code> Hiccup vector with lossless syntax token spans."
  ([text] (highlighted-code :edn text nil nil))
  ([fmt text tokenizer slots]
   (let [src (or text "")
         tokens (if tokenizer (tokenizer src) (syntax/tokenize fmt src))]
     (into [:code (style/slot-attrs (or slots {}) :code)]
           (map-indexed
            (fn [idx {:tok/keys [type text]}]
              (if (= :whitespace type)
                text
                ^{:key idx}
                [:span {:data-token (name type)
                        :style (token-style type)}
                 text]))
            tokens)))))

(defn code-pre
  "Renders an accessible scrollable <pre> region with colored tokens."
  [props]
  (let [{fmt :code/format text :code/text tokenizer :code/tokenizer
         :keys [content aria-label] :as p} (or props {})
        slots (style/resolve-slots p :code-view {})
        pre-attrs {:tab-index 0 :role "region"
                   :aria-label (or aria-label "Code block")}]
    [:pre (style/slot-attrs slots :root {:data-state "idle"} pre-attrs)
     (highlighted-code (or fmt :edn) (or text content "") tokenizer slots)]))
