# Rancher (local)

Generated optional management component. Mode: docker; version: v2.13.1; management site: platform.

One Rancher management deployment per environment, outside business site manifests. Participants register their own independent K3s clusters; they do not install another Rancher server. Registration grants Rancher administrative access to that cluster.

Configure operations/config/common.yml and operations/config/<environment>.yml, then regenerate. Set rancher.enabled: false to stop emitting these assets. Obsolete generator-owned files are removed when changing mode/version or disabling generation; runtime .work/ and live deployments are preserved. Private keys, CA keys, passwords, registration tokens and kubeconfigs belong in ignored .work/ or external secure storage.

## Local Docker + single-node k3d

Docker is a test profile, not a production installation. Requires Docker Compose, OpenSSL, Node.js, k3d and kubectl.

```bash
node rancher.mjs prepare
node rancher.mjs up
node rancher.mjs check
node rancher.mjs cluster
```

prepare generates a 30-day private CA, HTTPS certificate and random bootstrap password in .work/ with restricted permissions. Existing complete credentials are reused; partial certificate sets fail instead of replacing existing keys. Read .work/rancher.env for the admin bootstrap password; change it at first login. Browser trust of .work/ca.crt is a separate local action. HTTPS URL: https://rancher.k3d.test:24443; localhost:24443 is also in the certificate.

up creates the dedicated Docker network and starts Compose with a persistent named volume. Both uppercase and lowercase proxy variables are set explicitly to avoid inherited OrbStack proxies. Set RANCHER_OUTBOUND_PROXY and RANCHER_NO_PROXY in .work/rancher.env when an egress proxy is required; keep internal domains and networks excluded.

cluster creates only one k3d server, preserves the default kubeconfig/context, saves .work/k3d.kubeconfig, and maps the Rancher hostname to its current container IP in CoreDNS. Re-run cluster after a Rancher container IP change. Do not use localhost/.localhost as the Agent server URL.

### v2.13.1 Docker management dependencies

This pinned compatibility profile preserves a Turtles-managed CAPI installation. Otherwise it installs Rancher Turtles with cluster-api-operator.cluster-api.enabled=false before the standalone CAPI chart so only one manager provisions CAPI. Never delete cattle-capi-system or transfer its ownership to resolve a conflict. The profile grants the API extension list/watch access only to its own CA Secret. Other versions do not receive these workarounds automatically. First download the Rancher local management cluster kubeconfig to secure storage:

```bash
node rancher.mjs dependencies --kubeconfig /secure/rancher-local.kubeconfig --context MANAGEMENT_CONTEXT --dry-run
# Review then remove --dry-run. Helm is required.
```

The script verifies that the supplied context is this Docker Rancher's management cluster before installing anything. CAPI image: rancher/cluster-api-controller:v1.10.6. Rancher-managed images require registry access or an independently prepared official offline image bundle. The compatibility profile is not a complete air-gap image list.

A webhook with no ready endpoints can block a Docker Rancher restart. Inspect internal webhook, CAPI and API extension health; do not automatically disable admission checks or TLS to mask the failure. This generator never relaxes admission policies.

## Register independent participants

1. Install each participant's own single-node K3s; never join it to another participant's cluster.
2. Ensure its nodes and pods resolve the Rancher HTTPS hostname, trust the CA and can reach the HTTPS/WebSocket endpoint. Use the complete server URL before creating registration tokens.
3. Create an imported Generic cluster in Rancher. Download its registration manifest with trusted CA verification and save it outside source control. Apply it once using that participant's local kubeconfig. Do not generate or commit registration tokens.
4. Wait for Active, not merely a ready Pod. Confirm the certificate policy (strict for a private CA).
5. Download the Rancher proxy kubeconfig. Its server must use /k8s/clusters/<clusterId>. Use it to query nodes and create/read/delete a temporary ConfigMap in a temporary namespace. Direct access to the participant's API is not this management-channel test.

Rancher management traffic is initiated by the participant over HTTPS/WSS. It does not require inbound SSH or exposing the participant's Kubernetes API to cloud operators. Business application HTTPS connections and image pulls are separate network flows. Grant each participant access only to its own cluster and grant cloud operators the intended management roles.

## Verification

Use the trusted CA with curl to check /healthz and the UI. An untrusted CA or incorrect hostname must fail. Check cattle-cluster-agent, Rancher webhook and CAPI, then perform the proxy-kubectl test. Keep original admission failure policies; never use insecure-skip-tls-verify to declare success. Certificate changes require updating browser, node and agent trust as appropriate.

## Sources

- [Rancher installation](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/)
- [Docker test installation](https://ranchermanager.docs.rancher.com/getting-started/installation-and-upgrade/other-installation-methods/rancher-on-a-single-node-with-docker/)
