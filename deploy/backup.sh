#!/bin/sh
# Nightly database dump + uploads archive into /backups, pruned after BACKUP_KEEP_DAYS.
# Copy /backups off the server (Hetzner Storage Box, S3…) — a backup on the same disk is not a backup.
set -eu

run_backup() {
  stamp=$(date -u +%Y%m%dT%H%M%SZ)
  pg_dump --format=custom --file="/backups/db-$stamp.dump"
  tar -czf "/backups/uploads-$stamp.tar.gz" -C /data uploads
  find /backups -type f -mtime +"${BACKUP_KEEP_DAYS:-14}" -delete
  echo "backup $stamp ok"
}

while true; do
  run_backup || echo "backup failed" >&2
  sleep 86400
done
