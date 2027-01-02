# Homebrew's completions have to be in fpath before compinit runs
[[ -d /opt/homebrew/share/zsh/site-functions ]] && fpath=(/opt/homebrew/share/zsh/site-functions $fpath)
typeset -U fpath

zmodload zsh/complist
autoload -Uz compinit && compinit

setopt complete_in_word always_to_end

zstyle ':completion:*' menu select
# case-insensitive first, then partial words
zstyle ':completion:*' matcher-list 'm:{a-zA-Z}={A-Za-z}' 'r:|=*' 'l:|=* r:|=*'
