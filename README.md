# 支付比价

一个 Android 多币种支付比较工具，可比较支付宝红包抵扣与微信支付的实际支出，并计算红包金额打平表。

## 功能

- 选择消费币种和红包币种，支持 PLN、CNY、USD、EUR、GBP、JPY 等常用货币。
- 获取所选币种对的实时参考汇率（支持按小时更新及多数据源自动回退），支持手动刷新、切回前台自动检查更新，并允许手动调整支付宝和微信的汇率。
- 展示两种支付方式的预计支出、较优方案和红包打平金额。
- 支持通过 Visa 或 Mastercard 官网查询汇率。

参考汇率优先使用每小时更新的 [FreeExchangeRateApi](https://api.exchangerate.fun/)，并在不可用时自动回退至 [Frankfurter v2](https://frankfurter.dev/)、[currency-api](https://github.com/fawazahmed0/exchange-api) 与 Frankfurter v1，不代表银行卡或支付渠道的最终入账汇率。

## 更新说明

### v1.1 (2026-12-06)

- 修复周末及非欧洲央行工作日汇率停留在历史日期的问题，改为优先使用按小时更新的实时参考汇率，并展示精确更新时间。
- 新增多数据源自动回退机制（FreeExchangeRateApi → Frankfurter v2 → currency-api → Frankfurter v1）并禁用本地 HTTP 缓存。
- 新增「刷新汇率」按钮与切回前台自动检查刷新逻辑（支持跨日或超过 10 分钟自动更新）。
- 保留用户手动编辑后的汇率，切回前台自动刷新时不会覆盖手动输入值。
- 优化启动时币种选择器初始化逻辑，避免重复请求，并在切换币种时同步更新汇率说明。

### v1.0 (2026-12-04)

- 初始版本：支持多币种支付比价、红包打平金额表、参考汇率获取及 Visa / Mastercard 官网查询入口。
