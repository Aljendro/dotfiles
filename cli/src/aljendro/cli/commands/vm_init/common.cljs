(ns aljendro.cli.commands.vm-init.common)

(def dotfiles-install-command-str
  (js/JSON.stringify
   (str "cd ~ && git clone https://github.com/aljendro/dotfiles-vm.git dotfiles && "
        "cd ~/dotfiles && ansible-playbook install.yml")))
