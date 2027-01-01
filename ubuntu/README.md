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
upgrade everything. Existing dotfiles that are in the way are moved to
`<path>.pre-dotfiles.<timestamp>`.

## Where packages come from

| Source                   | Packages                                                                                                                                            |
| ------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------- |
| Built from upstream tags | neovim, tmux                                                                                                                                        |
| mise (latest releases)   | awscli, babashka, bat, clojure, delta, fd, fzf, gh, go, jq, lazygit, pnpm, ripgrep, rust, tree-sitter; node and java versions are set in the config |
| npm (latest)             | neovim provider, claude-code, corepack                                                                                                              |
| PPAs                     | git (git-core/ppa), mise (jdxcode/mise; on arm64, which the PPA lacks, the mise.jdx.dev apt repository)                                             |
| Ubuntu archive           | zsh, stow, clangd, build dependencies and other base packages                                                                                       |

Edit `stow/mise/.config/mise/config.toml` to change the mise tools.

### Source builds

`scripts/build_from_source` installs to `/opt/<tool>/<tag>` and links the active
version into `/usr/local/bin`. It does nothing when that version is already built.

```bash
# Build a specific version
ansible-playbook ubuntu/install.yml --tags source -e neovim_version=<tag>

# Or directly
sudo ubuntu/scripts/build_from_source neovim <tag>
```

Older versions are kept, so asking for one again only switches the link.

## Layout

- `install.yml` - Ansible playbook. Tags: `packages`, `source`, `submodules`,
  `stow`, `nvim`, `shell`, `mise_tools`, `ssh`, `scripts`
- `bin/` - Linux stand-ins for macOS commands: `pbcopy` (OSC 52) and `gxargs`
- `scripts/` - Helpers used by the playbook

All config is linked from the top-level `stow/`, so a change there applies to macOS
and Ubuntu. Three files there handle the differences:

- `stow/zsh/.zshenv` has a branch per system; the Ubuntu one sets `PATH` and
  `DOTFILES_DIR`
- `stow/zsh/.zshrc_ubuntu` replaces the macOS paths set in `.zshrc`
- `stow/git/.gitconfig_ubuntu` sets the git credential helper

Stow ignores the last two (see `.stow-local-ignore`). Only `install.yml` links them,
and `.zshrc` and `.gitconfig` load them when they exist.

Put machine-specific settings in `~/.zshrc_local`.
