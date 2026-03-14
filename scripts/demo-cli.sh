#!/usr/bin/env bash

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
STATE_DIR="${STATE_DIR:-.demo-state}"
PASSWORD="${DEFAULT_PASSWORD:-Password@123}"

mkdir -p "${STATE_DIR}"

json_get() {
  python3 - "$1" "$2" <<'PY'
import json, sys
data = json.loads(sys.argv[1])
path = sys.argv[2].split(".")
value = data
for part in path:
    if part.isdigit():
        value = value[int(part)]
    else:
        value = value.get(part, "")
print(value if value is not None else "")
PY
}

slugify() {
  echo "$1" | tr '[:upper:]' '[:lower:]' | tr ' ' '-' | tr -cd 'a-z0-9-_'
}

customer_email() {
  local customer_ref="$1"
  local number="${customer_ref#customer}"
  echo "buyer${number}@scalify.com"
}

customer_name() {
  local customer_ref="$1"
  local number="${customer_ref#customer}"
  echo "Buyer ${number}"
}

save_state() {
  local key="$1"
  local value="$2"
  printf '%s' "$value" > "${STATE_DIR}/${key}"
}

load_state() {
  local key="$1"
  if [[ -f "${STATE_DIR}/${key}" ]]; then
    cat "${STATE_DIR}/${key}"
  fi
}

post_json() {
  local path="$1"
  local payload="$2"
  shift 2
  curl -sS -X POST "${BASE_URL}${path}" -H "Content-Type: application/json" "$@" -d "$payload"
}

get_json() {
  local path="$1"
  shift
  curl -sS "${BASE_URL}${path}" "$@"
}

ensure_admin_token() {
  local token
  token="$(load_state admin.token)"
  if [[ -z "${token}" ]]; then
    echo "Admin token not found. Run: login admin"
    exit 1
  fi
  printf '%s' "$token"
}

ensure_customer_token() {
  local customer_ref="$1"
  local token
  token="$(load_state "${customer_ref}.token")"
  if [[ -z "${token}" ]]; then
    echo "Token for ${customer_ref} not found. Run: login ${customer_ref}"
    exit 1
  fi
  printf '%s' "$token"
}

command_create() {
  local target="${1:-}"
  case "${target}" in
    admin)
      local response
      response="$(post_json "/api/users/auth/register" '{
        "email":"admin@scalify.com",
        "password":"'"${PASSWORD}"'",
        "fullName":"Admin User",
        "role":"ADMIN"
      }')"
      echo "${response}"
      ;;
    customer*)
      local email name response
      email="$(customer_email "${target}")"
      name="$(customer_name "${target}")"
      response="$(post_json "/api/users/auth/register" '{
        "email":"'"${email}"'",
        "password":"'"${PASSWORD}"'",
        "fullName":"'"${name}"'",
        "role":"CUSTOMER"
      }')"
      echo "${response}"
      ;;
    *)
      echo "Usage: create admin | create customer1"
      ;;
  esac
}

command_login() {
  local target="${1:-}"
  case "${target}" in
    admin)
      local response token
      response="$(post_json "/api/users/auth/login" '{
        "email":"admin@scalify.com",
        "password":"'"${PASSWORD}"'"
      }')"
      token="$(json_get "${response}" "accessToken")"
      if [[ -z "${token}" ]]; then
        echo "${response}"
        echo "Admin login did not return a token."
        exit 1
      fi
      save_state "admin.token" "${token}"
      echo "${response}"
      ;;
    customer*)
      local email response token
      email="$(customer_email "${target}")"
      response="$(post_json "/api/users/auth/login" '{
        "email":"'"${email}"'",
        "password":"'"${PASSWORD}"'"
      }')"
      token="$(json_get "${response}" "accessToken")"
      if [[ -z "${token}" ]]; then
        echo "${response}"
        echo "Login for ${target} did not return a token."
        exit 1
      fi
      save_state "${target}.token" "${token}"
      echo "${response}"
      ;;
    *)
      echo "Usage: login admin | login customer1"
      ;;
  esac
}

command_add() {
  local noun="${1:-}"
  case "${noun}" in
    product)
      shift
      if [[ $# -lt 5 ]]; then
        echo 'Usage: add product <sku> "<name>" <price> <quantity> <category> ["description"]'
        exit 1
      fi
      local sku="$1"
      local name="$2"
      local price="$3"
      local quantity="$4"
      local category="$5"
      local description="${6:-${name} description}"
      local admin_token response product_id
      admin_token="$(ensure_admin_token)"
      response="$(post_json "/api/products" '{
        "sku":"'"${sku}"'",
        "name":"'"${name}"'",
        "description":"'"${description}"'",
        "price":'"${price}"',
        "availableQuantity":'"${quantity}"',
        "category":"'"${category}"'"
      }' -H "Authorization: Bearer ${admin_token}")"
      product_id="$(json_get "${response}" "id")"
      if [[ -n "${product_id}" ]]; then
        save_state "product-${product_id}.json" "${response}"
        save_state "product-last-id" "${product_id}"
      fi
      echo "${response}"
      ;;
    *)
      echo 'Usage: add product <sku> "<name>" <price> <quantity> <category> ["description"]'
      ;;
  esac
}

command_list() {
  local noun="${1:-}"
  case "${noun}" in
    products)
      get_json "/api/products"
      ;;
    notifications)
      local target="${2:-}"
      if [[ -z "${target}" || "${target}" != customer* ]]; then
        echo "Usage: list notifications customer1"
        exit 1
      fi
      local token
      token="$(ensure_customer_token "${target}")"
      get_json "/api/notifications/me" -H "Authorization: Bearer ${token}"
      ;;
    *)
      echo "Usage: list products | list notifications customer1"
      ;;
  esac
}

