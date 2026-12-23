(ns aljendro.cli.commands.ui.vm.main
  (:require
   ["ink" :as ink]
   [aljendro.cli.commands.ui.vm.components :as components]
   [aljendro.cli.commands.ui.vm.state :as state]
   [aljendro.cli.commands.ui.terminal :as terminal]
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
  (terminal/render-fullscreen! (r/as-element [root]))
  (state/refresh!))
