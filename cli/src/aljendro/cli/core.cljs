(ns aljendro.cli.core
  (:require
   [clojure.tools.cli :refer [parse-opts]]
   [nbb.core :as nbb]))

(def ^:private commands
  '{"enter"
    {:desc "Enter tmux project picker, starts a the tmux session after selection"
     :ns   aljendro.cli.commands.enter.main}
    "recipe"
    {:desc "Execute a recipe automation"
     :ns   aljendro.cli.commands.recipe.main}
    "ui"
    {:desc "UI-related commands"
     :subcommands
     {"fleet"
      {:desc "Manage remote instances across worktrees (VMs come from `t ui vm`)"
       :ns   aljendro.cli.commands.ui.fleet.main}
      "vm"
      {:desc "Create and delete dev- prefixed VMs (lima / digitalocean)"
       :ns   aljendro.cli.commands.ui.vm.main}}}

    "mfa"
    {:desc "Authenticate using MFA device for AWS CLI access"
     :ns   aljendro.cli.commands.mfa}

    "now"
    {:desc "Prints the current ISO 8601 timestamp"
     :ns   aljendro.cli.commands.now}

    "unix2iso"
    {:desc "Converts 13-digit Unix timestamps in stdin to ISO 8601 format"
     :ns   aljendro.cli.commands.unix2iso}

    ; COMMAND_LIST_TARGET
    })

(defn- print-usage []
  (println "Usage: t <command> [options]\n")
  (println "Commands:")
  (doseq [[cmd {:keys [desc subcommands]}] (sort-by first commands)]
    (if subcommands
      (do
        (println (str "  " cmd "  " desc))
        (doseq [[sub {:keys [desc]}] (sort-by first subcommands)]
          (println (str "    " sub "  " desc))))
      (println (str "  " cmd "  " desc))))
  (println "\nOptions:")
  (println "  -h, --help  Show this help"))

(defn- run-command [command-ns args]
  (-> (nbb/load-string (str "(require '" command-ns ") " command-ns "/run"))
      (.then (fn [run] (run args)))
      (.catch (fn [e]
                (js/console.error (or (.-message e) e))
                (js/process.exit 1)))))

(defn -main [& args]
  (let [{:keys [arguments options]} (parse-opts args [["-h" "--help" "Show help"]] :in-order true)
        [cmd & rest-args] arguments]
    (cond
      (:help options)
      (print-usage)

      (nil? cmd)
      (do (print-usage) (js/process.exit 1))

      :else
      (if-let [{command-ns :ns subcommands :subcommands} (get commands cmd)]
        (if subcommands
          (let [[sub-cmd & sub-args] rest-args]
            (if-let [{sub-ns :ns} (get subcommands sub-cmd)]
              (run-command sub-ns sub-args)
              (do (println (str "Unknown subcommand '" sub-cmd "' for command '" cmd "'"))
                  (js/process.exit 1))))
          (run-command command-ns rest-args))
        (do (println (str "Unknown command: '" cmd "'"))
            (js/process.exit 1))))))
