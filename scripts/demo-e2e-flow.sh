#!/usr/bin/env bash

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@scalify.com}"
CUSTOMER_EMAIL="${CUSTOMER_EMAIL:-buyer@scalify.com}"
DEFAULT_PASSWORD="${DEFAULT_PASSWORD:-Password@123}"

if ! command -v curl >/dev/null 2>&1; then
  echo "curl is required"
  exit 1
fi

if ! command -v python3 >/dev/null 2>&1; then
  echo "python3 is required"
  exit 1
fi

parse_json_field() {
  local json_input="$1"
  local field_name="$2"
  python3 -c 'import json,sys; data=json.loads(sys.argv[1]); print(data.get(sys.argv[2], ""))' "$json_input" "$field_name"
}

print_section() {
  local title="$1"
  printf '\n%s\n' "==== $title ===="
}

post_json() {
  local path="$1"
  local payload="$2"
  shift 2
  curl -sS -X POST "${BASE_URL}${path}" \
    -H "Content-Type: application/json" \
    "$@" \
    -d "$payload"
}

get_json() {
  local path="$1"
  shift
  curl -sS "${BASE_URL}${path}" "$@"
}

print_section "Register admin user"
ADMIN_REGISTER_RESPONSE="$(post_json "/api/users/auth/register" '{
  "email":"'"${ADMIN_EMAIL}"'",
  "password":"'"${DEFAULT_PASSWORD}"'",
  "fullName":"Admin User",
  "role":"ADMIN"
}')"
echo "$ADMIN_REGISTER_RESPONSE"

print_section "Register customer user"
CUSTOMER_REGISTER_RESPONSE="$(post_json "/api/users/auth/register" '{
  "email":"'"${CUSTOMER_EMAIL}"'",
  "password":"'"${DEFAULT_PASSWORD}"'",
  "fullName":"Buyer User",
  "role":"CUSTOMER"
}')"
echo "$CUSTOMER_REGISTER_RESPONSE"

print_section "Login admin"
ADMIN_LOGIN_RESPONSE="$(post_json "/api/users/auth/login" '{
  "email":"'"${ADMIN_EMAIL}"'",
  "password":"'"${DEFAULT_PASSWORD}"'"
}')"
echo "$ADMIN_LOGIN_RESPONSE"
ADMIN_TOKEN="$(parse_json_field "$ADMIN_LOGIN_RESPONSE" "accessToken")"

print_section "Create product as admin"
PRODUCT_RESPONSE="$(post_json "/api/products" '{
  "sku":"SKU-1001",
  "name":"Mechanical Keyboard",
  "description":"Wireless keyboard",
  "price":5499.00,
  "availableQuantity":10,
  "category":"Accessories"
}' -H "Authorization: Bearer ${ADMIN_TOKEN}")"
echo "$PRODUCT_RESPONSE"
PRODUCT_ID="$(parse_json_field "$PRODUCT_RESPONSE" "id")"

print_section "Login customer"
CUSTOMER_LOGIN_RESPONSE="$(post_json "/api/users/auth/login" '{
  "email":"'"${CUSTOMER_EMAIL}"'",
  "password":"'"${DEFAULT_PASSWORD}"'"
}')"
echo "$CUSTOMER_LOGIN_RESPONSE"
CUSTOMER_TOKEN="$(parse_json_field "$CUSTOMER_LOGIN_RESPONSE" "accessToken")"

print_section "Place order"
ORDER_RESPONSE="$(post_json "/api/orders" '{
  "currency":"INR",
  "shippingAddress":"Bengaluru, India",
  "items":[
    {
      "productId":'"${PRODUCT_ID:-1}"',
      "productName":"Mechanical Keyboard",
      "quantity":1,
      "unitPrice":5499.00
    }
  ]
}' -H "Authorization: Bearer ${CUSTOMER_TOKEN}")"
echo "$ORDER_RESPONSE"
ORDER_ID="$(parse_json_field "$ORDER_RESPONSE" "id")"

print_section "Fetch order"
ORDER_FETCH_RESPONSE="$(get_json "/api/orders/${ORDER_ID}" -H "Authorization: Bearer ${CUSTOMER_TOKEN}")"
echo "$ORDER_FETCH_RESPONSE"

print_section "Fetch payment"
PAYMENT_RESPONSE="$(get_json "/api/payments/order/${ORDER_ID}" -H "Authorization: Bearer ${CUSTOMER_TOKEN}")"
echo "$PAYMENT_RESPONSE"

print_section "Fetch notifications"
NOTIFICATION_RESPONSE="$(get_json "/api/notifications/me" -H "Authorization: Bearer ${CUSTOMER_TOKEN}")"
echo "$NOTIFICATION_RESPONSE"

print_section "Demo summary"
printf 'Base URL: %s\n' "$BASE_URL"
printf 'Product ID: %s\n' "$PRODUCT_ID"
printf 'Order ID: %s\n' "$ORDER_ID"
printf 'MailHog UI: http://localhost:8025\n'
