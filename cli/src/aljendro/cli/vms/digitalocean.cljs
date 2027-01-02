(ns aljendro.cli.vms.digitalocean
  (:require
   ["fs" :as fs]
   ["os" :as os]
   ["path" :as path]
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.vms.common :as common]
   [clojure.string :as str]
   ;
   ))

(declare write-ssh-config! delete-ssh-config!)

;; Droplets created by `t ui vm` are tagged so they can be listed later
(def fleet-tag "fleet")

(defn ssh-host [vm-name]
  vm-name)

(defn create! [vm-name]
  (let [droplet-id   (atom nil)
        droplet-ipv4 (atom nil)]
    (-> (shell/exec!
         (str "doctl compute droplet create " (js/JSON.stringify vm-name)
              " --image ubuntu-26-04-x64"
              " --size s5-4vcpu-8gb-30gb"
              " --region sfo3"
              " --tag-name " fleet-tag
              " --ssh-keys \"$(doctl compute ssh-key list --no-header | grep \"ephemeral\" | cut -d \" \" -f1)\""
              " --user-data-file \"" (.-DOTFILES_DIR js/process.env) "/files/digitalocean/setup\""
              " --wait"
              " --format ID,PublicIPv4"
              " --no-header"))
        (.then (fn [out]
                 (let [[id-str ipv4] (-> out .trim (.split #"\s+"))]
                   (reset! droplet-id id-str)
                   (reset! droplet-ipv4 ipv4))))
        (.then #(write-ssh-config! vm-name @droplet-ipv4 "root"))
        (.then #(shell/exec! (str "ssh " vm-name " " (js/JSON.stringify
                                                       ;; --wait exits non-zero on mere warnings, so check
                                                       ;; that the setup script did its job instead
                                                      "cloud-init status --wait; command -v ansible-playbook")
                                  " && doctl compute droplet-action reboot " @droplet-id " --wait")
                             {:retries  1
                              :delay-ms 1000}))
        (.then #(shell/exec! "sleep 15")))))

(defn provision! [vm-name]
  (-> (shell/exec! (str "ssh " vm-name " " common/dotfiles-install-command-str))
      (.then #(shell/exec! (str "doctl compute droplet get " vm-name " --format ID --no-header")))
      (.then #(shell/exec! (str "doctl compute droplet-action reboot " (.trim %) " --wait")))
      (.then #(shell/exec! "sleep 15"))))

(defn delete! [vm-name]
  (-> (shell/exec! (str "doctl compute droplet delete " (js/JSON.stringify vm-name) " --force"))
      (.then #(delete-ssh-config! vm-name))))

(defn list-all
  "Promise of [{:name :status :running?}] for every droplet tagged for fleet use."
  []
  (-> (shell/exec! (str "doctl compute droplet list --tag-name " fleet-tag
                        " --format Name,Status --no-header 2>/dev/null"))
      (.then (fn [out]
               (->> (str/split-lines out)
                    (map #(str/split (str/trim %) #"\s+"))
                    (filter (comp seq first))
                    (mapv (fn [[n status]] {:name n :status status :running? (= status "active")})))))
      (.catch (fn [_] []))))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;; Utilities ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn- fleet-dir [vm-name]
  (path/join (os/homedir) ".fleet" vm-name))

(defn- ssh-config-path [vm-name]
  (path/join (fleet-dir vm-name) "ssh.config"))

(defn write-ssh-config! [vm-name hostname user]
  (let [dir   (fleet-dir vm-name)
        key   (path/join (os/homedir) ".ssh" "ephemeral")
        entry (str "Host " vm-name "\n"
                   "  HostName " hostname "\n"
                   "  User " user "\n"
                   "  IdentityFile " key "\n"
                   "  IdentitiesOnly yes\n"
                   "  StrictHostKeyChecking accept-new\n"
                   "  UserKnownHostsFile " (path/join dir "known_hosts") "\n")]
    (.mkdirSync fs dir #js {:recursive true})
    (.writeFileSync fs (ssh-config-path vm-name) entry)))

(defn delete-ssh-config! [vm-name]
  (let [dir (fleet-dir vm-name)]
    (when (.existsSync fs dir)
      (.rmSync fs dir #js {:recursive true :force true}))))
