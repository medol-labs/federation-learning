# 独立单节点 K3s 与 Rancher 统一运维

平台及每个参与方各运行独立的单节点 K3s。云端 Rancher 统一管理集群，参与方本地管理员完成首次安装与注册，后续在云端部署、升级、查看日志和排障。各参与方集群通过主动连接云端 Rancher 的 HTTPS/WebSocket 管理通道接入。

```text
云端 Rancher ← HTTPS 8443 ← 参与方 A 管理 Agent → A 的 Kubernetes API
             ← HTTPS 8443 ← 参与方 B 管理 Agent → B 的 Kubernetes API

平台业务网关 ↔ 各参与方业务网关
平台 Zot     ← 各参与方 K3s/containerd 拉取镜像
```

业务 Runtime Agent 使用 `kubernetes` 模式。平台按训练配置选定 RuntimeEngineProfile，把 Zot 完整镜像引用及可选 digest 放入执行计划。Agent 在自己的集群创建 Engine Deployment 和 Service，K3s 拉取镜像后启动训练。结束后的回收由现有执行观察和释放逻辑处理。引擎镜像缓存按现有 `IfNotPresent` 策略复用，生产发布采用不同标签或 digest。

平台关闭创建 Runtime Agent 的 K3s 部署功能，参与方工作负载由云端运维通过 Rancher 部署。平台聚合沿用现有默认 `embedded` 模式；平台代码中配置独立聚合 Engine 的路径依赖指定 HTTP endpoint，本方案没有把这条路径改为动态创建聚合 Engine。

平台全局模型评估使用独立 Kubernetes Job，复用训练配置锁定的 Engine 镜像、digest 和 plugin profile，由平台节点从 Zot 拉取。评估完成或失败后删除 Job 和 Service；Job 同时设置运行期限和结束后的 TTL。平台只获得当前 Namespace 的 Job 创建、查询、删除以及 Service 创建、删除权限，评估 Engine 不挂载 API Token。当前 embedded 聚合仅支持单参与方明文更新；多方或安全聚合仍需另行配置支持的聚合实现。

## 入口模式

APISIX 始终负责业务路由。Traefik 是可选的站点入口，只在需要将多个域名集中到一个 HTTPS 端口时启用。平台与各医院各用自己的入口，不共用一个控制器。

复制 standalone 示例为本地 private.json，使用 `tls.provider: auto`。在 `operations/config/prod.yml` 设置 `environments.prod.traefik.enabled`（默认关闭，生产示例开启），先重新生成 operations 的 rancher 和 k3s 目标，再按第 4 节重新渲染各站点。

| 配置 | 开启（下文示例） | 关闭 |
| --- | --- | --- |
| 业务 | Traefik 按域名转给本站 APISIX:9080，站点 overlay 取消业务 NodePort | 保留 APISIX NodePort 30080 |
| 云端 Rancher | 使用同站点 Traefik，端口取 traefik.httpsPort（示例 8443） | 独立 HTTPS 入口，端口取 rancher.httpsPort（示例 9443），需自行配置外部 TLS 代理，生成的代理示例不会自动部署 |
| 云端 Zot | 使用独立域名共享 8443，转到私网 5000 | 使用 tls.direct.registry（示例端口 5000） |

开启时，站点地址中的 `{httpsPort}` 和静态镜像前缀 `{registry}` 由脚本替换。关闭时，填写各站点的 `tls.direct` 地址，跳过下文 Traefik、site-tls 和 registry-bootstrap 安装步骤。示例中的 HTTP 直连地址仅供隔离测试，生产跨站访问请使用有 TLS 保护的实际地址。切换后还需同步更新 Rancher server-url、Agent 注册和回调地址、镜像仓库信任、动态引擎镜像、浏览器来源及防火墙规则。

开关只影响生成结果，不会变更运行中的集群。切换前保留本地 kubeconfig，确认替代入口可用后再清理旧 Ingress 和站点代理资源。仅在没有其他服务依赖时才在 K3s 中禁用 Traefik。

## 1. 安装云端管理服务

生产示例将 Rancher 安装在云端平台 K3s 的 cattle-system 命名空间，业务在 federation-learning-platform。医院各自运行独立 K3s，仅注册管理代理。云端 K3s 故障会同时影响管理和平台服务，保留本地管理 kubeconfig 和独立恢复通道。

