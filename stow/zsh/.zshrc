[[ -f ~/.zshrc_local ]] && source ~/.zshrc_local

source ~/.zsh/env.zsh
source ~/.zsh/options.zsh
source ~/.zsh/history.zsh
source ~/.zsh/completion.zsh
source ~/.zsh/aliases.zsh
source ~/.zsh/keys.zsh
source ~/.zsh/prompt.zsh
source ~/.zsh/plugins.zsh

# On boot, Lima appends a PATH block to this file unless it finds this marker:
# Lima BEGIN
