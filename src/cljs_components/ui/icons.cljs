(ns cljs-components.ui.icons
  "Tree-shakeable 24x24 SVG icon components. Each icon is a standalone top-level
  defn with zero central registry map so Closure Compiler :advanced and ESM
  bundlers eliminate every unused icon automatically."
  (:require [cljs-components.headless.icon :as icon-hl]
            [cljs-components.style.core :as style]))

(defn svg-icon
  "Shared SVG shell composing headless attrs and resolved :icon skin class."
  [props & children]
  (let [p (or props {})
        slots (style/resolve-slots p :icon p :icon)
        base (icon-hl/build-svg-attrs p)
        attrs (style/slot-attrs slots :icon nil (dissoc base :data-slot))]
    (into [:svg attrs] children)))

(defn menu
  "Three-line menu icon."
  ([] (menu nil))
  ([props]
   (svg-icon props
             [:line {:x1 "4" :y1 "6" :x2 "20" :y2 "6"}]
             [:line {:x1 "4" :y1 "12" :x2 "20" :y2 "12"}]
             [:line {:x1 "4" :y1 "18" :x2 "20" :y2 "18"}])))

(defn x
  "Close / dismiss cross icon."
  ([] (x nil))
  ([props]
   (svg-icon props
             [:path {:d "M18 6 6 18"}]
             [:path {:d "m6 6 12 12"}])))

(defn chevron-right
  "Right-pointing chevron icon."
  ([] (chevron-right nil))
  ([props]
   (svg-icon props [:path {:d "m9 18 6-6-6-6"}])))

(defn chevron-down
  "Down-pointing chevron icon."
  ([] (chevron-down nil))
  ([props]
   (svg-icon props [:path {:d "m6 9 6 6 6-6"}])))

(defn chevron-left
  "Left-pointing chevron icon."
  ([] (chevron-left nil))
  ([props]
   (svg-icon props [:path {:d "m15 18-6-6 6-6"}])))

(defn chevron-up
  "Up-pointing chevron icon."
  ([] (chevron-up nil))
  ([props]
   (svg-icon props [:path {:d "m18 15-6-6-6 6"}])))

(defn check
  "Checkmark icon."
  ([] (check nil))
  ([props]
   (svg-icon props [:path {:d "M20 6 9 17l-5-5"}])))

(defn minus
  "Minus / indeterminate dash icon."
  ([] (minus nil))
  ([props]
   (svg-icon props [:path {:d "M5 12h14"}])))

(defn plus
  "Plus / add icon."
  ([] (plus nil))
  ([props]
   (svg-icon props
             [:path {:d "M5 12h14"}]
             [:path {:d "M12 5v14"}])))

(defn search
  "Magnifying glass search icon."
  ([] (search nil))
  ([props]
   (svg-icon props
             [:circle {:cx "11" :cy "11" :r "8"}]
             [:path {:d "m21 21-4.3-4.3"}])))

(defn copy
  "Clipboard copy icon."
  ([] (copy nil))
  ([props]
   (svg-icon props
             [:rect {:width "14" :height "14" :x "8" :y "8" :rx "2"}]
             [:path {:d (str "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10"
                             "c1.1 0 2 .9 2 2")}])))

(defn sun
  "Light theme sun icon."
  ([] (sun nil))
  ([props]
   (svg-icon props
             [:circle {:cx "12" :cy "12" :r "4"}]
             [:path {:d (str "M12 2v2m0 16v2M4.93 4.93l1.41 1.41"
                             "m11.32 11.32 1.41 1.41")}]
             [:path {:d (str "M2 12h2m16 0h2M6.34 17.66l-1.41 1.41"
                             "M19.07 4.93l-1.41 1.41")}])))

(defn moon
  "Dark theme crescent moon icon."
  ([] (moon nil))
  ([props]
   (svg-icon props
             [:path {:d "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"}])))

(defn monitor
  "System display monitor icon."
  ([] (monitor nil))
  ([props]
   (svg-icon props
             [:rect {:width "20" :height "14" :x "2" :y "3" :rx "2"}]
             [:line {:x1 "8" :y1 "21" :x2 "16" :y2 "21"}]
             [:line {:x1 "12" :y1 "17" :x2 "12" :y2 "21"}])))

(defn info
  "Information circle icon."
  ([] (info nil))
  ([props]
   (svg-icon props
             [:circle {:cx "12" :cy "12" :r "10"}]
             [:path {:d "M12 16v-4"}]
             [:path {:d "M12 8h.01"}])))

(defn alert-circle
  "Warning / error alert circle icon."
  ([] (alert-circle nil))
  ([props]
   (svg-icon props
             [:circle {:cx "12" :cy "12" :r "10"}]
             [:line {:x1 "12" :y1 "8" :x2 "12" :y2 "12"}]
             [:line {:x1 "12" :y1 "16" :x2 "12.01" :y2 "16"}])))

(defn alert-triangle
  "Warning triangle icon."
  ([] (alert-triangle nil))
  ([props]
   (svg-icon props
             [:path {:d (str "m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 "
                             "0 0 0 4 21h16a2 2 0 0 0 1.73-3Z")}]
             [:path {:d "M12 9v4"}]
             [:path {:d "M12 17h.01"}])))

