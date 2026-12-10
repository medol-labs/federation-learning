# 门户单点登录对接手册

用户登录贵方系统后，点击「联邦学习」即可进入控制台，无需再次输入密码。贵方只需做两件事：**后端签发 JWT，浏览器跳转到控制台**。不需要调用注册接口，也不需要传用户密码。

## 1. 获取对接参数

请向联邦学习系统对接人获取：**目标控制台地址、签名密钥、签发方标识（`iss`）、受众标识（`aud`）**。平台端和参与方端请分别确认参数。密钥仅保存在贵方后端，不要放入前端代码。

## 2. 后端签发 JWT

用户点击入口时，根据**当前已登录用户**生成 JWT，签名算法使用 **HS256**。以下为 Node.js 示例，其他语言使用相同字段即可：

```js
import jwt from "jsonwebtoken";

const token = jwt.sign(
  { sub: String(user.id), username: user.loginName },
  process.env.FL_SSO_SECRET,
  {
    algorithm: "HS256",
    issuer: process.env.FL_SSO_ISSUER,
    audience: process.env.FL_SSO_AUDIENCE,
    expiresIn: "2m",
  },
);
```

`sub` 是用户唯一且长期不变的标识；`username` 是登录名。若贵方字段叫 `account`，请将其值传入 `username`。无需传角色或权限。

## 3. 跳转并验收

后端可直接返回 HTTP 302，让浏览器跳转。例如使用 Express：

```js
const url = new URL("/sso/portal", process.env.FL_CONSOLE_ORIGIN);
url.searchParams.set("token", token);
url.searchParams.set("redirect", "/dashboard");
res.redirect(url.toString());
```

使用 HTTPS，不要在日志中记录完整跳转地址。控制台会自动完成登录交换。

| 看到的结果 | 怎么处理 |
| --- | --- |
| 首次进入，提示等待分配权限 | **对接成功**，账号已自动创建。请目标系统管理员分配角色，再从门户点击入口。 |
| 已授权用户进入仪表盘 | 验收通过。 |
| 返回 401 | 核对目标环境的密钥、`iss`、`aud`、JWT 有效期和服务器时间。 |
| 返回 409 | 登录名已被其他身份占用，请联系目标系统管理员核对，不要更换 `sub` 重试。 |