1. 按上面的入口模式配置域名和端口。各院只解析和访问所需域名。
2. 按第 4 节运行 prepare-k3s-site.mjs。每个站点单独生成 traefik-config.yaml（JSON 格式的 Kubernetes 资源），不随业务发布。首次安装前将其放到对应服务器 /var/lib/rancher/k3s/server/manifests/traefik-config.yaml，启用 K3s 自带 Traefik v3 和 ServiceLB。已有集群先合并已有 HelmChartConfig，再移除禁用参数并在维护窗口重启 K3s。检查 kube-system/traefik Service 只对外发布指定 HTTPS 端口，不占用节点 80、443。不要同时部署另一套入口控制器。
3. 用平台本地 context 按 [生产安装步骤](../rancher/prod/README.md) 安装 Rancher，传入证书、私钥和 CA。仅在平台执行一次。Rancher 使用 cattle-system/tls-rancher-ingress；首次配置 server-url 时填写完整地址，如 https://rancher.example.com:8443，再生成注册清单。限制管理域名访问来源，不能仅凭共用端口作授权。验证 /healthz、证书、WebSocket 长连接和各医院 Agent 在线状态。
4. 在平台新建业务命名空间和 site-tls Secret（证书覆盖平台与 Zot 域名），使用 kubectl --context PLATFORM_CONTEXT apply -f 指向平台 overlay 的 registry-bootstrap.yaml。该文件仅包含 Zot Service、EndpointSlice 和 Ingress。Zot 上游为集群可达的固定私网 IPv4 地址，限制 5000 仅供内部代理访问。配置容器运行时 CA 后验证镜像推送和拉取，再部署业务。K3s、Traefik 和 Rancher 启动所需镜像应提前准备，不能依赖尚未可用的 Zot 入口。
5. 旧版迁移时先保留原证书与清单，确认新入口可用后再按维护计划切换已有 Rancher 地址和 Agent 注册、清理旧 site-https 及外部 NodePort。普通 apply 不会自动删除旧资源。已有站点未指定 tls.provider 时仍生成旧 Nginx；省略 tls 时不生成入口。

## 2. 参与方本地首次准备

由参与方本地管理员完成以下步骤。

1. 按 [K3s 安装文档](INSTALLATION.md) 安装独立 server，保留 CoreDNS 和 local-path-provisioner，按第 1 节启用 Traefik 和 ServiceLB。不要把参与方节点加入平台或其他参与方集群。
2. 检查节点时间、DNS 和出口网络。安装匹配架构的 K3s，确认 Rancher 所选版本支持该 Kubernetes 版本。
3. 创建并填充 `/data/federation-learning/datasets`，创建 `/data/federation-learning/training-work`。Engine 使用 hostPath，目录权限按镜像运行用户配置。
4. 配置 Zot 的 containerd 拉取地址和证书信任。Docker 登录状态与 K3s/containerd 分别维护。
5. 使用该参与方专属的 Rancher 注册清单，在本地以集群管理员权限执行一次。注册凭据通过受控方式交付，保存的文件限制读取权限。

本地初始化命令示例，实际注册命令从 Rancher 的 Generic 集群注册页面获取。

```bash
sudo mkdir -p /data/federation-learning/datasets /data/federation-learning/training-work
sudo k3s kubectl get nodes -L kubernetes.io/hostname
# 将本参与方的注册清单交付为本地文件后执行
sudo k3s kubectl apply -f /secure/rancher-registration.yaml
sudo k3s kubectl -n cattle-system get pods
```

Zot 的容器后端监听 HTTP 5000，站点代理对外提供 HTTPS 8443。在 `/etc/rancher/k3s/registries.yaml` 中配置实际 HTTPS 域名，内部 CA 还需指定 ca_file，然后在安装时生效或安排重启 K3s。

```yaml
mirrors:
  "zot.example.com:8443":
    endpoint:
      - "https://zot.example.com:8443"
configs:
  "zot.example.com:8443":
    tls:
      ca_file: /etc/rancher/k3s/certs/internal-ca.pem
```

