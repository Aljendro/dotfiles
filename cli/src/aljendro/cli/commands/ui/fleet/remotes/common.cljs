(ns aljendro.cli.commands.ui.fleet.remotes.common
  (:require
   ["path" :as path]
   [aljendro.cli.utils.shell :as shell]
   ;
   ))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;; Rsync Helpers  ;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

;; --no-owner/--no-group: when the VM user is root, rsync would keep the local
;; uid, and git refuses to run in a directory owned by someone else
(defn rsync-push! [ssh-host wt-path]
  (shell/exec!
   (str "ssh " (js/JSON.stringify ssh-host)
        " '" "sudo mkdir -p " wt-path
        " && sudo chown -R $USER " (path/dirname wt-path) "'"
        " && rsync -avz --no-owner --no-group --delete --exclude='.git' "
        (js/JSON.stringify (str wt-path "/"))
        " " (js/JSON.stringify ssh-host) ":" (js/JSON.stringify (str wt-path "/")))
   {:retries 2 :delay-ms 5000}))

(defn rsync-pull! [ssh-host wt-path]
  (shell/exec!
   (str "rsync -avz --delete --exclude='.git' "
        (js/JSON.stringify ssh-host) ":" (js/JSON.stringify (str wt-path "/"))
        " " (js/JSON.stringify (str wt-path "/")))))

;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;; Git Helpers  ;;;;;;;;;;;;;;;;;;;;;;;;;;;;;
;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;

(defn git-init!
  "Commit the synced files as a baseline, so diffs in the VM only show changes
   made since the first push. Does nothing once the baseline exists."
  [ssh-host wt-path]
  (shell/exec!
   (str "ssh " (js/JSON.stringify ssh-host)
        " '" "cd " (js/JSON.stringify wt-path)
        ;; --git-dir so that a repo in a parent directory does not count
        " && { git --git-dir=.git rev-parse -q --verify HEAD >/dev/null 2>&1"
        " || { git init -q && git add ."
        ;; The VM may not have a git identity configured
        " && git -c user.name=fleet -c user.email=fleet@localhost"
        " commit -q --allow-empty -m \"init\"; }; }'")))
