# Windows x64 便携演示

此目录提供启动器、演示库和 14 张配图。完整演示包会同时装入前端、后端、Java 和 PostgreSQL。使用方法见 [START-HERE.txt](START-HERE.txt)。

## 从源码组装

1. 使用 JDK 21 和 Maven 在 `backend` 运行 `mvn package`。
2. 在 `frontend` 运行 `npm ci` 和 `npm run build`，构建时将 `VITE_USE_MOCK` 设为 `false`。
3. 准备 Windows x64 Java 21 运行时和 PostgreSQL 发行目录，后者需要包含 `bin`、`lib`、`share` 及发行许可证。从仓库根目录运行：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File demo/windows/Assemble-Demo.ps1 -OutputDirectory C:\XunwuDemo -JavaRuntime C:\runtime\java -PostgresRuntime C:\runtime\postgres
```

`-Javac` 可指定 JDK 21 的 `javac.exe`，`-GuideFile` 可附带展示指导。可用 `-SiliconFlowKeyFile` 指定仓库外的密钥文件，供自用演示包读取。请将组装目录放在仓库之外。

ZIP 应包含组装目录内的文件。从完整解压目录启动 `02-LIVE.cmd` 或 `01-OFFLINE.cmd`。演示库专用的 SQL 会校验数据库名称。
