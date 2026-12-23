(ns aljendro.cli.commands.ui.terminal
  (:require
   ["ink" :as ink]))

(def ^:private enter-alt-screen "\u001b[?1049h\u001b[2J\u001b[H")
;; leave alt screen, clear screen + scrollback, cursor home, show cursor
(def ^:private leave-and-clear "\u001b[?1049l\u001b[2J\u001b[3J\u001b[H\u001b[?25h")

(defonce ^:private instance (atom nil))

(defn render-fullscreen!
  "Render `element` with ink on the alternate screen. When ink unmounts
   (via `exit!` or Ctrl+C) the terminal is restored and cleared, then the
   process exits."
  [element]
  (.write js/process.stdout enter-alt-screen)
  (let [inst (ink/render element)]
    (reset! instance inst)
    ;; Runs after ink has written its final frame, so nothing redraws over the clear.
    (.finally (.waitUntilExit inst)
              (fn []
                (.write js/process.stdout leave-and-clear)
                (js/process.exit 0)))
    inst))

(defn exit!
  "Unmount the ink app; the terminal is cleared once ink has finished."
  []
  (if-let [inst @instance]
    (.unmount inst)
    (js/process.exit 0)))
