(ns aljendro.cli.commands.ui.vm.main
  (:require
   ["ink" :as ink]
   [aljendro.cli.commands.ui.vm.components :as components]
   [aljendro.cli.commands.ui.vm.state :as state]
   [reagent.core :as r]
   ;
   ))

(defn Base []
  (let [stdout (.-stdout (ink/useStdout))
        _      (ink/useInput components/handle-input)]
    [:f> components/App (.-rows stdout) (.-columns stdout)]))

(defn root []
  [:f> Base])

(defn run [_args]
  (.write js/process.stdout "\u001b[?1049h\u001b[2J\u001b[H")
  (ink/render (r/as-element [root]))
  (state/refresh!))
