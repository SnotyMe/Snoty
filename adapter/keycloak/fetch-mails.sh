curl http://localhost:3000/__nuxt-email-renderer/api/render \
  -X POST \
  -H 'Accept: application/json' \
  -H 'Content-Type: application/json' \
  --data-raw '{"name":"onboarding.vue","pretty":true}' \
  | jq -r '.html' > src/main/resources/mail/onboarding.html
