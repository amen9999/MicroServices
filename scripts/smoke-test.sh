#!/usr/bin/env bash
# Tests the running stack through the gateway, like a real client. Needs curl and jq.
# It stops book-service for a moment to test what happens during an outage.
set -euo pipefail
cd "$(dirname "$0")/.."

set -a
source .env
set +a

GATEWAY=http://localhost:8888
TOKEN=
BODY=

# request METHOD PATH EXPECTED_STATUS [JSON]
request() {
  local args=(-s -m 20 -X "$1" -w '\n%{http_code}' "$GATEWAY$2")
  [ -n "$TOKEN" ] && args+=(-H "Authorization: Bearer $TOKEN")
  [ $# -ge 4 ] && args+=(-H 'Content-Type: application/json' -d "$4")
  local answer status
  answer=$(curl "${args[@]}") || true
  status=${answer##*$'\n'}
  BODY=${answer%$'\n'*}
  if [ "$status" != "$3" ]; then
    echo "FAIL  $1 $2: expected $3, got $status: $BODY"
    exit 1
  fi
  echo "ok    $1 $2 -> $status"
}

# wait_for EXPECTED_STATUS CURL_ARGUMENTS...: the services need a few seconds to find each other in Eureka
wait_for() {
  local expected=$1 status
  shift
  for _ in $(seq 60); do
    status=$(curl -s -m 20 -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$@") || true
    [ "$status" = "$expected" ] && return
    sleep 1
  done
  echo "FAIL  $*: still $status instead of $expected after 60 tries"
  exit 1
}

# Book 999999 doesn't exist, so 404 means that member-service has reached book-service
wait_for_services() {
  wait_for 200 "$GATEWAY/books"
  wait_for 404 "$GATEWAY/members/1/loans" -H 'Content-Type: application/json' -d '{"bookId": 999999}'
}

# The book of this test is on loan, so 409 means that book-service has reached member-service
wait_for_loan_check() {
  wait_for 409 "$GATEWAY/books/$book" -X DELETE
}

echo "Security"
request GET /books 401
request POST /auth/login 401 '{"username": "nobody", "password": "wrong"}'
request POST /auth/login 200 "$(jq -n '{username: env.APP_USERNAME, password: env.APP_PASSWORD}')"
TOKEN=$(jq -r .accessToken <<<"$BODY")
wait_for_services

echo "Books and members"
request GET /books 200
request GET /books/999999 404
request POST /books 201 '{"title": "Dune", "author": "Frank Herbert"}'
book=$(jq .id <<<"$BODY")
request GET /members/1 200

echo "Loans: member-service calls book-service"
request POST /members/1/loans 201 "{\"bookId\": $book}"
loan=$(jq .id <<<"$BODY")
request POST /members/2/loans 409 "{\"bookId\": $book}"
request POST /members/1/loans 404 '{"bookId": 999999}'
wait_for_loan_check
request DELETE "/books/$book" 409
request DELETE "/members/1/loans/$loan" 204

echo "Outage of book-service"
docker compose stop book-service
request POST /members/1/loans 503 "{\"bookId\": $book}"
request GET /members/1/loans 200
docker compose start book-service
wait_for_services
request GET "/books/$book" 200 # Still in the database after the restart
request POST /members/1/loans 201 "{\"bookId\": $book}"
loan=$(jq .id <<<"$BODY")
wait_for_loan_check
request DELETE "/members/1/loans/$loan" 204
request DELETE "/books/$book" 204

echo "Everything works"
