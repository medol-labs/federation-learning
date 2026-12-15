# 本地 Docker Rancher 与 k3d HTTPS 验证

此配置用于本地测试：独立 Docker Rancher 管理一个单节点 k3d 集群，模拟云端管理独立 K3s。生产安装继续使用 [Rancher Helm 配置](README.md)。[官方 Docker 安装说明](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/other-installation-methods/rancher-on-a-single-node-with-docker/)

## 1. 准备证书和容器

在项目根目录进入 `operations/rancher`，后续命令均在该目录执行。需要 Docker、Compose、k3d、kubectl、Node.js 和支持 `-addext` 的 OpenSSL。

```bash
cd operations/rancher
mkdir -p .work/docker-https
chmod 700 .work/docker-https
openssl req -x509 -newkey rsa:2048 -nodes \
  -keyout .work/docker-https/ca.key -out .work/docker-https/ca.crt \
  -days 30 -subj '/CN=FL Local Rancher Test CA' \
  -addext 'basicConstraints=critical,CA:TRUE' \
  -addext 'keyUsage=critical,keyCertSign,cRLSign'
openssl req -newkey rsa:2048 -nodes \
  -keyout .work/docker-https/key.pem -out .work/docker-https/server.csr \
  -subj '/CN=rancher.k3d.test'
cat > .work/docker-https/server.ext <<'EOF'
basicConstraints=CA:FALSE
keyUsage=digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=DNS:rancher.k3d.test,DNS:localhost,IP:127.0.0.1
EOF
openssl x509 -req -in .work/docker-https/server.csr \
  -CA .work/docker-https/ca.crt -CAkey .work/docker-https/ca.key -CAcreateserial \
  -out .work/docker-https/cert.pem -days 30 -extfile .work/docker-https/server.ext
chmod 600 .work/docker-https/ca.key .work/docker-https/key.pem
node --input-type=module - <<'JS'
import {randomBytes} from 'node:crypto';
import {writeFileSync} from 'node:fs';
writeFileSync('.work/docker-https/rancher.env',
  'RANCHER_BOOTSTRAP_PASSWORD=' + randomBytes(24).toString('base64url') + '\n', {mode: 0o600});
JS
docker network create fl-rancher-https
docker compose --env-file .work/docker-https/rancher.env -f compose.local-https.yaml up -d
```

再次运行时复用已有网络、CA、证书和密码，不要覆盖。Compose 使用命名卷保存 Rancher 管理数据；`.work` 已被 Git 忽略。版本固定为本次实测的 Rancher `v2.13.1`，可通过私有 env 文件的 `RANCHER_IMAGE` 覆盖。容器需要 privileged 权限运行其内置 Kubernetes。

OrbStack 会自动注入大小写代理变量，Compose 同时清空 `HTTP_PROXY/http_proxy`、`HTTPS_PROXY/https_proxy`、`ALL_PROXY/all_proxy`，并将测试域名及集群网段放入大小写 `NO_PROXY/no_proxy`。仅清空大写变量会使 Rancher 通过代理访问下游 API，出现 Agent 已连接但集群仍 Waiting 的情况。若另行启用出口代理，保留这些集群内部地址的排除配置。

本机端口为 `127.0.0.1:24443`。容器内部也监听 24443，确保 Agent 使用的完整 URL 与浏览器一致。浏览器可打开 `https://localhost:24443`，使用 admin 和 env 文件中的初始密码，首次登录后修改密码。本次自动测试修改后的密码单独保存在 `.work/docker-https/admin-password.txt`。

浏览器信任测试 CA 后才会消除证书警告：在 macOS 钥匙串中导入 `.work/docker-https/ca.crt` 并为该测试 CA 设置 SSL 信任；不要导入 CA 私钥。CLI 检查显式使用 `--cacert`，无需更改系统信任。证书有效期 30 天。

Rancher 的固定 `server-url` 为 `https://rancher.k3d.test:24443`。完整域名访问可在本机 hosts 中添加 `127.0.0.1 rancher.k3d.test`；下面的 curl 使用 `--resolve`，不需要修改 hosts。不要把 Agent 的 Rancher 地址配置为 localhost 或 `.localhost` 域名，客户端可能将其强制解析到 Agent 自身。

## 2. 补齐 Docker 管理组件