command_place() {
  local noun="${1:-}"
  if [[ "${noun}" != "order" ]]; then
    echo 'Usage: place order customer1 1:2 2:1'
    exit 1
  fi
  local customer_ref="${2:-}"
  shift 2 || true
  if [[ -z "${customer_ref}" || "${customer_ref}" != customer* || $# -lt 1 ]]; then
    echo 'Usage: place order customer1 1:2 2:1'
    exit 1
  fi

  local token items_json=""
  token="$(ensure_customer_token "${customer_ref}")"

  local first=1
  for pair in "$@"; do
    local product_id quantity product_json product_name unit_price
    product_id="${pair%%:*}"
    quantity="${pair##*:}"
    product_json="$(get_json "/api/products/${product_id}")"
    product_name="$(json_get "${product_json}" "name")"
    unit_price="$(json_get "${product_json}" "price")"
    if [[ ${first} -eq 0 ]]; then
      items_json+=","
    fi
    items_json+='{"productId":'"${product_id}"',"productName":"'"${product_name}"'","quantity":'"${quantity}"',"unitPrice":'"${unit_price}"'}'
    first=0
  done

  local response order_id
  response="$(post_json "/api/orders" '{
    "currency":"INR",
    "shippingAddress":"Demo Address for '"${customer_ref}"'",
    "items":['"${items_json}"']
  }' -H "Authorization: Bearer ${token}")"
  order_id="$(json_get "${response}" "id")"
  if [[ -n "${order_id}" ]]; then
    save_state "${customer_ref}.last-order-id" "${order_id}"
    save_state "order-${order_id}.json" "${response}"
  fi
  echo "${response}"
}

command_get() {
  local noun="${1:-}"
  case "${noun}" in
    order)
      local order_id="${2:-}"
      local customer_ref="${3:-}"
      local token
      if [[ -z "${order_id}" ]]; then
        echo "Usage: get order <orderId> customer1"
        exit 1
      fi
      if [[ -n "${customer_ref}" && "${customer_ref}" == customer* ]]; then
        token="$(ensure_customer_token "${customer_ref}")"
        get_json "/api/orders/${order_id}" -H "Authorization: Bearer ${token}"
      else
        get_json "/api/orders/${order_id}"
      fi
      ;;
    payment)
      local order_id="${2:-}"
      local customer_ref="${3:-}"
      local token
      if [[ -z "${order_id}" ]]; then
        echo "Usage: get payment <orderId> customer1"
        exit 1
      fi
      token="$(ensure_customer_token "${customer_ref}")"
      get_json "/api/payments/order/${order_id}" -H "Authorization: Bearer ${token}"
      ;;
    me)
      local target="${2:-}"
      if [[ "${target}" == customer* ]]; then
        local token
        token="$(ensure_customer_token "${target}")"
        get_json "/api/users/me" -H "Authorization: Bearer ${token}"
      else
        echo "Usage: get me customer1"
      fi
      ;;
    *)
      echo "Usage: get order <orderId> customer1 | get payment <orderId> customer1 | get me customer1"
      ;;
  esac
}

command_show() {
  local noun="${1:-}"
  local target="${2:-}"
  case "${noun}" in
    token)
      local token=""
      case "${target}" in
        admin)
          token="$(load_state "admin.token")"
          ;;
        customer*)
          token="$(load_state "${target}.token")"
          ;;
        *)
          echo "Usage: show token admin | show token customer1"
          return
          ;;
      esac
      if [[ -z "${token}" ]]; then
        echo "No saved token found for ${target}. Run: login ${target}"
        return
      fi
      printf '%s\n' "${token}"
      ;;
    *)
      echo "Usage: show token admin | show token customer1"
      ;;
  esac
}

show_help() {
  cat <<'EOF'
Commands:
  create admin
  login admin
  create customer1
  login customer1
  add product SKU-1001 "Mechanical Keyboard" 5499 10 Accessories "Wireless keyboard"
  list products
  place order customer1 1:1 2:2
  get order 1 customer1
  get payment 1 customer1
  list notifications customer1
  get me customer1
  show token admin
  show token customer1
  help
  exit

Notes:
  - customer1 maps to buyer1@scalify.com
  - customer2 maps to buyer2@scalify.com
  - login stores tokens in .demo-state/
EOF
}

run_command() {
  local line="$1"
  if [[ -z "${line}" ]]; then
    return 0
  fi
  local cmd
  cmd="$(printf '%s\n' "${line}" | awk '{print $1}')"
  case "${cmd}" in
    create)
      # shellcheck disable=SC2206
      local args=(${line})
      command_create "${args[1]:-}"
      ;;
    login)
      # shellcheck disable=SC2206
      local args=(${line})
      command_login "${args[1]:-}"
      ;;
    add)
      eval "set -- ${line#add }"
      command_add "$@"
      ;;
    list)
      # shellcheck disable=SC2206
      local args=(${line})
      command_list "${args[1]:-}" "${args[2]:-}"
      ;;
    place)
      # shellcheck disable=SC2086
      eval "set -- ${line#place }"
      command_place "$@"
      ;;
    get)
      # shellcheck disable=SC2206
      local args=(${line})
      command_get "${args[1]:-}" "${args[2]:-}" "${args[3]:-}"
      ;;
    show)
      # shellcheck disable=SC2206
      local args=(${line})
      command_show "${args[1]:-}" "${args[2]:-}"
      ;;
    help)
      show_help
      ;;
    exit|quit)
      exit 0
      ;;
    *)
      echo "Unknown command. Type: help"
      ;;
  esac
}

if [[ $# -gt 0 ]]; then
  run_command "$*"
  exit 0
fi

show_help
while true; do
  printf 'demo> '
  IFS= read -r line || break
  run_command "${line}"
done
