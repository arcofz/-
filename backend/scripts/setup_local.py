#!/usr/bin/env python3
"""Generate backend/application-local.yml from environment variables."""
import json
import os
from pathlib import Path

admin_no = os.environ.get("ADMIN_INIT_STUDENT_NO", "admin")
admin_pw = os.environ.get("ADMIN_INIT_PASSWORD", "admin123456")
base_url = os.environ.get("AI_BASE_URL", "https://api.siliconflow.cn/v1")
model = os.environ.get("AI_MODEL", "Qwen/Qwen3-VL-30B-A3B-Instruct")

content = f"""app:
  admin:
    init-student-no: {json.dumps(admin_no)}
    init-password: {json.dumps(admin_pw)}
    init-name: "管理员"
    init-contact: "13800000000"
  image-match:
    base-url: {json.dumps(base_url)}
    model: {json.dumps(model)}
    api-key: ${{AI_API_KEY:}}
"""

target = Path(__file__).resolve().parents[1] / "application-local.yml"
target.write_text(content, encoding="utf-8")
print(f"已生成 {target}")