本次 Rancher v2.13.1 Docker 实测缺少 CAPI CRD；下游控制器会等待这些 CRD，即使代理 kubectl 可用，集群仍可能停在 Waiting。使用相同 Rancher 版本自带的 CRD 和 chart，先补齐再注册下游。需要 Helm；从 Rancher 的 local 管理集群下载代理 kubeconfig，保存为 `.work/docker-https/rancher-management.kubeconfig`。本机用 127.0.0.1 连接时保留 CA 校验，并设置 `tls-server-name: rancher.k3d.test`。

```bash
curl -fsSL https://raw.githubusercontent.com/rancher/rancher/v2.13.1/pkg/crds/provisioningv2/capi-crds.yaml \
  -o .work/docker-https/capi-crds.yaml
docker exec -i fl-rancher-https kubectl apply --server-side -f - < .work/docker-https/capi-crds.yaml
CAPI_CHART_PATH=$(docker exec fl-rancher-https find /var/lib/rancher-data/local-catalogs \
  -name 'rancher-provisioning-capi-108.0.0+up0.9.0.tgz' -print -quit)
docker cp "fl-rancher-https:$CAPI_CHART_PATH" .work/docker-https/rancher-provisioning-capi.tgz
helm upgrade --install rancher-provisioning-capi .work/docker-https/rancher-provisioning-capi.tgz \
  --kubeconfig .work/docker-https/rancher-management.kubeconfig \
  --namespace cattle-capi-system --create-namespace \
  --set image.repository=rancher/cluster-api-controller --wait --timeout 300s
docker exec -i fl-rancher-https kubectl apply -f - < local-api-extension-watch.yaml
```

最后一项给此版本的 API 扩展组件补齐自身 `api-extension-ca` Secret 的 list/watch 权限，修复其日志中实际出现的 Forbidden；权限限制为这一 Secret。其他 Rancher 版本先核对是否还需要该修复。CAPI 管理组件就绪后，Rancher 才能完成下游节点同步；这不代表业务平台开始跨集群调度。

管理组件镜像也需要可达的仓库。本次离线复用了本机已有的 ARM64 `rancher/cluster-api-controller:v1.10.6`。若离线交付 tar，可先 `docker cp` 到 Rancher 容器，再使用容器内的独立 ctr 导入：

```bash
docker exec fl-rancher-https ctr --address /run/k3s/containerd/containerd.sock \
  --namespace k8s.io images import --platform linux/arm64 /tmp/capi-controller.tar
```

该 Rancher 镜像不支持 `k3s ctr` 子命令。部署其他架构时使用匹配的镜像和 import platform。

## 3. 创建并注册单节点 k3d

```bash
k3d cluster create fl-rancher-https --servers 1 --agents 0 \
  --image rancher/k3s:v1.33.5-k3s1 --network fl-rancher-https \
  --api-port 127.0.0.1:26443 --servers-memory 3g \
  --k3s-arg '--disable=traefik@server:0' \
  --k3s-arg '--disable=servicelb@server:0' \
  --kubeconfig-update-default=false --kubeconfig-switch-context=false
k3d kubeconfig get fl-rancher-https > .work/docker-https/k3d.kubeconfig
chmod 600 .work/docker-https/k3d.kubeconfig
docker inspect fl-rancher-https --format '{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}'
```

将 inspect 得到的当前 Rancher 容器 IP 与 `rancher.k3d.test` 加入此集群 `kube-system/coredns` ConfigMap 的 `data.NodeHosts`，保留已有条目。同一 Docker 网络中，Agent 通过该 IP 的 24443 访问 Rancher；不能把 127.0.0.1 填进集群 DNS。Rancher 容器重建后检查 IP 并更新映射。

在 Rancher 中注册已有 Generic 集群，名称为 `fl-rancher-https`。确认 Agent TLS 模式为 strict，CA 为上面挂载的 ca.crt。将注册 YAML 保存至 `.work/docker-https/import.yaml`：下载时使用 `curl --cacert ... --resolve ...`，以正常 CA 校验替代界面示例中的 `curl --insecure`。然后执行：

```bash
kubectl --kubeconfig .work/docker-https/k3d.kubeconfig apply -f .work/docker-https/import.yaml
kubectl --kubeconfig .work/docker-https/k3d.kubeconfig -n cattle-system get pods
```