公网 CA 证书可使用节点默认信任，省略私有 ca_file。Zot 当前示例未开启认证，实例默认不引用拉取 Secret。若启用认证，可在实例 JSON 设置 `imagePullSecret`，并在该集群 Namespace 内预先创建同名 `kubernetes.io/dockerconfigjson` Secret。脚本会把它配置给应用 Pod 和动态 Engine 使用的 ServiceAccount。Rancher 管理镜像另按 Rancher 私有仓库流程准备。

## 3. 准备业务配置和镜像

生成器容器从 `/workspace` 根目录生成目标环境。所有环境使用同一项目脚本，下面以 prod 为例。

```bash
gen --generator operations --generator-type all --environment prod
```

在构建机根据节点架构构建应用并推送到平台 Zot。build 和 push 使用相同 platform。

```bash
node operations/images/images.mjs build --environment prod --platform linux/amd64 --prefix fl --version 0.0.1-SNAPSHOT
node operations/images/images.mjs push --environment prod --platform linux/amd64 --prefix fl --push-prefix zot.example.com:8443/fl --version 0.0.1-SNAPSHOT
node operations/images/images.mjs pull-dependencies --environment prod --platform linux/amd64
node operations/images/images.mjs push-dependencies --environment prod --dependency-prefix zot.example.com:8443/fl
```

所需 Engine profile 由独立项目脚本构建和上传，例如在 `federation-learning-runtime-engine` 下执行。

```bash
node scripts/image-bundle.mjs build --plugin-profile sklearn --platform linux/amd64 --prefix fl --version 0.0.1-SNAPSHOT
node scripts/image-bundle.mjs push --plugin-profile sklearn --platform linux/amd64 --prefix fl --push-prefix zot.example.com:8443/fl --version 0.0.1-SNAPSHOT
```

在业务 RuntimeEngineProfile 中填写 `zot.example.com:8443/fl/federation-learning-runtime-engine:sklearn-0.0.1-SNAPSHOT`，或使用相应 pytorch-vision 等 profile 镜像。训练配置引用所需 Profile。实例 JSON 的 `images` 仅改写静态应用和中间件镜像；动态 Engine 使用业务执行计划中的引用。

复制实例配置并填写真实地址、身份和节点名。

```bash
cp operations/k3s/standalone/platform.example.json operations/k3s/standalone/platform.private.json
cp operations/k3s/standalone/participant.example.json operations/k3s/standalone/participant-a.private.json
```

| 配置 | 含义 |
| --- | --- |
| environment、site、instance | 环境、站点类型和云端产物实例名，每个参与方单独一份 |
| node | Rancher 中可见的节点 kubernetes.io/hostname 值 |
| images | 静态服务的 Zot 镜像及版本 |
| datasetDir、workDir | 已由本地管理员准备的参与方宿主机目录 |
| platformUrl、supportUrl | 参与方访问的平台 API 和 Support API 完整基址 |
| agentEndpoint | 平台可达的该参与方 Agent API 基址 |
| runtimeAgentId、runtimeInfrastructureId、organizationId、runtimeName | 与平台登记匹配的参与方身份，替换示例 ID，重启后保持一致 |
| imagePullSecret | 可选，仅在使用 Registry 认证时填写 |
| tls | provider: auto、站点域名、TLS Secret、Zot 域名和直连配置 direct；平台另填 Zot 内部 upstream |
| javaTrustStoreSecret、engineCaSecret | 使用内部 CA 时的 Java 和动态 Engine 信任配置，见 TLS 文档 |

先部署平台，再准备组织、基础设施和 Agent 身份，安装模式选 `MANUAL_GUIDED`。站点 Ingress 将业务域名转到集群内 APISIX:9080。提前创建 site-tls 和所需 CA Secret，确保所有对外 URL 包含实际端口。API 地址分别带 `/api/federation-learning-platform`、`/api/federation-learning-support`、`/api/federation-learning-runtime-agent`。

### 平台评估验证集

平台节点先创建上传目录 `sudo mkdir -p /data/federation-learning/uploads`，实例 `uploadDir` 可修改该位置。Support 文件存储挂载此持久目录，平台数据库及上传目录需同时备份。已有部署从临时目录迁移时，先停止业务写入，备份 Support 的 `/tmp/medo/file-upload` 内容并迁移到该目录，再应用更新；否则历史模型引用仍在数据库中，但文件会丢失。目录权限按实际镜像用户设置。

