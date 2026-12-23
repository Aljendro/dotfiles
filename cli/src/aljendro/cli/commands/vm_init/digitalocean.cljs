(ns aljendro.cli.commands.vm-init.digitalocean
  (:require
   ["fs" :as fs]
   ["os" :as os]
   ["path" :as path]
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.commands.vm-init.common :as common]
   [clojure.string :as str]
   ;
   ))

(declare write-ssh-config!)

;; Droplets created by `t vm_init` are tagged so `t ui fleet` can find them
(def fleet-tag "fleet")

(defn ssh-host [vm-name]
  vm-name)

(defn create! [vm-name]
  (let [droplet-id   (atom nil)
        droplet-ipv4 (atom nil)]
    (-> (shell/exec!
         (str "doctl compute droplet create " (js/JSON.stringify vm-name)
              " --image fedora-43-x64"
              " --size s-2vcpu-4gb"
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
        (.then #(shell/exec! (str "ssh " vm-name " " (js/JSON.stringify "cloud-init status --wait")
                                  " && doctl compute droplet-action reboot " @droplet-id " --wait")
                             {:retries  1
                              :delay-ms 1000})))))

(defn provision! [vm-name]
  (-> (shell/exec! (str "ssh " vm-name " " common/dotfiles-install-command-str))
      (.then #(shell/exec! (str "doctl compute droplet get " vm-name " --format ID --no-header")))
      (.then #(shell/exec! (str "doctl compute droplet-action reboot " (.trim %) " --wait")))))

(defn list-names
  "Names of all active droplets tagged for fleet use."
  []
  (-> (shell/exec! (str "doctl compute droplet list --tag-name " fleet-tag
                        " --format Name,Status --no-header 2>/dev/null"))
      (.then (fn [out]
               (->> (str/split-lines out)
                    (map #(str/split (str/trim %) #"\s+"))
                    (filter (fn [[n status]] (and (seq n) (= status "active"))))
                    (mapv first))))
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
