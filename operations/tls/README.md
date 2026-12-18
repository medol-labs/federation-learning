# 各站点 HTTPS 与内部 CA

> 下文的 site-https 和 443 适用于旧 Nginx 方案。生产示例已改为 [同集群 Rancher 与 Traefik](../k3s/STANDALONE-RANCHER.md)，沿用证书和 CA 信任步骤，不再部署此代理。

平台和参与方各运行一个站点 Nginx TLS 代理，通过节点 TCP 443 提供页面及 API。平台的同一个代理按域名同时提供 Rancher 和 Zot 的 HTTPS 入口。代理由 Kubernetes Deployment 管理，证书通过 Kubernetes TLS Secret 挂载，后续可从 Rancher 更新配置和证书。

| 外部域名 | TLS 代理后端 |
| --- | --- |
| platform.example.com | 平台集群 apisix:9080，包含 Platform、Support API 和平台 Console |
| rancher.example.com | 平台集群 rancher.cattle-system.svc.cluster.local:80 |
| zot.example.com | 平台节点实际私网 IP:5000 |
| participant-a.example.com | A 集群 apisix:9080，包含 Runtime Agent API 和参与方 Console |
| participant-b.example.com | B 集群 apisix:9080 |

本文采用入口 TLS 终止，跨站点连接使用 HTTPS，代理到 APISIX、Rancher、Zot 的后端使用内部 HTTP。PostgreSQL、UmaDB 及动态 Engine 的集群内 Service 沿用现有内部协议。各域名通过内网 DNS 解析到对应站点的节点 IP，证书 SAN 包含实际域名。[Nginx HTTPS 与证书链](https://nginx.org/en/docs/http/configuring_https_servers.html)

## 1. 准备服务端证书

可以使用公网 CA 或企业内部 CA 签发的证书。平台实例目前挂载一个 `site-tls` Secret，因此平台证书的 SAN 同时包含平台、Rancher 和 Zot 三个实际域名。每个参与方使用自己域名的独立证书及私钥。

在受控证书目录准备以下文件。

```text
/secure/platform/fullchain.pem    服务端证书在前，后接中间证书链
/secure/platform/tls.key          平台私钥
/secure/participant-a/fullchain.pem
/secure/participant-a/tls.key
/secure/internal-ca/cacerts.pem   内部根 CA 和所需中间 CA，供客户端信任
```

使用已有企业 CA 时通过现有证书申请流程取得这些文件。使用自建内部 CA 时可以用 OpenSSL 或组织的证书服务签发，保存 CA 私钥用于续期，向服务节点和客户端分发签发后的证书及所需 CA 证书。

在各自集群创建 Secret，下面使用 Rancher 代理 context。平台首次接入时可从云端使用平台本地 context 创建。

```bash
kubectl --context "$PLATFORM_CONTEXT" create namespace federation-learning-platform --dry-run=client -o yaml \
  | kubectl --context "$PLATFORM_CONTEXT" apply -f -
kubectl --context "$PLATFORM_CONTEXT" -n federation-learning-platform create secret tls site-tls \
  --cert=/secure/platform/fullchain.pem --key=/secure/platform/tls.key \
  --dry-run=client -o yaml | kubectl --context "$PLATFORM_CONTEXT" apply -f -

kubectl --context "$PARTICIPANT_CONTEXT" create namespace federation-learning-platform --dry-run=client -o yaml \
  | kubectl --context "$PARTICIPANT_CONTEXT" apply -f -
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform create secret tls site-tls \
  --cert=/secure/participant-a/fullchain.pem --key=/secure/participant-a/tls.key \
  --dry-run=client -o yaml | kubectl --context "$PARTICIPANT_CONTEXT" apply -f -
```

## 2. 生成站点 TLS 代理

`operations/k3s/standalone/*.example.json` 已包含 `tls` 配置。复制到私有实例文件后替换域名、镜像和平台节点 IP。

```json
{
  "tls": {
    "image": "zot.example.com/fl/library/nginx:stable-alpine",
    "secretName": "site-tls",
    "domain": "platform.example.com",
    "rancherDomain": "rancher.example.com",
    "zotDomain": "zot.example.com",
    "zotUpstream": "http://10.0.0.10:5000"
  }
}
```

参与方只填写 image、secretName、domain，domain 与该参与方 agentEndpoint 的域名一致。`zotUpstream` 填从平台代理 Pod 可达的实际节点私网 IP 和 Zot 监听端口。站点代理使用 hostPort 443，目标节点该端口需要可用。若该站点已有外部 HTTPS 负载均衡，可省略实例的 `tls` 块，并按同一域名/API 路径转发。

将 Nginx 镜像加入镜像交付。示例使用 stable-alpine，实际发布可固定所选版本或 digest，并同步修改实例配置。

```bash
node operations/images/images.mjs pull-dependencies --environment prod --platform linux/amd64 --dependency-image nginx:stable-alpine
node operations/images/images.mjs push-dependencies --environment prod --dependency-prefix zot.example.com/fl --dependency-image nginx:stable-alpine
```

平台首次启用 HTTPS Zot 存在代理镜像启动依赖。先通过已存在的可信 HTTP Registry 入口准备镜像，或在构建机将 Nginx 标记为实例中的完整镜像名，导出 tar 并由平台本地管理员导入 K3s/containerd。确认名称和架构一致、镜像已缓存，再启动 TLS 代理。平台首次 Rancher 安装所需镜像同样通过已可用的入口或离线包准备。参与方在平台注册与 HTTPS Zot 就绪后部署。

```bash
# 准备机，镜像架构应与平台节点一致
docker tag nginx:stable-alpine zot.example.com/fl/library/nginx:stable-alpine
docker save -o /secure/site-nginx.tar zot.example.com/fl/library/nginx:stable-alpine
# 平台本地初始化，文件由现有交付方式传入
sudo k3s ctr images import /secure/site-nginx.tar
```

使用现有 `prepare-k3s-site.mjs --config` 命令重新生成、渲染并部署。生成的 `site-https` Deployment 与 Secret 位于业务 Namespace，代理关闭请求缓冲并支持大文件上传、WebSocket 和长时间请求。后端通过 `SERVER_FORWARD_HEADERS_STRATEGY=framework` 处理 HTTPS 转发头。

平台脚本同时将 Support 的 `FILE_UPLOAD_PUBLIC_BASE_URL` 设为平台 HTTPS 域名下的 `/api/federation-learning-support`，供上传结果和后续训练计划引用。若 Support 使用独立入口，可在平台实例设置 `supportPublicUrl`。使用无 tls 的 HTTP 平台时，也应显式填写这个字段，避免文件 URI 使用默认 localhost。

## 3. 内部 CA 的客户端信任

浏览器、Rancher 管理 Agent、Java 后端、Python Engine 和 containerd 各有自己的证书信任来源。使用内部 CA 时逐项配置。[Rancher CA Secret](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/resources/add-tls-secrets) · [Java TLS 信任库](https://docs.oracle.com/en/java/javase/21/security/java-secure-socket-extension-jsse-reference-guide.html)

### Rancher 与浏览器

浏览器和运维机操作系统导入企业根 CA。Rancher 配置在 `operations/config/common.yml` 和环境覆盖的 `rancher` 中维护。启用 `privateCA: true` 后，生成的 `operations/rancher/<environment>/values.yaml` 会包含 `privateCA: true` 和 `agentTLSMode: strict`。生成的安装脚本接收运行时 `--ca-file` 并创建 CA Secret；手工安装时也可先按下面的命令创建。

```bash
kubectl --context "$PLATFORM_CONTEXT" -n cattle-system create secret generic tls-ca \
  --from-file=cacerts.pem=/secure/internal-ca/cacerts.pem --dry-run=client -o yaml \
  | kubectl --context "$PLATFORM_CONTEXT" apply -f -
# Helm 安装/升级命令同时指定
# -f operations/rancher/prod/values.yaml
```

Rancher 的 TLS 证书由平台 `site-tls` 提供，`tls-ca` 提供 Agent 验证用的 CA。先确认 HTTPS 域名和 server-url 一致，再生成参与方注册清单。已有 Rancher 更换 CA 时遵循官方 Agent 证书更新流程。

### Java 后端跨站点 HTTPS

在可信准备机使用与应用兼容的 JDK 创建 PKCS12 truststore，先复制公共 CA，再添加内部 CA。以下假设 `JAVA_HOME` 指向准备机 JDK，标准 cacerts 密码为 changeit。每个内部根 CA 分别使用独立 alias 导入。

```bash
keytool -importkeystore \
  -srckeystore "$JAVA_HOME/lib/security/cacerts" -srcstorepass changeit \
  -destkeystore /secure/truststore.p12 -deststoretype PKCS12 -deststorepass changeit
keytool -importcert -noprompt -alias federation-internal-root \
  -file /secure/internal-ca/root-ca.crt \
  -keystore /secure/truststore.p12 -storetype PKCS12 -storepass changeit
```

在平台和各参与方集群的业务 Namespace 创建相同用途的 Secret。

```bash
kubectl --context "$TARGET_CONTEXT" -n federation-learning-platform create secret generic java-ca \
  --from-file=truststore.p12=/secure/truststore.p12 --dry-run=client -o yaml \
  | kubectl --context "$TARGET_CONTEXT" apply --server-side -f -
```

实例 JSON 增加 `"javaTrustStoreSecret": "java-ca"`。脚本为 Platform、Support 或本参与方 Agent 挂载该信任库，并设置 `JDK_JAVA_OPTIONS`。该 truststore 存公共 CA 证书，示例密码 changeit 用于加载文件，证书私钥放在独立 TLS Secret。若项目已有 JDK_JAVA_OPTIONS，在部署 overlay 中合并原有选项和这里的 trustStore 参数。

### 动态 Python Engine

在可信 Linux 准备机将系统公共 CA 包与内部 CA 合并。例如系统 CA 包路径为 `/etc/ssl/certs/ca-certificates.crt` 时执行下面的命令。

```bash
cat /etc/ssl/certs/ca-certificates.crt /secure/internal-ca/cacerts.pem > /secure/ca-bundle.pem
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform create secret generic service-ca \
  --from-file=ca-bundle.pem=/secure/ca-bundle.pem --dry-run=client -o yaml \
  | kubectl --context "$PARTICIPANT_CONTEXT" apply --server-side -f -
```

参与方实例 JSON 增加 `"engineCaSecret": "service-ca"`，使用包含此功能的新版 Runtime Agent 镜像。Agent 创建 Engine 时挂载这个 Secret，设置 `SSL_CERT_FILE` 和 `REQUESTS_CA_BUNDLE`，供 urllib/requests 访问 HTTPS 文件服务。完整 CA 包可能超过客户端 apply 的配置注解大小限制，上面的证书包 Secret 使用 server-side apply。安全聚合已有专用 custody CA 挂载继续按其业务流程配置。

### K3s/containerd 与构建机 Docker

在各节点本地初始化时放置 CA，例如 `/etc/rancher/k3s/certs/internal-ca.pem`，并配置 `/etc/rancher/k3s/registries.yaml`。配置修改后安排 K3s 重启。[K3s Registry TLS](https://docs.k3s.io/installation/private-registry)

```yaml
mirrors:
  "zot.example.com":
    endpoint:
      - "https://zot.example.com"
configs:
  "zot.example.com":
    tls:
      ca_file: /etc/rancher/k3s/certs/internal-ca.pem
```

镜像引用统一为 `zot.example.com/fl/...`，同步更新业务 RuntimeEngineProfile。Linux 构建机 Docker 可配置 `/etc/docker/certs.d/zot.example.com/ca.crt`；Docker Desktop、OrbStack 按对应运行环境导入根 CA。节点 CA 文件和 Rancher 注册是参与方本地首次准备的一部分。

## 4. 验证、续期与网络

```bash
curl --cacert /secure/internal-ca/cacerts.pem https://rancher.example.com/healthz
curl --cacert /secure/internal-ca/cacerts.pem https://zot.example.com/v2/
curl --cacert /secure/internal-ca/cacerts.pem -I https://platform.example.com/
curl --cacert /secure/internal-ca/cacerts.pem -I https://participant-a.example.com/
```

Zot 启用认证时 `/v2/` 返回 401 表示 TLS 和 Registry 入口已连通。再验证实际镜像拉取、平台任务下发、参与方文件下载及一轮训练。Java 报 PKIX 时检查容器 truststore；Engine 下载报证书错误时检查 service-ca；ImagePullBackOff 检查节点 containerd 的 CA；Rancher Pending 检查管理 Agent 的 CA 和出口。

外部访问统一使用 443。平台与参与方之间分别开放业务网关 443，参与方主动连接 Rancher 443、Zot 443，构建机向 Zot 443 推送。APISIX NodePort 30080、可选 Rancher NodePort 30090 和 Zot 5000 限于内部代理/管理来源。现有代理直接访问 ClusterIP Rancher Service，30090 仅用于另选外部负载均衡入口的场景。

证书续期时更新各站点 TLS Secret，然后通过 Rancher 滚动重启 `site-https` 使 Nginx 重新加载。单副本 hostPort 使用 Recreate，重启期间有短暂中断。内部 CA 轮换还需分阶段更新 Rancher、浏览器、Java、Engine 和节点信任。Java truststore 更新后重启对应后端，Engine 在新任务启动时挂载新 CA；已运行任务结合其执行状态安排更新。