平台实例的 `evaluationDatasetDir` 默认为 `/data/federation-learning/evaluation`，先在平台节点创建并准备数据。按 Feature Schema ID 分目录，Engine 只读挂载到 `/workspace/evaluation`。例如：

```text
/data/federation-learning/evaluation/<featureSchemaId>/manifest.json
/data/federation-learning/evaluation/<featureSchemaId>/holdout.csv
```

`manifest.json` 示例：

```json
{
  "featureSchemaId": "替换为实际 UUID",
  "version": "readmission-holdout-v1",
  "file": "holdout.csv",
  "sha256": "替换为 CSV 内容的 SHA-256",
  "features": ["age_years", "systolic_bp_mm_hg", "fasting_glucose_mg_dl"],
  "label": "readmission_risk"
}
```

使用独立于训练数据的固定验证集，字段及顺序匹配模型输入。Engine 校验数据摘要，返回实际混淆矩阵、样本数、验证集版本及摘要；平台校验响应后记录评估结果。缺少目录、清单或镜像不支持 `/evaluations` 都会导致评估失败。发布前确认业务 RuntimeEngineProfile 的镜像同时支持训练及评估，不要复用已缓存的可变标签。此配置不需要固定运行一个评估 Engine。Compose 或其他显式配置 `remote` 模式的部署仍使用原有 HTTP endpoint。

## 4. 云端生成与发布

运维机需 Node.js 和 kubectl，本地渲染不连接参与方。实例配置和生成 overlay 已被 Git 忽略。

```bash
node scripts/prepare-k3s-site.mjs --config operations/k3s/standalone/platform.private.json
node scripts/prepare-k3s-site.mjs --config operations/k3s/standalone/participant-a.private.json
kubectl kustomize operations/k3s/overlays/standalone/prod/platform/platform > operations/k3s/standalone/platform.rendered.yaml
kubectl kustomize operations/k3s/overlays/standalone/prod/participant/participant-a > operations/k3s/standalone/participant-a.rendered.yaml
```

通过 Rancher 的目标集群页面导入 YAML，或下载 Rancher 代理 kubeconfig 并逐次指定 context。云端 kubeconfig 的 server 应指向 Rancher HTTPS 地址的 `/k8s/clusters/...`。参与方本地 `127.0.0.1:6443` 配置留给本地初始化。

```bash
export KUBECONFIG=/secure/rancher-proxy.kubeconfig
PARTICIPANT_CONTEXT=填写Rancher中参与方A的context
kubectl --context "$PARTICIPANT_CONTEXT" get nodes -L kubernetes.io/hostname
```

确认目标后，创建业务 Namespace 和对应站点的实际 Secret。Secret 结构参考 `operations/k3s/environments/prod/sites/<site>/secrets.example.yaml`。数据库密码和 DB_PASSWORD 保持一致，平台与参与方的服务间认证按现有业务配置匹配。Secret 可以通过 Rancher 页面管理；文件和 kubeconfig 放在受控目录。

```bash
kubectl --context "$PARTICIPANT_CONTEXT" create namespace federation-learning-platform --dry-run=client -o yaml \
  | kubectl --context "$PARTICIPANT_CONTEXT" apply -f -
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform apply -f /secure/participant-a-secrets.yaml
# 使用 Registry 认证时，在此创建实例 imagePullSecret 指定的拉取 Secret。
# 标签值使用实例 JSON 中的实际 node 和 runtimeInfrastructureId。
kubectl --context "$PARTICIPANT_CONTEXT" label node participant-a-01 \
  medol.dev/node-role=runtime \
  medol.dev/runtime-infrastructure-id=22222222-2222-4222-8222-222222222222 --overwrite
kubectl --context "$PARTICIPANT_CONTEXT" apply -f operations/k3s/standalone/participant-a.rendered.yaml
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform rollout status deployment/federation-learning-runtime-agent --timeout=300s
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform get pods,svc,pvc
```

平台使用自己的 Rancher context、平台 Secret 和 platform.rendered.yaml。检查 Platform、Support、Console、APISIX、PostgreSQL、UmaDB 就绪。参与方部署完成时应有 Agent、Console 和基础设施；提交训练后再检查按任务生成的 Engine Deployment。

参与方 Agent 使用 Namespace 内的调度 Role，动态 Engine 使用独立且不挂载 API Token 的 ServiceAccount。Agent 和 Engine 挂载同一台服务器的数据集及工作目录。节点标签只是本集群的选址约束，参与方之间的资源边界来自独立集群及各自权限。

