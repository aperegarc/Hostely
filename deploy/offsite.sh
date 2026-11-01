#!/bin/sh
# Copia diaria de /backups a otro sitio (Hetzner Storage Box, S3, B2…) con rclone.
# Configuración por variables (ver docs/deploy.md): OFFSITE_REMOTE=offsite:hostely y RCLONE_CONFIG_OFFSITE_*.
# Deja /backups/.offsite-ok con la hora de la última copia buena: el resumen diario avisa si se queda vieja.
set -eu

sync_offsite() {
  if [ -z "${OFFSITE_REMOTE:-}" ]; then
    echo "OFFSITE_REMOTE vacío: las copias solo están en este servidor" >&2
    return 1
  fi
  rclone copy /backups "$OFFSITE_REMOTE" --exclude ".offsite-ok" --transfers 2 --retries 5
  rclone delete "$OFFSITE_REMOTE" --min-age "${OFFSITE_KEEP_DAYS:-30}d"
  date -u +%Y-%m-%dT%H:%M:%SZ > /backups/.offsite-ok
  echo "offsite $(cat /backups/.offsite-ok) ok"
}

# Una hora después del volcado nocturno del servicio backup.
sleep "${OFFSITE_DELAY_SECONDS:-3600}"
while true; do
  sync_offsite || echo "offsite failed" >&2
  sleep 86400
done
