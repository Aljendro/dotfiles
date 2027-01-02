(ns aljendro.cli.vms.lima
  (:require
   ["os" :as os]
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.vms.common :as common]
   [clojure.string :as str]
   ;
   ))

(declare list-all)

(defn ssh-host [vm-name]
  (str "lima-" vm-name))

(defn create! [vm-name]
  (let [ca-certs (.. js/process -env -FLEET_LIMA_CA_CERTS)
        ca-flag  (when (seq ca-certs)
                   (str " --set '.caCerts.files += [\"" ca-certs "\"]'"))]
    (-> (shell/exec! (str "limactl start --name='" vm-name "' --mount-none"
                          ca-flag " -y template:ubuntu-26.04"))
        ;; limactl can exit non-zero over warnings with the VM up and usable, so
        ;; only fail when it is not running
        (.catch (fn [err]
                  (-> (list-all)
                      (.then (fn [vms]
                               (when-not (some #(and (= vm-name (:name %)) (:running? %)) vms)
                                 ;; The last line of limactl's log says what went wrong
                                 (js/Promise.reject (last (str/split-lines (str/trim (str err))))))))))))))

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

(defn delete! [vm-name]
  (-> (shell/exec! (str "limactl stop -f " (js/JSON.stringify vm-name) " 2>/dev/null || true"))
      (.then #(shell/exec! (str "limactl delete -f " (js/JSON.stringify vm-name))))))

(defn list-all
  "Promise of [{:name :status :running?}] for every Lima VM."
  []
  (-> (shell/exec! "limactl list --format '{{.Name}} {{.Status}}' 2>/dev/null")
      (.then (fn [out]
               (->> (str/split-lines out)
                    (map #(str/split (str/trim %) #"\s+"))
                    (filter (comp seq first))
                    (mapv (fn [[n status]] {:name n :status status :running? (= status "Running")})))))
      (.catch (fn [_] []))))
