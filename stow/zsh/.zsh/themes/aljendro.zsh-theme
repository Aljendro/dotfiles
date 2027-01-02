# aljendro.zsh-theme

# You can set your computer name in the ~/.box-name file if you want.

# Borrowing shamelessly from oh-my-zsh themes:
#   fino

function box_name {
    [ -f ~/.box-name ] && cat ~/.box-name || echo ${SHORT_HOST:-$HOST}
}

# Reads a profile's setting straight from the AWS config file, because the aws CLI
# takes about 0.3s and this runs on every prompt
function aws_config_value {
  awk -v profile="$1" -v key="$2" '
    /^[ \t]*\[/ {
      gsub(/^[ \t]*\[[ \t]*(profile[ \t]+)?|[ \t]*\].*$/, "")
      gsub(/"/, "")
      in_profile = ($0 == profile)
      next
    }
    in_profile && $0 ~ "^" key "[ \t]*=" { sub(/^[^=]*=[ \t]*/, ""); print; exit }
  ' "${AWS_CONFIG_FILE:-$HOME/.aws/config}" 2>/dev/null
}

function tdtk_env_name {
  if [[ ! -z "$TDTK_ENV" ]]; then
    if [[ "$TDTK_ENV" = "prod" || "$TDTK_ENV" = "preprod" || "$TDTK_ENV" = "preprod2" ]]; then
      THEME_PROFILE_NAME=$THEME_PROFILE_PROD_NAME
    else
      THEME_PROFILE_NAME=$THEME_PROFILE_NONPROD_NAME
    fi

    # Written by `t mfa`
    EXPIRATION_TIME=$(aws_config_value "$THEME_PROFILE_NAME" session_expiration)
    NOW=$(date -u +"%Y-%m-%dT%H:%M:%SZ")
    if [[ "$EXPIRATION_TIME" > "$NOW" ]]; then
      IS_SIGNED_IN="%F{green}✔%F"
    else
      IS_SIGNED_IN="%F{red}✘%F"
    fi
    echo "%F{250}TDTK_ENV%F %F{245}($(echo $TDTK_ENV) $IS_SIGNED_IN%F{245} )%F"
  else
    echo ''
  fi
}

function node_env_name {
  echo "%F{250}Node%F %F{245}($(node -v))%F"
}

function go_env_name {
  EXTRACTED_VERSION=$(go version | cut -d" " -f 3 | sed 's/go//g')
  echo "%F{250}Go%F %F{245}($EXTRACTED_VERSION)%F"
}

function java_env_name {
  EXTRACTED_VERSION=$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')
  echo "%F{250}Java%F %F{245}($EXTRACTED_VERSION)%F"
}

function rust_env_name {
  EXTRACTED_VERSION=$(rustc --version | cut -d" " -f2)
  echo "%F{250}Rust%F %F{245}($EXTRACTED_VERSION)%F"
}

function load_env_vars {
  echo "
│ $(tdtk_env_name)%{$reset_color%}"
}

function load_env_info {
  if [[ "$LOAD_ENV_INFO" -eq 1 ]]; then
    echo "
│ $(node_env_name) $(rust_env_name) $(go_env_name)%{$reset_color%}"
  else
    echo ""
  fi
}

local load_env_vars_line='$(load_env_vars)'
local load_env_line='$(load_env_info)'
local git_info='$(git_prompt_info)'

PROMPT="
╭─%F{green}%n%F%F{247}@%F%F{33}$(box_name)%{$reset_color%} ${git_info}
│ %B%F{226}%~%{$reset_color%}${load_env_vars_line}${load_env_line}
╰─%(?:%B%F{green}λ:%B%F{red}λ)%{$reset_color%} "

RPROMPT="[%D{%Y-%m-%dT%H:%M:%S%z}]"

ZSH_THEME_GIT_PROMPT_PREFIX="%F{255}"
ZSH_THEME_GIT_PROMPT_SUFFIX="%{$reset_color%}"
ZSH_THEME_GIT_PROMPT_DIRTY="%F{202}✘"
ZSH_THEME_GIT_PROMPT_CLEAN="%F{040}✔"
