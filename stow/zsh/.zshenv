case "$OSTYPE" in
darwin*)
  . "$HOME/.cargo/env"
  ;;

linux*)
  # Read by every zsh, including non-interactive ones (ssh host cmd, tmux popups),
  # so tools resolve the same way everywhere

  # oh-my-zsh runs compinit itself; stop Ubuntu's /etc/zsh/zshrc from doing it too
  skip_global_compinit=1

  # ~/.zshenv is a symlink to <dotfiles>/stow/zsh/.zshenv
  export DOTFILES_DIR="${${(%):-%x}:A:h:h:h}"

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
