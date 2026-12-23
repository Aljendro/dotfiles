(ns aljendro.cli.commands.vm-init.main
  (:require
   ["@inquirer/prompts" :refer [input select]]
   [aljendro.cli.commands.vm-init.vms :as vms]
   [clojure.string :as str]
   [clojure.tools.cli :refer [parse-opts]]
   ;
   ))

(def ^:private options
  [["-t" "--type TYPE" "VM type: lima | digitalocean"
    :parse-fn keyword
    :validate [(set vms/vm-types) (str "Must be one of: " (str/join ", " (map name vms/vm-types)))]]
   ["-n" "--name NAME" "VM name (repeatable to create several VMs)"
    :multi true
    :default []
    :update-fn conj]
   ["-h" "--help" "Show help"]])

(defn- log [vm-name msg]
  (println (str "[" vm-name "] " msg)))

(defn- prompt-type []
  (-> (select (clj->js {:message "VM type"
                        :choices (map (fn [t] {:name (name t) :value (name t)}) vms/vm-types)}))
      (.then keyword)))

(defn- prompt-names []
  (-> (input #js {:message  "VM name(s), space separated:"
                  :validate (fn [v] (or (boolean (seq (str/trim v))) "At least one name is required"))})
      (.then #(vec (remove str/blank? (str/split (str/trim %) #"\s+"))))))

(defn- init-vm! [vm-type vm-name]
  (log vm-name (str "creating " (name vm-type) " VM..."))
  (-> (vms/create! vm-type vm-name)
      (.then (fn [_]
               (log vm-name "provisioning...")
               (vms/provision! vm-type vm-name)))
      (.then (fn [_]
               (log vm-name "ready")
               {:name vm-name :ok true}))
      (.catch (fn [err]
                (log vm-name (str "FAILED: " err))
                {:name vm-name :ok false}))))

(defn ^:async run [args]
  (let [{:keys [options errors summary]} (parse-opts args options)]
    (cond
      (:help options)
      (println (str "Usage: t vm_init [-t TYPE] [-n NAME]...\n\n"
                    "Create and provision VMs for use with `t ui fleet`.\n"
                    "Prompts for anything not given as a flag.\n\n"
                    summary))

      errors
      (do (doseq [e errors] (println e))
          (js/process.exit 1))

      :else
      (let [vm-type  (or (:type options) (await (prompt-type)))
            vm-names (if (seq (:name options)) (:name options) (await (prompt-names)))
            results  (await (js/Promise.all (clj->js (map #(init-vm! vm-type %) vm-names))))
            failed   (remove :ok results)]
        (println)
        (if (seq failed)
          (do (println (str "Failed: " (str/join ", " (map :name failed))))
              (js/process.exit 1))
          (println (str "Created " (count vm-names) " " (name vm-type) " VM(s): "
                        (str/join ", " vm-names))))))))
