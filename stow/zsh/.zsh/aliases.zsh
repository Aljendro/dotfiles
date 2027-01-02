alias n='nvim'
alias nn='nvim -u NONE'
alias nf='VAL=$(fzf --preview "bat --style=numbers --color=always --line-range :500 {}"); [ ! -z $VAL ] && nvim $VAL'
alias nfn='VAL=$(fzf --preview "bat --style=numbers --color=always --line-range :500 {}"); [ ! -z $VAL ] && nvim -u NONE $VAL'
alias ng='VAL=$(rg --column --line-number --no-heading --color=always --smart-case . | fzf --ansi); [ ! -z $VAL ] && nvim +$(cut -d":" -f2 <<<$VAL) $(cut -d":" -f1 <<<$VAL)'
alias nz='nvim ~/.zshrc'
alias ni='node --inspect-brk'
alias sz='source ~/.zshrc'
alias e='exit'

# T CLI
alias tv='t ui vm'
alias tf='t ui fleet'
alias te='t enter'

# Directories
case "$OSTYPE" in
darwin*) alias ls='ls -G' ;;
*)       alias ls='ls --color=auto' ;;
esac
alias l='ls -lah'
alias ll='ls -lh'
alias la='ls -lAh'
alias md='mkdir -p'
alias rd='rmdir'
alias ..='cd ..'
alias ...='cd ../..'
alias ....='cd ../../..'
alias .....='cd ../../../..'

alias grep='grep --color=auto'

# Git
git_current_branch() {
  git symbolic-ref --quiet --short HEAD 2>/dev/null
}

git_main_branch() {
  local name
  for name in main trunk master; do
    if git show-ref --verify --quiet "refs/heads/$name" ||
      git show-ref --verify --quiet "refs/remotes/origin/$name"; then
      echo "$name"
      return 0
    fi
  done
  echo main
}

alias g='git'
alias gst='git status'
alias gss='git status --short'
alias gsh='git show'

alias ga='git add'
alias gaa='git add --all'
alias gapa='git add --patch'
alias gc='git commit --verbose'
alias gc!='git commit --verbose --amend'
alias gcn!='git commit --verbose --no-edit --amend'
alias gcam='git commit --all --message'
alias gcmsg='git commit --message'

alias gb='git branch'
alias gba='git branch --all'
alias gbd='git branch --delete'
alias gbD='git branch --delete --force'
alias gco='git checkout'
alias gcb='git checkout -b'
alias gcm='git checkout $(git_main_branch)'
alias gsw='git switch'
alias gswc='git switch --create'
alias gswm='git switch $(git_main_branch)'

alias gd='git diff'
alias gds='git diff --staged'
alias glo='git log --oneline --decorate'
alias glog='git log --oneline --decorate --graph'
alias gloga='git log --oneline --decorate --graph --all'
alias glg='git log --stat'

alias gf='git fetch'
alias gfa='git fetch --all --tags --prune'
alias gl='git pull'
alias gp='git push'
alias gpf='git push --force-with-lease --force-if-includes'
alias gpsup='git push --set-upstream origin $(git_current_branch)'
alias grv='git remote --verbose'

alias gm='git merge'
alias gma='git merge --abort'
alias gmom='git merge origin/$(git_main_branch)'
alias grb='git rebase'
alias grba='git rebase --abort'
alias grbc='git rebase --continue'
alias grbi='git rebase --interactive'
alias grbm='git rebase $(git_main_branch)'
alias gcp='git cherry-pick'
alias gcpa='git cherry-pick --abort'
alias gcpc='git cherry-pick --continue'

alias grs='git restore'
alias grst='git restore --staged'
alias grh='git reset'
alias grhh='git reset --hard'

alias gsta='git stash push'
alias gstp='git stash pop'
alias gstl='git stash list'
alias gsts='git stash show --patch'
alias gstd='git stash drop'

alias gwt='git worktree'
alias gwta='git worktree add'
alias gwtls='git worktree list'
alias gwtrm='git worktree remove'

# npm
alias npmS='npm install --save'
alias npmD='npm install --save-dev'
alias npmg='npm install --global'
alias npmO='npm outdated'
alias npmL='npm list'
alias npmL0='npm list --depth=0'
alias npmst='npm start'
alias npmt='npm test'
alias npmR='npm run'
alias npmrd='npm run dev'
alias npmrb='npm run build'

# Base64, from arguments or stdin
e64() {
  if (( $# )); then printf '%s' "$*" | base64; else base64; fi
}

d64() {
  if (( $# )); then printf '%s' "$*" | base64 --decode; else base64 --decode; fi
}
