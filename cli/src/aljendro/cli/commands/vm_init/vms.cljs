(ns aljendro.cli.commands.vm-init.vms
  "Provider dispatch for VMs created by `t vm_init` and consumed by `t ui fleet`."
  (:require
   [aljendro.cli.commands.vm-init.digitalocean :as digitalocean]
   [aljendro.cli.commands.vm-init.lima :as lima]
   ;
   ))

(def vm-types [:lima :digitalocean])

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

(defn list-vms
  "Promise of [{:remote-type kw :remote-name str}] for every running VM."
  []
  (-> (js/Promise.all #js [(lima/list-names) (digitalocean/list-names)])
      (.then (fn [[lima-names do-names]]
               (into (mapv (fn [n] {:remote-type :lima :remote-name n}) lima-names)
                     (map (fn [n] {:remote-type :digitalocean :remote-name n}) do-names))))))
