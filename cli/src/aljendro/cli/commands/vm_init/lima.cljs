(ns aljendro.cli.commands.vm-init.lima
  (:require
   ["os" :as os]
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.commands.vm-init.common :as common]
   [clojure.string :as str]
   ;
   ))

(defn ssh-host [vm-name]
  (str "lima-" vm-name))

(defn create! [vm-name]
  (let [ca-certs (.. js/process -env -FLEET_LIMA_CA_CERTS)
        ca-flag  (when (seq ca-certs)
                   (str " --set '.caCerts.files += [\"" ca-certs "\"]'"))]
    (shell/exec! (str "limactl start --name='" vm-name "' --mount-none"
                      ca-flag " -y template:fedora 2>/dev/null || true"))))

(defn provision! [vm-name]
  (let [copy-dirs-files (.. js/process -env -FLEET_COPY_DIRS_FILES)
        home            (os/homedir)
        host            (ssh-host vm-name)
        scp-cmds        (when (seq copy-dirs-files)
                          (->> (.split copy-dirs-files ":")
                               (map (fn [p]
                                      (let [rel (.replace p (str home "/") "")]
                                        (str "ssh " host
                                             " 'mkdir -p $(dirname ~/" rel ")'"
                                             " && scp -r " (js/JSON.stringify p)
                                             " " host ":~/" rel))))
                               (str/join " && ")))]
    (shell/exec! (str (when scp-cmds (str scp-cmds " && "))
                      "ssh " host
                      " " common/dotfiles-install-command-str
                      " && limactl restart " vm-name))))

(defn list-names
  "Names of all running Lima VMs."
  []
  (-> (shell/exec! "limactl list --format '{{.Name}} {{.Status}}' 2>/dev/null")
      (.then (fn [out]
               (->> (str/split-lines out)
                    (map #(str/split (str/trim %) #"\s+"))
                    (filter (fn [[n status]] (and (seq n) (= status "Running"))))
                    (mapv first))))
      (.catch (fn [_] []))))
