(ns aljendro.cli.commands.ui.vm.state
  (:require
   [aljendro.cli.vms.core :as vms]
   [reagent.core :as r]
   ;
   ))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;; App State ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(def initial-form {:name "" :type-idx 0})

(defonce app-state
  (r/atom {:vms          []     ; [{:remote-type :remote-name :status}] as reported by providers
           :pending      {}     ; vm-name -> {:remote-type kw :op "creating"|"provisioning"|"deleting"}
           :selected     0
           :view         :list  ; :list :create :confirm-delete
           :loading?     true
           :error        nil
           :message      nil
           :confirm-quit false
           :form         initial-form}))

(defn rows
  "Provider-listed VMs overlaid with in-flight operations, sorted by name."
  [{:keys [vms pending]}]
  (let [listed   (map (fn [vm]
                        (if-let [{:keys [op]} (pending (:remote-name vm))]
                          (assoc vm :op op)
                          vm))
                      vms)
        unlisted (for [[n {:keys [remote-type op]}] pending
                       :when (not-any? #(= n (:remote-name %)) vms)]
                   {:remote-type remote-type :remote-name n :status "—" :op op})]
    (vec (sort-by :remote-name (concat listed unlisted)))))

(defn selected-row []
  (let [s @app-state]
    (nth (rows s) (:selected s) nil)))

(defn set-error! [msg] (swap! app-state assoc :error msg :message nil))
(defn set-message! [msg] (swap! app-state assoc :message msg :error nil))

(defn- clamp-selected! []
  (swap! app-state (fn [s] (assoc s :selected (max 0 (min (:selected s) (dec (count (rows s)))))))))

(defn- set-op! [vm-name remote-type op]
  (swap! app-state assoc-in [:pending vm-name] {:remote-type remote-type :op op}))

(defn- clear-op! [vm-name]
  (swap! app-state update :pending dissoc vm-name))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;; Actions ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn refresh! []
  (swap! app-state assoc :loading? true)
  (-> (vms/list-vms :all? true)
      (.then (fn [vm-list]
               (swap! app-state assoc :vms vm-list :loading? false)
               (clamp-selected!)))
      (.catch (fn [err]
                (swap! app-state assoc :loading? false)
                (set-error! (str "Listing VMs failed: " err))))))

(defn create-vm! [remote-type vm-name]
  (set-op! vm-name remote-type "creating")
  (set-message! (str "Creating " vm-name "..."))
  (-> (vms/create! remote-type vm-name)
      (.then (fn [_]
               (set-op! vm-name remote-type "provisioning")
               (vms/provision! remote-type vm-name)))
      (.then (fn [_] (set-message! (str vm-name " is ready"))))
      (.catch (fn [err] (set-error! (str "Creating " vm-name " failed: " err))))
      (.finally (fn []
                  (clear-op! vm-name)
                  (refresh!)))))

(defn delete-vm! [{:keys [remote-type remote-name]}]
  (set-op! remote-name remote-type "deleting")
  (set-message! (str "Deleting " remote-name "..."))
  (-> (js/Promise.resolve)
      (.then #(vms/delete! remote-type remote-name))
      (.then (fn [_] (set-message! (str remote-name " deleted"))))
      (.catch (fn [err] (set-error! (str "Deleting " remote-name " failed: " err))))
      (.finally (fn []
                  (clear-op! remote-name)
                  (refresh!)))))
