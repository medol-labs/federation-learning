# Rancher (staging)

Generated optional management component. Mode: helm; version: v2.13.1; management site: platform.

One Rancher management deployment per environment, outside business site manifests. Participants register their own independent K3s clusters; they do not install another Rancher server. Registration grants Rancher administrative access to that cluster.

Configure operations/config/common.yml and operations/config/<environment>.yml, then regenerate. Set rancher.enabled: false to stop emitting these assets. Obsolete generator-owned files are removed when changing mode/version or disabling generation; runtime .work/ and live deployments are preserved. Private keys, CA keys, passwords, registration tokens and kubeconfigs belong in ignored .work/ or external secure storage.

## Install and upgrade

Requires Helm and kubectl. Bring your own HTTPS certificate. Version is pinned in configuration.json; Helm uses the official stable chart repository. Select the management cluster explicitly:

```bash
node rancher.mjs install --context MANAGEMENT_CONTEXT --ca-file /secure/ca.crt --dry-run
# Remove --dry-run after reviewing the selected context and certificate paths.
```

The script creates cattle-system and the required TLS/CA Secrets from runtime files using stdin; no private values are generated into the repository. Repeat install for upgrades using the same context, version and reviewed values.yaml.

TLS terminates at an external proxy. Use nginx.conf.example with actual certificate paths and node IP; apply service.nodeport.yaml only if the proxy needs NodePort. A proxy inside the management cluster can use rancher.cattle-system.svc.cluster.local:80 directly. Allow NodePort only from the proxy.

privateCA: true and agentTLSMode: strict are generated. tls-ca contains the trusted CA chain, not a private key.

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
