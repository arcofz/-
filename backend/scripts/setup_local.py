#!/usr/bin/env python3
"""Generate backend/application-local.yml from environment variables."""
import json
import os
from pathlib import Path

admin_no = os.environ.get("ADMIN_INIT_STUDENT_NO", "admin")
admin_pw = os.environ.get("ADMIN_INIT_PASSWORD", "admin123456")
encoder_url = os.environ.get("IMAGE_MATCH_ENCODER_URL", "http://127.0.0.1:8091")

content = f"""app:
  admin:
    init-student-no: {json.dumps(admin_no)}
    init-password: {json.dumps(admin_pw)}
    init-name: "管理员"
    init-contact: "13800000000"
  image-match:
    encoder-url: {json.dumps(encoder_url)}
"""

target = Path(__file__).resolve().parents[1] / "application-local.yml"
target.write_text(content, encoding="utf-8")
print(f"已生成 {target}")
