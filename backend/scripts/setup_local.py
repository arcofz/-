#!/usr/bin/env python3
"""Generate backend/application-local.yml from environment variables."""
import os
from pathlib import Path

key = os.environ.get("AI_API_KEY", "").strip()
if not key:
    raise SystemExit("请先设置 AI_API_KEY 环境变量，再执行本脚本")

base_url = os.environ.get("AI_BASE_URL", "https://api.siliconflow.cn/v1")
model = os.environ.get("AI_MODEL", "Qwen/Qwen3-VL-30B-A3B-Instruct")
admin_no = os.environ.get("ADMIN_INIT_STUDENT_NO", "admin")
admin_pw = os.environ.get("ADMIN_INIT_PASSWORD", "admin123456")
public_base = os.environ.get("APP_PUBLIC_BASE_URL", "")

content = f"""app:
  admin:
    init-student-no: "{admin_no}"
    init-password: "{admin_pw}"
    init-name: "管理员"
    init-contact: "13800000000"
  ai:
    enabled: true
    api-key: "{key}"
    base-url: "{base_url}"
    model: "{model}"
  public-base-url: "{public_base}"
"""

target = Path(__file__).resolve().parents[1] / "application-local.yml"
target.write_text(content, encoding="utf-8")
print(f"已生成 {target}")
print(f"AI_BASE_URL={base_url}")
print(f"AI_MODEL={model}")
