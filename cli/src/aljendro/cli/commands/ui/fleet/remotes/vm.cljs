(ns aljendro.cli.commands.ui.fleet.remotes.vm
  "A remote backed by a pre-existing VM created with `t ui vm`."
  (:require
   [aljendro.cli.utils.shell :as shell]
   [aljendro.cli.commands.ui.fleet.protocols.remote :as protocols-remote]
   [aljendro.cli.commands.ui.fleet.remotes.common :as remotes-common]
   [aljendro.cli.commands.ui.fleet.tmux :as tmux]
   [aljendro.cli.commands.ui.fleet.worktree :as worktree]
   [aljendro.cli.vms.core :as vms]
   ;
   ))

(defrecord VmRemote [id branch remote-type remote-name status last-sync]
  protocols-remote/Remote
  ;; -A reattaches when the session already exists, so the same command reconnects
  ;; after a dropped connection
  (enter! [_this]
    (tmux/send-keys! id (str "kitten ssh -t " (vms/ssh-host remote-type remote-name)
                             " 'tmux new-session -A -s " id
                             " -c " (js/JSON.stringify (worktree/worktree-path branch)) "'")))
  ;; The VM itself outlives the remote; only remove the tmux session and the synced
  ;; copy of the worktree. `=` makes tmux match the session name exactly.
  (delete! [_this]
    (shell/exec! (str "ssh " (js/JSON.stringify (vms/ssh-host remote-type remote-name))
                      " " (js/JSON.stringify (str "tmux kill-session -t '=" id "' 2>/dev/null; rm -rf " (js/JSON.stringify (worktree/worktree-path branch))))
                      " 2>/dev/null || true")))
  (rsync-to! [_this]
    (let [host    (vms/ssh-host remote-type remote-name)
          wt-path (worktree/worktree-path branch)]
      (-> (remotes-common/rsync-push! host wt-path)
          (.then #(remotes-common/git-init! host wt-path)))))
  (rsync-from! [_this]
    (remotes-common/rsync-pull! (vms/ssh-host remote-type remote-name) (worktree/worktree-path branch))))
