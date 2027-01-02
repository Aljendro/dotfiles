(ns aljendro.cli.commands.ui.fleet.tmux
  (:require
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.commands.ui.fleet.state :as state]
   [clojure.string :as str]
   ;
   ))

(defn ensure-session! []
  (shell/exec! (str "tmux has-session -t " (state/tmux-session)
                    " 2>/dev/null || tmux new-session -d -s " (state/tmux-session))))

(defn new-window! [window-name]
  (shell/exec! (str "tmux new-window -t " (state/tmux-session) " -n " (js/JSON.stringify window-name))))

(defn send-keys! [window-name cmd]
  (shell/exec! (str "tmux send-keys -t " (state/tmux-session) ":" (js/JSON.stringify window-name)
                    " " (js/JSON.stringify cmd) " Enter")))

(defn kill-window! [window-name]
  (shell/exec! (str "tmux kill-window -t " (state/tmux-session) ":" (js/JSON.stringify window-name)
                    " 2>/dev/null || true")))

(def ^:private shell-commands #{"zsh" "bash" "sh" "fish"})

(defn window-state
  "Promise of :missing, :idle (every pane sits at a shell prompt) or :busy."
  [window-name]
  (-> (shell/exec! (str "tmux list-panes -s -t " (state/tmux-session)
                        " -F '#{pane_current_command} #{window_name}'"))
      (.then (fn [out]
               (let [commands (->> (str/split-lines out)
                                   (map #(str/split % #" " 2))
                                   (filter #(= window-name (second %)))
                                   (map first))]
                 (cond
                   (empty? commands)                 :missing
                   (every? shell-commands commands) :idle
                   :else                             :busy))))))

;; switch-client works inside tmux; fall back to attach for non-tmux terminals
(defn switch-to-window! [window-name]
  (shell/exec! (str "tmux switch-client -t " (state/tmux-session) ":" (js/JSON.stringify window-name)
                    " 2>/dev/null || tmux attach-session -t " (state/tmux-session)
                    " -t " (js/JSON.stringify window-name))))

