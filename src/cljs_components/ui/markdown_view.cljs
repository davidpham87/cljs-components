(ns cljs-components.ui.markdown-view
  "Thin Reagent renderer turning headless.markdown AST into safe Hiccup."
  (:require [cljs-components.headless.markdown :as md]
            [cljs-components.style.core :as style]
            [cljs-components.ui.code-view :as code-view]))

(defn- with-key
  [idx el]
  (if (vector? el) (with-meta el {:key idx}) el))

(defn- render-inline-node
  [slots idx node]
  (if (string? node)
    node
    (with-key idx
      (case (:type node)
        :code [:code (style/slot-attrs slots :code-inline) (:text node)]
        :strong [:strong (:text node)]
        :em [:em (:text node)]
        :link (if-let [href (:href node)]
                [:a (style/slot-attrs slots :link nil
                                      {:href href :rel "noopener noreferrer"})
                 (:label node)]
                [:span (:label node)])
        (str node)))))

(defn- render-inlines
  [slots nodes]
  (doall (map-indexed #(render-inline-node slots %1 %2) nodes)))

(defn- lang->format
  [lang]
  (case (or lang "")
    ("clj" "cljs" "cljc" "clojure" "edn") :edn
    ("json") :json
    ("yaml" "yml") :yaml
    ("html" "xml" "svg") :html
    ("md" "markdown") :markdown
    ("tex" "latex") :latex
    :plain))

(defn- render-table
  [slots {:keys [header rows]}]
  [:table (style/slot-attrs slots :table)
   [:thead
    [:tr
     (map-indexed (fn [i cell]
                    ^{:key i}
                    [:th (style/slot-attrs slots :th nil {:scope "col"})
                     (render-inlines slots cell)])
                  header)]]
   [:tbody
    (map-indexed (fn [ri row]
                   ^{:key ri}
                   [:tr
                    (map-indexed (fn [ci cell]
                                   ^{:key ci}
                                   [:td (style/slot-attrs slots :td)
                                    (render-inlines slots cell)])
                                 row)])
                 rows)]])

(defn- heading-tag
  [lvl]
  (case (long (or lvl 1))
    1 :h1 2 :h2 3 :h3 4 :h4 5 :h5 6 :h6 :h2))

(defn- render-list
  [slots tag list-kind items]
  (into [tag (style/slot-attrs slots :list {:data-list list-kind})]
        (map-indexed (fn [i it]
                       ^{:key i}
                       [:li (style/slot-attrs slots :list-item)
                        (render-inlines slots it)])
                     items)))

(defn- render-code-block
  [slots props node]
  [:div (style/slot-attrs slots :code-block)
   [code-view/code-pre
    {:code/format (lang->format (:lang node))
     :code/text (:code node)
     :skin (:skin props)}]])

(defn- render-block
  [slots props idx {:keys [type] :as node}]
  (with-key idx
    (case type
      :heading [(heading-tag (:level node))
                (style/slot-attrs slots :heading
                                  {:data-level (str (:level node))})
                (render-inlines slots (:children node))]
      :paragraph [:p (style/slot-attrs slots :paragraph)
                  (render-inlines slots (:children node))]
      :code-block (render-code-block slots props node)
      :blockquote [:blockquote (style/slot-attrs slots :blockquote)
                   (render-inlines slots (:children node))]
      :ul (render-list slots :ul "unordered" (:items node))
      :ol (render-list slots :ol "ordered" (:items node))
      :hr [:hr (style/slot-attrs slots :hr)]
      :table (render-table slots node)
      nil)))

(defn markdown-view
  "Renders Markdown safely to Hiccup with zero dangerouslySetInnerHTML."
  [props]
  (let [src (or (:markdown/text props) (:content props) "")
        blocks (md/parse-blocks src)
        slots (style/resolve-slots props :markdown-view
                                   {:count (count blocks)})]
    (into [:article (style/slot-attrs slots :root {:data-state "ready"})]
          (map-indexed #(render-block slots props %1 %2) blocks))))
