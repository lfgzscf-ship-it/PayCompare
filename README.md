# 支付比价

一个 Android 多币种支付比较工具，可比较支付宝红包抵扣与微信支付的实际支出，并计算红包金额打平表。

## 功能

- 选择消费币种和红包币种，支持 PLN、CNY、USD、EUR、GBP、JPY 等常用货币。
- 获取所选币种对的最新工作日参考汇率，并允许手动调整支付宝和微信的汇率。
- 展示两种支付方式的预计支出、较优方案和红包打平金额。
- 支持通过 Visa 或 Mastercard 官网查询汇率。

汇率使用 [Frankfurter](https://frankfurter.dev/) 提供的公开参考汇率，通常每日更新，不代表银行卡或支付渠道的最终入账汇率。

## 构建

使用 Android Studio 打开项目并同步 Gradle，然后运行 `app` 配置。

也可以在 Windows PowerShell 中执行：

```powershell
./gradlew.bat assembleDebug
```

Debug APK 输出在 `app/build/outputs/apk/debug/app-debug.apk`。

## 项目结构

- `app/`：Android 应用源码和资源。
- `gradle/`、`gradlew`、`gradlew.bat`：Gradle Wrapper。
- `build.gradle.kts`、`settings.gradle.kts`：Gradle 项目配置。

`local.properties` 保存本机 Android SDK 路径，不应提交到版本库。它已由 `.gitignore` 排除。
