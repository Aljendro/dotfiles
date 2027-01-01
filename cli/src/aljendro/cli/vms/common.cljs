(ns aljendro.cli.vms.common)

;; LC_ALL: ssh forwards the local en_US.UTF-8, which a fresh Ubuntu has not
;; generated yet, and ansible refuses to start with an unknown locale
(def dotfiles-install-command-str
  (js/JSON.stringify
   (str "cd ~ && git clone https://github.com/aljendro/dotfiles.git dotfiles && "
        "cd ~/dotfiles && LC_ALL=C.UTF-8 ansible-playbook ubuntu/install.yml")))
