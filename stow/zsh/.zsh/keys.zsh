[[ -o interactive ]] || return 0

KEYTIMEOUT=5

autoload -U up-line-or-beginning-search && zle -N up-line-or-beginning-search
autoload -U down-line-or-beginning-search && zle -N down-line-or-beginning-search
autoload -U edit-command-line && zle -N edit-command-line

bindkey -v

bindkey -M vicmd '?' history-incremental-search-backward
bindkey -M vicmd '/' history-incremental-search-forward

bindkey "^[OA" up-line-or-beginning-search
bindkey "^[OB" down-line-or-beginning-search
bindkey "^[[A" up-line-or-beginning-search
bindkey "^[[B" down-line-or-beginning-search
bindkey -M vicmd "k" up-line-or-beginning-search
bindkey -M vicmd "j" down-line-or-beginning-search

bindkey -M vicmd "^n" edit-command-line

bindkey "^?" backward-delete-char
bindkey "^[[3~" delete-char

zle-keymap-select() {
  case $KEYMAP in
    vicmd) echo -ne '\e[1 q';;  # block cursor
    *)     echo -ne '\e[5 q';;  # beam cursor
  esac
}

_fix_cursor() {
  echo -ne '\e[5 q'
}

precmd_functions+=(_fix_cursor)
zle -N zle-keymap-select

toggle_env_line() {
  if [[ $LOAD_ENV_INFO -eq 1 ]]; then
    LOAD_ENV_INFO=0
  else
    LOAD_ENV_INFO=1
  fi
  zle reset-prompt
}

zle -N toggle_env_line
bindkey "\eOQ" toggle_env_line

source <(fzf --zsh)