## 5. 网络开通

| 来源 | 目标 | 端口与用途 |
| --- | --- | --- |
| 各参与方集群出口 IP | 云端 Rancher 域名 | TCP 8443，HTTPS/WebSocket 管理连接 |
| 云端运维用户 | Rancher 域名 | TCP 8443，控制台和代理 kubectl |
| 平台业务出口 IP | 各参与方网关域名 | TCP 8443，任务下发 |
| 各参与方业务出口 IP | 平台网关域名 | TCP 8443，注册、上报、同步及文件服务 |
| 构建机出口 IP | 平台 Zot 域名 | TCP 8443，推送镜像 |
| 平台及参与方节点出口 IP | 平台 Zot 域名 | TCP 8443，拉取镜像 |
| 相关客户端 | DNS 服务 | UDP/TCP 53，按现网 DNS 配置 |
| 授权用户网络 | 对应业务网关 | 页面访问端口 |

来源填写防火墙实际看到的出口/NAT IP。管理通道由参与方主动建立，参与方 SSH 22 和直接 API 6443 不作为云端接入入口。独立集群之间也无需开通 VXLAN 8472、kubelet 10250 或 etcd 2379–2380。业务层仍需平台与参与方的双向网关访问，Rancher 管理通道不代理业务请求。参与方网关限制为平台和授权用户来源，避免参与方之间横向调用。

## 6. 更新、回滚与故障处理

应用升级时更新实例配置和镜像引用，重新渲染后通过同一 Rancher context 应用，保存每次发布的 YAML。业务 Engine 版本在 RuntimeEngineProfile 和训练配置中管理，对新任务生效。更新 Agent 前先处理正在执行的训练，Agent 挂载 hostPath 的更新使用 Recreate 策略。

```bash
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform get deployments,pods,pvc
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform get events --sort-by=.lastTimestamp
kubectl --context "$PARTICIPANT_CONTEXT" -n federation-learning-platform logs deployment/federation-learning-runtime-agent --tail=100
kubectl --context "$PARTICIPANT_CONTEXT" auth can-i create deployments \
  --as=system:serviceaccount:federation-learning-platform:runtime-engine-scheduler -n federation-learning-platform
```

在 Rancher 中查看 Pod 日志、事件及容器 Shell。Engine Pending 时检查节点标签和目录；ImagePullBackOff 时检查业务镜像引用、节点 Zot 网络/证书/凭据；Forbidden 时检查本集群调度 RoleBinding。管理集群显示离线时由参与方本地管理员检查 K3s、DNS、证书、管理 Agent 和出口连接。

单节点和本地磁盘属于单点部署。各方备份数据库、上传文件、数据集和 K3s 配置。回滚应用时确认数据库兼容，旧 manifest 不会回滚 Secret 或数据。宿主机系统、磁盘或网络失效需要本地或带外运维。合并平台与参与方的 `single-node` 目录属于本地调试方案，正式站点使用本文的独立 `sites/platform` 和 `sites/participant`。


## 7. 本地 k3d 完整链路验证记录

2026-12-13，在平台与参与方两个独立单节点 k3d 集群上，使用 HTTPS Zot、内部 CA 和业务配置锁定的 sklearn 镜像 digest，完成单参与方明文训练任务。任务经过两轮参与方动态 Engine 训练、模型上传、embedded 聚合、平台动态评估 Job，最终状态为 `Completed`，最终模型文件可下载。

训练使用 80 行合成数据；固定验证集版本为 `synthetic-readmission-holdout-v1`，共 8 行，SHA-256 为 `ca8f8a187e1cc4594e2a5eeeb38fe38bdbfe5e5dee97c9be115aaebe9d5f6ccd`。第 1 轮 TP/TN/FP/FN 为 4/0/4/0，第 2 轮为 0/4/0/4，两轮准确率均为 0.5。此结果用于验证业务及部署链路，不代表模型质量。

同时验证：两轮 Engine 回收；平台评估调度账号可以在业务 Namespace 创建 Job，不能创建 Deployment，也不能在 default Namespace 创建 Job；Support 使用持久目录后重启，最终模型内容摘要保持一致。多参与方、安全聚合和其他模型插件未在本次测试中覆盖。
