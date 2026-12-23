(ns aljendro.cli.vms.core
  "Provider dispatch for VMs managed by `t ui vm` and used by `t ui fleet`."
  (:require
   [aljendro.cli.vms.digitalocean :as digitalocean]
   [aljendro.cli.vms.lima :as lima]
   [clojure.string :as str]
   ;
   ))

(def vm-types [:lima :digitalocean])

;; Every managed VM carries this prefix. `-` (not `_`) because DigitalOcean
;; droplet names only allow letters, digits, `.` and `-`.
(def prefix "dev-")

(defn prefixed? [vm-name]
  (str/starts-with? vm-name prefix))

(defn with-prefix [vm-name]
  (if (prefixed? vm-name) vm-name (str prefix vm-name)))

(defn ssh-host [vm-type vm-name]
  (case vm-type
    :lima         (lima/ssh-host vm-name)
    :digitalocean (digitalocean/ssh-host vm-name)))

(defn create! [vm-type vm-name]
  (case vm-type
    :lima         (lima/create! vm-name)
    :digitalocean (digitalocean/create! vm-name)))

(defn provision! [vm-type vm-name]
  (case vm-type
    :lima         (lima/provision! vm-name)
    :digitalocean (digitalocean/provision! vm-name)))

(defn delete! [vm-type vm-name]
  (when-not (prefixed? vm-name)
    (throw (js/Error. (str "Refusing to delete VM without the " prefix " prefix: " vm-name))))
  (case vm-type
    :lima         (lima/delete! vm-name)
    :digitalocean (digitalocean/delete! vm-name)))

(defn list-vms
  "Promise of [{:remote-type kw :remote-name str :status str}] for every managed
   (prefixed) VM. Only running VMs unless `:all? true`."
  [& {:keys [all?]}]
  (-> (js/Promise.all #js [(lima/list-all) (digitalocean/list-all)])
      (.then (fn [[lima-vms do-vms]]
               (->> (concat (map #(assoc % :remote-type :lima) lima-vms)
                            (map #(assoc % :remote-type :digitalocean) do-vms))
                    (filter #(prefixed? (:name %)))
                    (filter #(or all? (:running? %)))
                    (mapv (fn [{:keys [remote-type name status]}]
                            {:remote-type remote-type :remote-name name :status status})))))))