集群 Active 后从 Rancher 下载代理 kubeconfig。其 server 应为 `https://rancher.k3d.test:24443/k8s/clusters/<clusterId>`，而不是直接 K3s API。私有 CA 放入该 kubeconfig 的 `certificate-authority-data` 或引用 CA 文件；不要使用 `insecure-skip-tls-verify`。

## 4. 验证

```bash
curl --noproxy '*' --cacert .work/docker-https/ca.crt \
  --resolve rancher.k3d.test:24443:127.0.0.1 https://rancher.k3d.test:24443/healthz
curl --noproxy '*' --cacert .work/docker-https/ca.crt \
  --resolve rancher.k3d.test:24443:127.0.0.1 -I https://rancher.k3d.test:24443/
```

健康端点和 UI 均应为 200。去掉 CA 或换成证书未包含的域名，curl 应拒绝连接。之后使用 Rancher 代理 kubeconfig 查询节点，在临时 Namespace 创建、读取并删除 ConfigMap，确认管理 Agent 的 HTTPS/WebSocket 通道可完成实际运维操作。测试时不覆盖本机默认 kubeconfig context。

本次实测还保存了 `.work/docker-https/rancher-proxy-local.kubeconfig`：仅将代理连接地址改为本机 `127.0.0.1:24443`，保留 `/k8s/clusters/<clusterId>` 路径、内嵌 CA 和 `tls-server-name: rancher.k3d.test`。本机无需修改 hosts 即可执行：

```bash
kubectl --kubeconfig .work/docker-https/rancher-proxy-local.kubeconfig get nodes
```

2026-12-14 实测 Rancher UI 和 healthz 返回 200，TLS 校验成功；未信任 CA、域名不匹配均被拒绝。通过 Rancher 代理成功查询下游节点，并创建、读取、删除临时 Namespace 和 ConfigMap。补齐 CAPI 后集群为 Active，Rancher 内的节点及正式管理 Agent 均已就绪。下游为 ARM64 K3s `v1.33.5+k3s1`，Rancher 中名称为 `fl-rancher-https-verified`；此轮验证覆盖管理通道，不包含业务训练。

## 5. 停止与再次启动

```bash
docker compose --env-file .work/docker-https/rancher.env -f compose.local-https.yaml stop
k3d cluster stop fl-rancher-https
# 再次启动
docker compose --env-file .work/docker-https/rancher.env -f compose.local-https.yaml up -d
k3d cluster start fl-rancher-https
```

停止保留数据。不要在需要保留管理配置时执行 `docker compose down -v`。k3d 节点 IP 改变后需要检查节点网络和自定义 DNS；此处模拟单节点 K3s 的管理与 TLS 通道，生产参与方使用独立 K3s 服务器。

此次重启测试曾出现内置 webhook 尚未就绪而阻止 Rancher 启动的情况。恢复时备份了 webhook 配置，临时调整启动失败策略，组件就绪后已还原原策略；未关闭 TLS 或 Agent 的 strict 校验。排查时先检查 Rancher 内部的 webhook、CAPI、API 扩展 Pod 和镜像，再检查下游 Agent，不能仅凭 /healthz 返回 200 判断完整接入成功。
# 如果命名空间已归 rancher-turtles 管理，跳过下方两个 chart 的安装，保留原有 CAPI。
docker exec fl-rancher-https kubectl get ns cattle-capi-system --ignore-not-found -o yaml
# 独立 CAPI 模式：仅在尚未安装 Turtles 时执行以下安装。已有 Turtles 时先核对其 CAPI 开关已关闭。
TURTLES_CHART_PATH=$(docker exec fl-rancher-https find /var/lib/rancher-data/local-catalogs \
  -name 'rancher-turtles-108.0.1+up0.25.1.tgz' -print -quit)
docker cp "fl-rancher-https:$TURTLES_CHART_PATH" .work/docker-https/rancher-turtles.tgz
helm install rancher-turtles .work/docker-https/rancher-turtles.tgz \
  --kubeconfig .work/docker-https/rancher-management.kubeconfig \
  --namespace cattle-turtles-system --create-namespace \
  --set cluster-api-operator.cluster-api.enabled=false --set features.no-cert-manager.enabled=true \
  --labels catalog.cattle.io/cluster-repo-name=rancher-charts --wait --timeout 300s
