#!/usr/bin/env bash
set -euo pipefail

DATA_VOLUME_NAME="supabase_db_mysustainablecity"
STORAGE_VOLUME_NAME="supabase_storage_mysustainablecity"
TEMP_MOUNT="/tmp/storage_mount"  # temporary mount point
ROOT="C:/dev/mysustainablecity/migration"

# Data volume
echo "Creating data volume data"
docker volume create "$DATA_VOLUME_NAME"

echo "Mounting volume temporarily..."
mkdir -p "$TEMP_MOUNT"
docker run --rm \
  -v "$DATA_VOLUME_NAME":/data \
  -v "$ROOT/data":/host_data\
  alpine sh -c "cp -r /host_data/* /data/"

echo "Files copied into Docker volume data"

echo "Creating storage volume data"
docker volume create "$STORAGE_VOLUME_NAME"

echo "Mounting volume temporarily..."
mkdir -p "$TEMP_MOUNT"
docker run --rm \
  -v "$STORAGE_VOLUME_NAME":/storage \
  -v "$ROOT/storage":/host_storage\
  alpine sh -c "cp -r /host_storage/* /storage/"

echo "Files copied into Docker volume storage"
echo "Migration complete"
