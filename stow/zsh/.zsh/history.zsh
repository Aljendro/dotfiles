HISTFILE="$HOME/.zsh_history"
HISTSIZE=60000  # larger than SAVEHIST, so hist_expire_dups_first has room to work
SAVEHIST=50000

setopt extended_history       # record timestamps
setopt hist_expire_dups_first
setopt hist_ignore_dups
setopt hist_ignore_space      # commands starting with a space are not saved
setopt hist_verify            # show an expanded !command before running it
setopt share_history          # share between running shells
