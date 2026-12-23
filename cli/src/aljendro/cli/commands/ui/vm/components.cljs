(ns aljendro.cli.commands.ui.vm.components
  (:require
   ["ink" :as ink]
   [aljendro.cli.commands.ui.fleet.components.common :as common]
   [aljendro.cli.commands.ui.vm.state :as state]
   [aljendro.cli.commands.ui.terminal :as terminal]
   [aljendro.cli.vms.core :as vms]
   [clojure.string :as str]
   ;
   ))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;; Components ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn- status-color [{:keys [op status]}]
  (cond
    op                                    "yellow"
    (#{"Running" "active"} status)        "green"
    (#{"Broken" "error"} status)          "red"
    :else                                 "gray"))

(defn- VmRow [{:keys [remote-type remote-name status op] :as row} selected?]
  [:> ink/Box {:flexDirection "row"}
   [:> ink/Text {:color (if selected? "cyan" "gray")} (if selected? "▶ " "  ")]
   [:> ink/Text {:color "white"} (common/pad-right remote-name 28)]
   [:> ink/Text {:color (common/remote-type-color remote-type)} (common/pad-right (name remote-type) 14)]
   [:> ink/Text {:color (status-color row) :bold selected?}
    (if op (str op "...") status)]])

(defn- ListView [rows selected loading?]
  [:> ink/Box {:flexDirection "column" :flexGrow 1}
   [:> ink/Box {:paddingX 1}
    [:> ink/Text {:bold true :color "gray"}
     (str "  " (common/pad-right "NAME" 28) (common/pad-right "TYPE" 14) "STATUS")]]
   (cond
     (seq rows)
     (into [:> ink/Box {:flexDirection "column" :paddingX 1}]
           (map-indexed (fn [i row] ^{:key (:remote-name row)} [VmRow row (= i selected)]) rows))

     loading?
     [:> ink/Box {:paddingX 3 :marginTop 1}
      [:> ink/Text {:color "yellow"} "Loading VMs..."]]

     :else
     [:> ink/Box {:paddingX 3 :marginTop 1}
      [:> ink/Text {:color "gray"} (str "No " vms/prefix " VMs. Press 'n' to create one.")]])])

(defn- CreateForm [{:keys [name type-idx]}]
  (let [vm-type (nth vms/vm-types type-idx)]
    [:> ink/Box {:flexDirection "column" :borderStyle "round" :borderColor "cyan"
                 :paddingX 2 :paddingY 1 :width 60 :marginTop 1}
     [:> ink/Text {:bold true :color "cyan"} "New VM"]
     [:> ink/Box {:flexDirection "row" :marginTop 1}
      [:> ink/Text {:color "cyan"} "Name: "]
      [:> ink/Text {:color "gray"} vms/prefix]
      [common/TextInput {:value name :placeholder "<name>"}]]
     (into [:> ink/Box {:flexDirection "row" :marginTop 1}
            [:> ink/Text {:color "cyan"} "Type: "]]
           (map (fn [t]
                  [:> ink/Box {:key (clojure.core/name t) :marginRight 2}
                   [:> ink/Text {:color (if (= t vm-type) (common/remote-type-color t) "gray")}
                    (str (if (= t vm-type) "◉ " "○ ") (clojure.core/name t))]])
                vms/vm-types))
     [:> ink/Box {:marginTop 1}
      [:> ink/Text {:color "gray"} "Type name · ← → type · Enter create · Esc cancel"]]]))

(defn- ConfirmDelete [{:keys [remote-type remote-name]}]
  [:> ink/Box {:flexDirection "column" :borderStyle "round" :borderColor "red"
               :paddingX 2 :paddingY 1 :width 60 :marginTop 1}
   [:> ink/Text {:bold true :color "red"} "Delete VM?"]
   [:> ink/Box {:marginTop 1}
    [:> ink/Text {:color "white"} (str remote-name " (" (name remote-type) ")")]]
   [:> ink/Text {:color "gray"} "The VM and everything on it will be destroyed."]
   [:> ink/Box {:marginTop 1}
    [:> ink/Text {:color "gray"} "Enter confirm · Esc cancel"]]])

(defn App [rows-count cols]
  (let [{:keys [selected view loading? error message form confirm-quit pending] :as s} @state/app-state
        rows (state/rows s)
        sep  (apply str (repeat (max 0 (- cols 8)) "─"))]
    [:> ink/Box {:height rows-count :width cols :flexDirection "column" :paddingX 4 :paddingY 2}
     [:> ink/Box {:paddingX 1}
      [:> ink/Text {:bold true :color "cyan"} "VM Manager"]
      [:> ink/Text {:color "gray"} (str "   vms:" (count rows))]
      [:> ink/Spacer]
      (when loading? [:> ink/Text {:color "yellow"} "refreshing…"])]
     [:> ink/Text {:color "gray"} sep]

     [ListView rows selected loading?]

     (case view
       :create         [CreateForm form]
       :confirm-delete (when-let [row (:delete-target s)] [ConfirmDelete row])
       nil)

     [:> ink/Spacer]
     (cond
       confirm-quit [:> ink/Text {:color "yellow"}
                     (str (count pending) " operation(s) still running and will be interrupted. Press q again to quit, any other key to stay.")]
       error        [:> ink/Text {:color "red"} (str "✗ " error)]
       message      [:> ink/Text {:color "green"} message])
     [:> ink/Box {:borderStyle "single" :borderColor "gray" :paddingX 1}
      [:> ink/Text {:color "gray"} "n new   d delete   r refresh   ↑↓ navigate   q quit"]]]))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;; Input Handlers ;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn- quit! []
  (terminal/exit!))

