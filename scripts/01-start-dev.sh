#!/bin/bash
echo "启动基础设施..."
cd "$(dirname "$0")/.."
docker-compose -f backend/docker-compose.dev.yml up -d
echo "完成！"
