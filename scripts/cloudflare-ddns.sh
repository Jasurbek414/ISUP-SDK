#!/bin/bash
# ============================================================
# Cloudflare DDNS Script — IP o'zgarganda avtomatik yangilaydi
# Har 5 daqiqada cron orqali ishga tushiriladi
# ============================================================

# ===== SOZLAMALAR (O'ZGARTIRING!) =====
CF_API_TOKEN="sizning_cloudflare_api_token"   # Cloudflare API token
CF_ZONE_ID="sizning_zone_id"                  # Domain zone ID
CF_RECORD_NAME="isup.sizning-domen.uz"        # Subdomen nomi
# ======================================

LOG_FILE="/var/log/ddns-update.log"

# Hozirgi tashqi IP ni olish
CURRENT_IP=$(curl -s https://api.ipify.org)

# Cloudflare dagi IP ni olish
CF_RECORD=$(curl -s -X GET \
  "https://api.cloudflare.com/client/v4/zones/${CF_ZONE_ID}/dns_records?name=${CF_RECORD_NAME}&type=A" \
  -H "Authorization: Bearer ${CF_API_TOKEN}" \
  -H "Content-Type: application/json")

CF_IP=$(echo "$CF_RECORD" | grep -o '"content":"[^"]*"' | head -1 | cut -d'"' -f4)
RECORD_ID=$(echo "$CF_RECORD" | grep -o '"id":"[^"]*"' | head -1 | cut -d'"' -f4)

# IP o'zgarganmi tekshirish
if [ "$CURRENT_IP" == "$CF_IP" ]; then
  echo "$(date): IP o'zgarmagan ($CURRENT_IP)" >> "$LOG_FILE"
  exit 0
fi

# Yangi IP ni Cloudflare ga yozish
UPDATE=$(curl -s -X PUT \
  "https://api.cloudflare.com/client/v4/zones/${CF_ZONE_ID}/dns_records/${RECORD_ID}" \
  -H "Authorization: Bearer ${CF_API_TOKEN}" \
  -H "Content-Type: application/json" \
  --data "{\"type\":\"A\",\"name\":\"${CF_RECORD_NAME}\",\"content\":\"${CURRENT_IP}\",\"ttl\":60,\"proxied\":false}")

echo "$(date): IP YANGILANDI! $CF_IP -> $CURRENT_IP" >> "$LOG_FILE"
echo "$UPDATE" >> "$LOG_FILE"
