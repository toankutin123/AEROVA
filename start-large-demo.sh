#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
if ! docker info >/dev/null 2>&1; then
  printf '%s\n' 'Hãy khởi động Docker rồi chạy lại.' >&2
  exit 1
fi
if [[ ! -f .env ]]; then cp .env.example .env; fi
# Bật cho riêng lần chạy này; giữ nguyên .env, API key và volume.
export LARGE_DEMO_DATA=true
printf '%s\n' 'Đang build và nạp bộ dữ liệu lớn. Lần đầu có thể mất vài phút.'
if ! docker compose up -d --build --pull always || ! docker compose wait db-seed; then
  docker compose logs --tail 60 db-seed backend postgres
  exit 1
fi
# Xác minh exit code của container seed trước khi báo hoàn tất.
seed_containers=$(docker compose ps -a -q db-seed)
if [[ -z "$seed_containers" ]]; then
  printf '%s\n' 'Không tìm thấy container db-seed.' >&2
  exit 1
fi
for seed_container in $seed_containers; do
  seed_exit=$(docker inspect --format '{{.State.ExitCode}}' "$seed_container")
  if [[ "$seed_exit" != 0 ]]; then
    docker compose logs --tail 60 db-seed backend postgres
    exit 1
  fi
done
docker compose logs --tail 12 db-seed
printf '%s\n' 'Đã hoàn tất. Mặc định: http://localhost:5173; nếu đổi port hãy dùng port trong .env.' 'Kịch bản kiểm tra: docs/DEMO.md#source-docs-large-demo-test-cases-md'
