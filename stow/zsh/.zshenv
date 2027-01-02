export LANG=en_US.UTF-8
export EDITOR=nvim
export TMPDIR="$HOME/tempfiles/"
export RIPGREP_CONFIG_PATH="$HOME/.ripgrep"
# Only install npm packages published at least 7 days ago. Set here because npm
# login writes tokens to ~/.npmrc, so that file should not be linked to this repo
export NPM_CONFIG_MIN_RELEASE_AGE=7

case "$OSTYPE" in
darwin*)
  export DOTFILES_DIR=~/dotfiles
  export JAVA_HOME="/Library/Java/JavaVirtualMachines/openjdk.jdk/Contents/Home"
  export HOMEBREW_NO_ANALYTICS=1
  export PATH="$DOTFILES_DIR/bin:$PATH"
  typeset -U path
  ;;

linux*)
  skip_global_compinit=1  # completion.zsh runs compinit, so Ubuntu does not need to
  export DOTFILES_DIR="${${(%):-%x}:A:h:h:h}"
  export JAVA_HOME="$HOME/.local/share/mise/installs/java/latest"
  export PNPM_HOME="$HOME/.local/share/pnpm"
  if [[ -f "$HOME/Zscaler/Zscaler-AWS.pem" ]]; then
    export AWS_CA_BUNDLE="$HOME/Zscaler/Zscaler-AWS.pem"
    export NODE_EXTRA_CA_CERTS="$HOME/Zscaler/Zscaler-AWS.pem"
    export SSL_CERT_FILE="$HOME/Zscaler/Zscaler-AWS.pem"
    export REQUESTS_CA_BUNDLE="$HOME/Zscaler/Zscaler-AWS.pem"
  fi

  # Only on first entry, so nested shells keep PATH changes made by their parent
  if (( ! ${path[(Ie)$DOTFILES_DIR/ubuntu/bin]} )); then
    path=(
      "$HOME/.local/bin"
      "$DOTFILES_DIR/ubuntu/bin"
      "$DOTFILES_DIR/bin"
      "$HOME/.local/share/mise/shims"
      "$HOME/.cargo/bin"
      $path
    )
    export PATH
  fi
  ;;
esac
