(ns aljendro.cli.commands.ui.fleet.components.create-wizard
  (:require
   ["ink" :as ink]
   [aljendro.cli.commands.ui.fleet.components.common :as components-common]
   [aljendro.cli.commands.ui.fleet.remote :as remote]
   [aljendro.cli.commands.ui.fleet.state :as state]
   ;
   ))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;; Lifecycle ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn open!
  "Reset the wizard, switch to it, and load the selectable VMs in the background."
  []
  (reset! state/create-state state/initial-create-state)
  (swap! state/app-state assoc :view :create :error nil)
  (-> (remote/available-targets)
      (.then #(swap! state/create-state assoc :targets % :target-idx 0))
      (.catch (fn [err]
                (swap! state/create-state assoc :targets [remote/local-target] :target-idx 0)
                (state/set-error! (str "Listing VMs failed: " err))))))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;; Component ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn- TargetRow [{:keys [remote-type remote-name]} selected? active?]
  [:> ink/Box {:flexDirection "row"}
   [:> ink/Text {:color (if (and selected? active?) "cyan" "gray")}
    (if selected? "▶ " "  ")]
   [:> ink/Text {:color (if selected? "white" "gray")}
    (components-common/pad-right remote-name 24)]
   [:> ink/Text {:color (if selected? (components-common/remote-type-color remote-type) "gray")}
    (name remote-type)]])

(defn CreateWizard []
  (let [{:keys [step branch targets target-idx]} @state/create-state
        vm-count (dec (count targets))]
    [:> ink/Box {:flexDirection "column" :borderStyle "round" :borderColor "cyan"
                 :paddingX 2 :paddingY 1 :width 60}
     [:> ink/Text {:bold true :color "cyan"} "New Remote"]

     [:> ink/Box {:marginTop 1 :flexDirection "column"}
      ;; Branch
      [:> ink/Box {:flexDirection "row" :marginBottom 1}
       [:> ink/Text {:color (if (= step :branch) "cyan" "gray")} "Branch: "]
       (if (= step :branch)
         [components-common/TextInput {:value branch :placeholder "feature/my-branch"}]
         [:> ink/Text {:color "white"} branch])]

      ;; Target VM
      (when (not= step :branch)
        [:> ink/Box {:flexDirection "column" :marginBottom 1}
         [:> ink/Text {:color (if (= step :target) "cyan" "gray")} "Target:"]
         (if (nil? targets)
           [:> ink/Text {:color "yellow"} "  Loading VMs..."]
           (into [:> ink/Box {:flexDirection "column"}]
                 (map-indexed
                  (fn [i t] ^{:key (str (name (:remote-type t)) "/" (:remote-name t))}
                    [TargetRow t (= i target-idx) (= step :target)])
                  targets)))
         (when (and (some? targets) (zero? vm-count))
           [:> ink/Text {:color "gray"} "  No VMs running. Create some with `t vm_init`."])])]

     [:> ink/Box {:marginTop 1}
      [:> ink/Text {:color "gray"}
       (case step
         :branch  "Type branch name · Enter to continue · Esc cancel"
         :target  "↑ ↓ select VM · Enter continue · Esc cancel"
         :confirm "Enter to create · Esc cancel"
         "")]]]))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;; Input Handler ;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn handle-input [input key]
  (let [{:keys [step branch targets target-idx]} @state/create-state]
    (cond
      (.-escape key)
      (swap! state/app-state assoc :view :list :error nil)

      (.-return key)
      (case step
        :branch
        (when (seq branch)
          (swap! state/create-state assoc :step :target))

        :target
        (when (seq targets)
          (swap! state/create-state assoc :step :confirm))

        :confirm
        (let [{:keys [remote-type remote-name]} (nth targets target-idx)
              new-remote (remote/create-remote {:id          (remote/gen-id)
                                                :branch      branch
                                                :remote-type remote-type
                                                :remote-name remote-name
                                                :status      :starting
                                                :last-sync   nil})]
          (swap! state/app-state (fn [s]
                                   (-> s
                                       (update :remotes conj new-remote)
                                       (assoc :view :list :error nil))))
          (reset! state/create-state state/initial-create-state)
          (remote/start-remote! new-remote))
        nil)

      ;; Target selection
      (and (= step :target) (seq targets) (.-upArrow key))
      (swap! state/create-state assoc :target-idx (mod (dec target-idx) (count targets)))

      (and (= step :target) (seq targets) (.-downArrow key))
      (swap! state/create-state assoc :target-idx (mod (inc target-idx) (count targets)))

      ;; Branch text entry
      (and (= step :branch) (or (.-backspace key) (.-delete key)))
      (swap! state/create-state update :branch #(subs % 0 (max 0 (dec (count %)))))

      (and (= step :branch) (seq input) (not (.-ctrl key)) (not (.-meta key)))
      (swap! state/create-state update :branch str input))))