(defn check-circle
  "Success check circle icon."
  ([] (check-circle nil))
  ([props]
   (svg-icon props
             [:circle {:cx "12" :cy "12" :r "10"}]
             [:path {:d "m9 12 2 2 4-4"}])))

(defn upload
  "Upload arrow icon."
  ([] (upload nil))
  ([props]
   (svg-icon props
             [:path {:d "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"}]
             [:polyline {:points "17 8 12 3 7 8"}]
             [:line {:x1 "12" :y1 "3" :x2 "12" :y2 "15"}])))

(defn file
  "Document file icon."
  ([] (file nil))
  ([props]
   (svg-icon props
             [:path {:d (str "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12"
                             "a2 2 0 0 0 2-2V7Z")}]
             [:path {:d "M14 2v4a2 2 0 0 0 2 2h4"}])))

(defn folder
  "Closed folder icon."
  ([] (folder nil))
  ([props]
   (svg-icon props
             [:path {:d (str "M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9"
                             "a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4"
                             "a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z")}])))

(defn folder-open
  "Open folder icon."
  ([] (folder-open nil))
  ([props]
   (svg-icon props
             [:path {:d (str "m6 14 1.5-2.9A2 2 0 0 1 9.24 10H20"
                             "a2 2 0 0 1 1.94 2.5l-1.54 6"
                             "a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5"
                             "a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2"
                             "a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2")}])))

(defn calendar
  "Calendar icon."
  ([] (calendar nil))
  ([props]
   (svg-icon props
             [:rect {:width "18" :height "18" :x "3" :y "4" :rx "2"}]
             [:line {:x1 "16" :y1 "2" :x2 "16" :y2 "6"}]
             [:line {:x1 "8" :y1 "2" :x2 "8" :y2 "6"}]
             [:line {:x1 "3" :y1 "10" :x2 "21" :y2 "10"}])))

(defn external-link
  "External link icon."
  ([] (external-link nil))
  ([props]
   (svg-icon props
             [:path {:d "M15 3h6v6"}]
             [:path {:d "M10 14 21 3"}]
             [:path {:d (str "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8"
                             "a2 2 0 0 1 2-2h6")}])))

(defn trash
  "Trash delete icon."
  ([] (trash nil))
  ([props]
   (svg-icon props
             [:path {:d "M3 6h18"}]
             [:path {:d "M19 6v14c0 1-1 2-2 2H7c-1 0-2-1-2-2V6"}]
             [:path {:d "M8 6V4c0-1 1-2 2-2h4c1 0 2 1 2 2v2"}])))

(defn edit
  "Pencil edit icon."
  ([] (edit nil))
  ([props]
   (svg-icon props
             [:path {:d "M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"}])))

(defn settings
  "Settings sliders icon."
  ([] (settings nil))
  ([props]
   (svg-icon props
             [:line {:x1 "4" :y1 "21" :x2 "4" :y2 "14"}]
             [:line {:x1 "4" :y1 "10" :x2 "4" :y2 "3"}]
             [:line {:x1 "12" :y1 "21" :x2 "12" :y2 "12"}]
             [:line {:x1 "12" :y1 "8" :x2 "12" :y2 "3"}]
             [:line {:x1 "20" :y1 "21" :x2 "20" :y2 "16"}]
             [:line {:x1 "20" :y1 "12" :x2 "20" :y2 "3"}]
             [:line {:x1 "2" :y1 "14" :x2 "6" :y2 "14"}]
             [:line {:x1 "10" :y1 "8" :x2 "14" :y2 "8"}]
             [:line {:x1 "18" :y1 "16" :x2 "22" :y2 "16"}])))

(defn eye
  "Show / visibility eye icon."
  ([] (eye nil))
  ([props]
   (svg-icon props
             [:path {:d "M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"}]
             [:circle {:cx "12" :cy "12" :r "3"}])))

(defn eye-off
  "Hide / eye-off icon."
  ([] (eye-off nil))
  ([props]
   (svg-icon props
             [:path {:d "M9.88 9.88a3 3 0 1 0 4.24 4.24"}]
             [:path {:d (str "M10.73 5.08A10.43 10.43 0 0 1 12 5c7 0 10 7 "
                             "10 7a13.16 13.16 0 0 1-1.67 2.68")}]
             [:path {:d (str "M6.61 6.61A13.526 13.526 0 0 0 2 12s3 7 10 7"
                             "a9.74 9.74 0 0 0 5.39-1.61")}]
             [:line {:x1 "2" :y1 "2" :x2 "22" :y2 "22"}])))

(defn home
  "Home icon."
  ([] (home nil))
  ([props]
   (svg-icon props
             [:path {:d "m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"}]
             [:polyline {:points "9 22 9 12 15 12 15 22"}])))

(defn arrow-up
  "Up arrow icon."
  ([] (arrow-up nil))
  ([props]
   (svg-icon props
             [:path {:d "m5 12 7-7 7 7"}]
             [:path {:d "M12 19V5"}])))

(defn arrow-down
  "Down arrow icon."
  ([] (arrow-down nil))
  ([props]
   (svg-icon props
             [:path {:d "M12 5v14"}]
             [:path {:d "m19 12-7 7-7-7"}])))

(defn refresh
  "Refresh / reload circular arrow icon."
  ([] (refresh nil))
  ([props]
   (svg-icon props
             [:path {:d "M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8"}]
             [:path {:d "M21 3v5h-5"}])))