(defn- handle-list [input key]
  (let [s     @state/app-state
        total (count (state/rows s))]
    (cond
      (:confirm-quit s)
      (if (= input "q") (quit!) (swap! state/app-state assoc :confirm-quit false))

      (= input "q")
      (if (seq (:pending s))
        (swap! state/app-state assoc :confirm-quit true)
        (quit!))

      (= input "n")
      (swap! state/app-state assoc :view :create :form state/initial-form :error nil)

      (= input "r")
      (state/refresh!)

      (= input "d")
      (when-let [row (state/selected-row)]
        (if (:op row)
          (state/set-error! (str (:remote-name row) " is busy (" (:op row) ")"))
          (swap! state/app-state assoc :view :confirm-delete :delete-target row :error nil)))

      (.-upArrow key)
      (swap! state/app-state update :selected #(max 0 (dec %)))

      (.-downArrow key)
      (when (pos? total)
        (swap! state/app-state update :selected #(min (dec total) (inc %)))))))

(defn- handle-create [input key]
  (let [{:keys [form] :as s} @state/app-state
        n-types (count vms/vm-types)]
    (cond
      (.-escape key)
      (swap! state/app-state assoc :view :list)

      (.-return key)
      (let [vm-name (vms/with-prefix (:name form))
            vm-type (nth vms/vm-types (:type-idx form))]
        (cond
          (str/blank? (:name form))
          (state/set-error! "Name is required")

          (some #(= vm-name (:remote-name %)) (state/rows s))
          (state/set-error! (str vm-name " already exists"))

          :else
          (do (swap! state/app-state assoc :view :list)
              (state/create-vm! vm-type vm-name))))

      (or (.-leftArrow key) (.-rightArrow key) (.-tab key))
      (swap! state/app-state update-in [:form :type-idx]
             #(mod ((if (.-leftArrow key) dec inc) %) n-types))

      (or (.-backspace key) (.-delete key))
      (swap! state/app-state #(-> %
                                  (update-in [:form :name] (fn [v] (subs v 0 (max 0 (dec (count v))))))
                                  (assoc :error nil)))

      ;; Keep only characters valid for both Lima instance and DigitalOcean droplet
      ;; names; input may hold several keys at once when typing fast or pasting
      (and (seq input) (not (.-ctrl key)) (not (.-meta key)))
      (when-let [valid (seq (re-seq #"[A-Za-z0-9.-]" input))]
        (swap! state/app-state #(-> %
                                    (update-in [:form :name] str (apply str valid))
                                    (assoc :error nil)))))))

(defn- handle-confirm-delete [_input key]
  (cond
    (.-escape key)
    (swap! state/app-state assoc :view :list :delete-target nil)

    (.-return key)
    ;; Use the row captured when the dialog opened: a background refresh may reorder the list
    (when-let [row (:delete-target @state/app-state)]
      (swap! state/app-state assoc :view :list :delete-target nil)
      (state/delete-vm! row))))

(defn handle-input [input key]
  (case (:view @state/app-state)
    :create         (handle-create input key)
    :confirm-delete (handle-confirm-delete input key)
    (handle-list input key)))
