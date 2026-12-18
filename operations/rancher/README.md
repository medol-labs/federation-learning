# 云端 Rancher 管理服务

> 生产环境以 [prod Helm 配置](prod/README.md) 和 [站点安装说明](../k3s/STANDALONE-RANCHER.md) 为准。管理 context 选择云端平台 K3s，使用 Traefik Ingress，不使用下文旧版外部代理和 NodePort 示例。

Rancher 管理平台集群及各参与方独立 K3s 集群。参与方管理 Agent 主动建立 HTTPS/WebSocket 连接，云端通过 Rancher 代理访问其 Kubernetes API。完整业务部署流程见 [独立 K3s 与 Rancher 运维](../k3s/STANDALONE-RANCHER.md)。

本地独立 Docker Rancher 与 k3d 的 HTTPS 测试使用 [本地验证配置](LOCAL-HTTPS.md)，包含私有 CA、单节点集群接入和代理运维检查。

当前部署入口由 operations 生成器维护，配置位于 `operations/config/common.yml` 的 `rancher` 和各环境覆盖中。默认关闭；本项目已启用，管理站点为 platform，local 使用 Docker/k3d，其余环境使用 Helm。

```bash
gen /opt/codegen/.generator/app/ --generator operations --generator-type rancher --environment prod
gen /opt/codegen/.generator/app/ --generator operations --generator-type rancher --environment local
```

生成结果见 [生产 Helm 部署](prod/README.md) 和 [本地 Docker/k3d 验证](local/README.md)。其他环境采用 `operations/rancher/<environment>/`，每个环境仅生成一套管理配置，不加入各参与方站点的业务清单。安装时显式指定管理 context，证书、私钥和密码在运行时注入。

本目录根部的配置及 LOCAL-HTTPS.md 保留为前次实测记录，新的部署使用环境目录中的生成结果。示例将 Rancher 单副本部署到云端平台集群的 `cattle-system`，使用独立 HTTPS 域名。默认通过 [站点 TLS 代理](../tls/README.md) 直连 Rancher ClusterIP Service。`service.yaml` 和 `nginx.conf.example` 供使用独立外部代理时选用，该路径使用 NodePort 30090。管理服务与平台同机时，共享该服务器的故障域。

## 安装

可优先使用生成的安装命令（内部 CA 参数按实际证书填写）：

```bash
node operations/rancher/prod/rancher.mjs install --context PLATFORM_CONTEXT --ca-file /secure/internal-ca/cacerts.pem --dry-run
# 核对后移除 --dry-run 执行安装/升级。
```

如需手工 Helm 安装，先按 Rancher 支持矩阵选择与平台、参与方 K3s 兼容的 Rancher chart 版本，记录具体版本。安装命令在有平台集群管理权限的云端机器执行。此时云端可以管理平台自己的集群，各参与方后续通过注册建立管理连接。官方 Helm chart、TLS 终止及 Agent 证书校验配置以所选版本为准。[Rancher 安装文档](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/install-upgrade-on-a-kubernetes-cluster/) · [Helm 参数](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/installation-references/helm-chart-options)

```bash
cp operations/rancher/prod/values.yaml operations/rancher/prod/values.private.yaml
# 编辑 hostname。安装与升级均填写实际 chart 版本。
RANCHER_CHART_VERSION=填写选定版本
PLATFORM_CONTEXT=填写平台集群context
helm repo add rancher-stable https://releases.rancher.com/server-charts/stable
helm repo update
helm upgrade --install rancher rancher-stable/rancher \
  --kube-context "$PLATFORM_CONTEXT" --namespace cattle-system --create-namespace \
  --version "$RANCHER_CHART_VERSION" -f operations/rancher/prod/values.private.yaml
kubectl --context "$PLATFORM_CONTEXT" -n cattle-system rollout status deployment/rancher --timeout=600s
```

通过平台实例的 tls 配置部署站点 HTTPS 代理，创建平台证书 Secret。域名需能被各参与方解析。代理保留 Host、转发协议和端口，并支持长连接 WebSocket。用 `https://rancher.example.com/healthz` 检查，再访问控制台按所选版本流程设置管理员。已有外部代理时可应用 service.yaml 并参考 nginx.conf.example 配置转发，30090 限于代理来源。[外部 TLS 终止要求](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/installation-references/helm-chart-options#external-tls-termination)

示例 `agentTLSMode: system-store` 要求证书受 Agent 的系统证书库信任。使用私有 CA 时按官方流程设置 `privateCA` 和 `tls-ca`，确认管理 Agent 的信任配置。TLS 代理模式无需 Rancher chart 创建 Ingress，也无需为本示例额外安装 cert-manager。保持代理与 Rancher 的 `server-url` 为相同的完整 HTTPS 地址。

平台和各参与方需要拉取 Rancher 管理组件镜像。若网络只允许 Zot，按所选 Rancher 版本的官方镜像清单准备完整镜像和 chart，使用 Rancher 的 `systemDefaultRegistry` 及官方离线部署流程。业务的 `images` 映射仅覆盖业务清单中的镜像，Rancher 的管理组件另行交付。Zot 使用 HTTP 时，管理集群与参与方节点都要配置对应的 containerd registry endpoint。[Rancher 私有仓库部署](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/air-gapped-helm-cli-install)

## 接入、授权和维护

在 Rancher 中为每个参与方创建独立的 Generic 注册集群，例如 `fl-participant-a`、`fl-participant-b`。将对应注册命令交给该参与方本地管理员执行一次。命令中的注册凭据按敏感信息管理，使用实际目标集群的 kubeconfig。后续等待集群 Active，通过 Rancher 选择集群管理。每个参与方仅授权自己的集群，云端运维人员按职责授权。注册会授予 Rancher 管理组件集群管理权限，参与方需要在接入时知悉这一点。[注册现有集群](https://ranchermanager.docs.rancher.com/how-to-guides/new-user-guides/kubernetes-clusters-in-rancher-setup/register-existing-clusters)

初期通过 Rancher 页面导入业务 YAML、查看日志和 Pod Shell，或使用 Rancher 下载的代理 kubeconfig 运维。该 kubeconfig 的 server 应指向 `https://rancher.example.com/k8s/clusters/...`。参与方本机的 `127.0.0.1:6443` kubeconfig 用于本地初始化。云端发布时逐次指定 context，核对实例与目标集群对应关系。本文方案的运维命令使用 Rancher 代理连接。[访问集群](https://ranchermanager.docs.rancher.com/how-to-guides/new-user-guides/manage-clusters/access-clusters)

升级 Rancher 前备份管理数据，确认所选版本的升级路径及下游集群兼容性。参与方 K3s 或管理 Agent 离线时，云端无法经该通道修复宿主机网络、磁盘或操作系统问题，应由参与方本地或带外运维处理。
