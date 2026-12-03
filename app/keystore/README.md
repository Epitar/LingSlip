# 签名材料说明

本目录用于放置**本地**调试与发布签名文件，目录内容默认被 `.gitignore` 排除，**不会**进入公开仓库。

## 调试签名

`debug.keystore` 由 Android SDK 自动生成，口令固定为 `android` / `androiddebugkey`，仅供调试使用。

## 发布签名

仓库不提供发布密钥。请自行生成：

```bash
keytool -genkeypair -v \
  -keystore app/keystore/release.jks \
  -alias release \
  -keyalg RSA -keysize 2048 -validity 10000
```

然后在仓库根目录创建 `keystore.properties`（已被 gitignore）：

```properties
storeFile=app/keystore/release.jks
storePassword=你的口令
keyAlias=release
keyPassword=你的口令
```

也可以改用环境变量：

- `LINGSLIP_STORE_FILE`
- `LINGSLIP_STORE_PASSWORD`
- `LINGSLIP_KEY_ALIAS`
- `LINGSLIP_KEY_PASSWORD`

未配置签名时，`assembleRelease` 仍可产出未签名 APK；`assembleDebug` 不受影响。

> 切勿把 `.jks`、`.keystore`、`keystore.properties` 提交到任何公开仓库。
