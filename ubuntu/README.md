# Ubuntu

Sets up the same zsh, tmux and Neovim environment as macOS on an Ubuntu machine
or VM. Everything specific to Ubuntu lives in this directory; the macOS setup
does not read anything from it.

## Install

Requires Ubuntu 26.04 or later.

```bash
sudo apt update && sudo apt install -y git ansible-core
git clone <this repo> ~/dotfiles
cd ~/dotfiles
LC_ALL=C.UTF-8 ansible-playbook ubuntu/install.yml   # add -K if sudo needs a password
```

VMs created with `t ui vm` (Lima or DigitalOcean) run all of this on their own.

Log out and back in afterwards to land in zsh. Re-run the playbook at any time to
upgrade everything except the mise tools, which are pinned (see below). Existing dotfiles that are in the way are moved to
`<path>.pre-dotfiles.<timestamp>`.

## Where packages come from

| Source                   | Packages                                                                                                                                            |
| ------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| mise (pinned releases)   | acli, awscli, babashka, bat, clojure, delta, fd, fzf, gh, go, jq, lazygit, maven, mkcert, neovim, pnpm, ripgrep, rust, tmux, tree-sitter; node and java versions are set in the config |
| npm (7+ days old)        | neovim provider, claude-code, corepack                                                                                                              |
| PPAs                     | git (git-core/ppa), mise (jdxcode/mise; on arm64, which the PPA lacks, the mise.jdx.dev apt repository)                                             |
| Ubuntu archive           | zsh, stow, clangd, build-essential and other base packages                                                                                          |

Edit `stow/mise/.config/mise/config.toml` to change the mise tools. Their exact
versions are pinned in `mise.lock` next to it. To upgrade them, run
`mise lock --global --bump && mise install` and commit the lockfile.

mise, npm and pnpm only install releases that are at least 7 days old.

## Layout

- `install.yml` - Ansible playbook. Tags: `packages`, `submodules`, `stow`,
  `nvim`, `shell`, `mise_tools`, `scripts`
- `bin/` - Linux stand-ins for macOS commands: `pbcopy` (OSC 52) and `gxargs`
- `scripts/` - Helpers used by the playbook

All config is linked from the top-level `stow/`, so a change there applies to macOS
and Ubuntu. These files handle the differences:

- `stow/zsh/.zshenv` has a branch per system; the Ubuntu one sets `PATH` and
  `DOTFILES_DIR`
- `stow/git/.gitconfig_ubuntu` sets the git credential helper. Stow ignores it (see
  `.stow-local-ignore`); only `install.yml` links it, and `.gitconfig` loads it
  when it exists
- `stow/pnpm` has the macOS path; `install.yml` links its `config.yaml` to
  `~/.config/pnpm`

Put machine-specific settings in `~/.zshrc_local`.
