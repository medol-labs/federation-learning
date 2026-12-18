#!/usr/bin/env node
import {existsSync, mkdirSync, readFileSync, rmSync, writeFileSync} from 'node:fs';
import {dirname, join, relative, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
import {traefikConfig, siteIngress, externalHttpService} from '../operations/k3s/scripts/site-ingress.mjs';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
if (process.argv.length !== 4 || process.argv[2] !== '--config') {
    throw new Error('Usage: node scripts/prepare-k3s-site.mjs --config <instance.private.json>');
}
const config = JSON.parse(readFileSync(resolve(process.argv[3]), 'utf8'));
const {environment, site, instance, node, imagePullSecret} = config;
if (!/^[a-z][a-z0-9-]*$/.test(environment ?? '') || !/^[a-z][a-z0-9-]*$/.test(instance ?? '')
    || !['platform', 'participant'].includes(site) || !node?.trim()) {
    throw new Error('Configure environment, site (platform or participant), instance and node.');
}
const source = join(root, 'operations/k3s/environments', environment, 'sites', site);
if (!existsSync(join(source, 'kustomization.yaml'))) throw new Error(`Generate the site first: ${source}`);
const model = JSON.parse(readFileSync(join(root, 'operations/model', environment, 'operations-model.json'), 'utf8'));
const namespace = model.name;
const participant = site === 'participant';
const access = model.environments.find(e => e.name === environment)?.traefik;
if (config.tls?.provider === 'auto') {
    const {direct} = config.tls;
    if (access?.enabled) {
        config.tls.provider = 'traefik';
        config.tls.httpsPort = access.httpsPort;
        for (const key of ['platformUrl', 'supportUrl', 'agentEndpoint', 'supportPublicUrl']) {
            if (config[key]) config[key] = config[key].replace('{httpsPort}', String(access.httpsPort));
        }
    } else {
        if (!direct?.registry) throw new Error('Configure tls.direct.registry for deployments without Traefik');
        for (const key of participant ? ['platformUrl', 'supportUrl', 'agentEndpoint'] : ['supportPublicUrl']) {
            if (!direct[key]) throw new Error(`Configure tls.direct.${key} for deployments without Traefik`);
            config[key] = direct[key];
        }
        delete config.tls;
    }
    const registry = access?.enabled ? config.tls.zotDomain + ':' + access.httpsPort : direct.registry;
    for (const image of config.images ?? []) {
        if (image.newName?.startsWith('{registry}/')) image.newName = image.newName.replace('{registry}', registry);
    }
} else if (access && config.tls?.provider === 'traefik' && !access.enabled) {
    throw new Error('Traefik is disabled; migrate the site to tls.provider=auto with direct endpoints');
}
const app = participant ? 'federation-learning-runtime-agent' : 'federation-learning-platform';
const appEnv = {PLATFORM_RUNTIME_K3S_ENABLED: 'false', SERVER_FORWARD_HEADERS_STRATEGY: 'framework'};
const resources = [];
const patches = [];
const uploadDir = config.uploadDir ?? '/data/federation-learning/uploads';
if (!participant && !uploadDir.startsWith('/')) throw new Error('uploadDir must be absolute.');
const pullSecrets = imagePullSecret ? [{name: imagePullSecret}] : [];
const agentAccount = 'runtime-engine-scheduler';
const engineAccount = 'runtime-engine';
const evaluationAccount = 'global-evaluation-scheduler';
let volumes = [];
let mounts = [];
if (participant) {
    for (const key of ['platformUrl', 'supportUrl', 'agentEndpoint']) {
        const url = new URL(config[key]);
        if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password || url.search || url.hash) {
            throw new Error(`${key} must be an HTTP(S) URL without credentials, query or fragment`);
        }
    }
    for (const key of ['runtimeAgentId', 'runtimeInfrastructureId', 'organizationId', 'runtimeName']) {
        if (!config[key]?.trim()) throw new Error(`Missing participant configuration: ${key}`);
    }
    const datasetDir = config.datasetDir ?? '/data/federation-learning/datasets';
    const workDir = config.workDir ?? '/data/federation-learning/training-work';
    if (![datasetDir, workDir].every(path => path.startsWith('/'))) throw new Error('Data and work directories must be absolute.');
    volumes = [
        {name: 'runtime-datasets', hostPath: {path: datasetDir, type: 'Directory'}},
        {name: 'runtime-work', hostPath: {path: workDir, type: 'Directory'}}
    ];
    mounts = [
        {name: 'runtime-datasets', mountPath: '/workspace/datasets', readOnly: true},
        {name: 'runtime-work', mountPath: '/workspace/tmp/runtime-engine'}
    ];
    delete appEnv.PLATFORM_RUNTIME_K3S_ENABLED;
    Object.assign(appEnv, {
        FEDERATION_LEARNING_PLATFORM_URL: config.platformUrl,
        FEDERATION_LEARNING_SUPPORT_URL: config.supportUrl,
        MEDOL_SYNC_SOURCE_BASE_URL: config.platformUrl,
        MEDOL_SYNC_SOURCE_BASE_URLS_DICTIONARYMAINTENANCE: config.supportUrl,
        RUNTIME_AGENT_ENDPOINT: config.agentEndpoint,
        RUNTIME_AGENT_ENDPOINT_SCOPE: 'EXTERNAL',
        RUNTIME_AGENT_INSTALL_MODE: 'MANUAL_GUIDED',
        RUNTIME_AGENT_ID: config.runtimeAgentId,
        RUNTIME_INFRASTRUCTURE_ID: config.runtimeInfrastructureId,
        RUNTIME_AGENT_ORGANIZATION_ID: config.organizationId,
        RUNTIME_AGENT_RUNTIME_NAME: config.runtimeName,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_ENABLED: 'true',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_MODE: 'kubernetes',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_NAMESPACE: namespace,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_SERVICE_ACCOUNT_NAME: engineAccount,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_DATASET_HOST_PATH: datasetDir,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_RUNTIME_HOST_PATH: workDir,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_RUNTIME_ROOT: '/workspace/tmp/runtime-engine',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_RUNTIME_ROOT_HOST_ROOT: '/workspace/tmp/runtime-engine',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_DATASET_HOST_ROOT: '/workspace/datasets',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_DATASET_CONTAINER_ROOT: '/workspace/datasets',
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_NODE_NAME: node,
        RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_HEALTH_TIMEOUT: 'PT5M'
    });
    if (config.engineCaSecret) appEnv.RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_CA_SECRET = config.engineCaSecret;
    resources.push(
        {apiVersion: 'v1', kind: 'ServiceAccount', metadata: {name: agentAccount}, imagePullSecrets: pullSecrets},
        {apiVersion: 'v1', kind: 'ServiceAccount', metadata: {name: engineAccount}, automountServiceAccountToken: false, imagePullSecrets: pullSecrets},
        {apiVersion: 'rbac.authorization.k8s.io/v1', kind: 'Role', metadata: {name: agentAccount}, rules: [
            {apiGroups: ['apps'], resources: ['deployments'], verbs: ['get', 'list', 'watch', 'create', 'patch', 'update', 'delete']},
            {apiGroups: [''], resources: ['services', 'pods'], verbs: ['get', 'list', 'watch', 'create', 'patch', 'update', 'delete']}
        ]},
        {apiVersion: 'rbac.authorization.k8s.io/v1', kind: 'RoleBinding', metadata: {name: agentAccount},
            subjects: [{kind: 'ServiceAccount', name: agentAccount, namespace}],
            roleRef: {apiGroup: 'rbac.authorization.k8s.io', kind: 'Role', name: agentAccount}}
    );
} else {
    const evaluationDir = config.evaluationDatasetDir ?? '/data/federation-learning/evaluation';
    if (!evaluationDir.startsWith('/')) throw new Error('evaluationDatasetDir must be absolute.');
    Object.assign(appEnv, {
        PLATFORM_RUNTIME_EVALUATION_MODE: 'kubernetes',
        PLATFORM_RUNTIME_EVALUATION_NAMESPACE: namespace,
        PLATFORM_RUNTIME_EVALUATION_NODE_NAME: node,
        PLATFORM_RUNTIME_EVALUATION_SERVICE_ACCOUNT_NAME: 'global-evaluation-engine',
        PLATFORM_RUNTIME_EVALUATION_DATASET_HOST_PATH: evaluationDir
    });
    resources.push(
        {apiVersion: 'v1', kind: 'ServiceAccount', metadata: {name: evaluationAccount}, imagePullSecrets: pullSecrets},
        {apiVersion: 'v1', kind: 'ServiceAccount', metadata: {name: 'global-evaluation-engine'}, automountServiceAccountToken: false, imagePullSecrets: pullSecrets},
        {apiVersion: 'rbac.authorization.k8s.io/v1', kind: 'Role', metadata: {name: evaluationAccount}, rules: [
            {apiGroups: ['batch'], resources: ['jobs'], verbs: ['get', 'create', 'delete']},
            {apiGroups: [''], resources: ['services'], verbs: ['create', 'delete']}
        ]},
        {apiVersion: 'rbac.authorization.k8s.io/v1', kind: 'RoleBinding', metadata: {name: evaluationAccount},
            subjects: [{kind: 'ServiceAccount', name: evaluationAccount, namespace}],
            roleRef: {apiGroup: 'rbac.authorization.k8s.io', kind: 'Role', name: evaluationAccount}}
    );
}
let controller;
let siteOrigin;
if (config.tls?.provider === 'traefik') {
    const tls = config.tls;
    const port = tls.httpsPort ?? access?.httpsPort ?? 8443;
    controller = traefikConfig(port);
    siteOrigin = new URL(`https://${tls.domain}:${port}`).origin;
    resources.push(siteIngress({domain: tls.domain, secretName: tls.secretName, name: 'site-api', service: 'apisix', port: 9080}));
    patches.push({target: {kind: 'Service', name: 'apisix'}, patch: JSON.stringify([
        {op: 'replace', path: '/spec/type', value: 'ClusterIP'},
        {op: 'remove', path: '/spec/ports/0/nodePort'}
    ])});
    if (participant) {
        if (new URL(config.agentEndpoint).origin !== siteOrigin) throw new Error('agentEndpoint must match the site HTTPS origin');
    } else {
        const rancher = JSON.parse(readFileSync(join(root, 'operations/rancher', environment, 'configuration.json')));
        if (rancher.mode !== 'helm' || rancher.site !== site || rancher.tlsTermination !== 'ingress' ||
            rancher.ingressClassName !== 'traefik' || rancher.httpsPort !== port) {
            throw new Error('Platform Rancher must use the same Traefik ingress and httpsPort');
        }
        if (new Set([tls.domain, tls.zotDomain, rancher.hostname]).size !== 3) throw new Error('Use distinct ingress domains');
        const [registry, endpoints] = externalHttpService('site-registry', tls.zotUpstream);
        resources.push(registry, endpoints, siteIngress({domain: tls.zotDomain, secretName: tls.secretName,
            name: 'site-registry', service: registry.metadata.name, port: registry.spec.ports[0].port}));
    }
} else if (config.tls) {
    if (config.tls.provider && config.tls.provider !== 'nginx') throw new Error('Unsupported TLS provider');
    const tls = config.tls;
    const domains = [tls.domain, ...(site === 'platform' ? [tls.rancherDomain, tls.zotDomain] : [])];
    if (!tls.image || !tls.secretName || domains.some(domain => !/^[a-zA-Z0-9.-]+$/.test(domain ?? ''))) {
        throw new Error('tls requires image, secretName and DNS domain(s).');
    }
    const routes = [{domain: tls.domain, upstream: 'http://apisix:9080'}];
    if (site === 'platform') {
        const upstream = new URL(tls.zotUpstream);
        if (upstream.protocol !== 'http:' || upstream.username || upstream.password || upstream.pathname !== '/' || upstream.search || upstream.hash) {
            throw new Error('tls.zotUpstream must be a plain internal HTTP origin.');
        }
        routes.push({domain: tls.rancherDomain, upstream: 'http://rancher.cattle-system.svc.cluster.local:80'},
            {domain: tls.zotDomain, upstream: upstream.origin});
    }
    const nginx = `map $http_upgrade $connection_upgrade { default upgrade; '' close; }
${routes.map(route => `server {
    listen 443 ssl;
    server_name ${route.domain};
    ssl_certificate /etc/nginx/tls/tls.crt;
    ssl_certificate_key /etc/nginx/tls/tls.key;
    ssl_protocols TLSv1.2 TLSv1.3;
    client_max_body_size 0;
    location / {
        proxy_pass ${route.upstream};
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-Proto https;
        proxy_set_header X-Forwarded-Port 443;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;
        proxy_connect_timeout 30s;
        proxy_read_timeout 1800s;
        proxy_send_timeout 1800s;
        proxy_request_buffering off;
        proxy_buffering off;
    }
}`).join('\n')}\n`;
    resources.push(
        {apiVersion: 'v1', kind: 'ConfigMap', metadata: {name: 'site-https'}, data: {'default.conf': nginx}},
        {apiVersion: 'apps/v1', kind: 'Deployment', metadata: {name: 'site-https'}, spec: {
            replicas: 1, strategy: {type: 'Recreate'}, selector: {matchLabels: {app: 'site-https'}},
            template: {metadata: {labels: {app: 'site-https'}}, spec: {
                automountServiceAccountToken: false, nodeSelector: {'kubernetes.io/hostname': node},
                containers: [{name: 'nginx', image: tls.image, ports: [{name: 'https', containerPort: 443, hostPort: 443}],
                    readinessProbe: {tcpSocket: {port: 443}, periodSeconds: 5},
                    volumeMounts: [{name: 'config', mountPath: '/etc/nginx/conf.d', readOnly: true},
                        {name: 'tls', mountPath: '/etc/nginx/tls', readOnly: true}]}],
                volumes: [{name: 'config', configMap: {name: 'site-https'}}, {name: 'tls', secret: {secretName: tls.secretName}}]
            }}
        }}
    );
}
for (const backend of participant ? [app] : [app, 'federation-learning-support']) {
    const publicSupportUrl = config.supportPublicUrl ?? (config.tls ? `${siteOrigin ?? 'https://' + config.tls.domain}/api/federation-learning-support` : undefined);
    const support = backend === 'federation-learning-support';
    const backendVolumes = [
        ...(config.javaTrustStoreSecret ? [{name: 'java-truststore', secret: {secretName: config.javaTrustStoreSecret}}] : []),
        ...(support ? [{name: 'uploaded-files', hostPath: {path: uploadDir, type: 'Directory'}}] : [])
    ];
    const backendMounts = [
        ...(config.javaTrustStoreSecret ? [{name: 'java-truststore', mountPath: '/etc/medol/tls', readOnly: true}] : []),
        ...(support ? [{name: 'uploaded-files', mountPath: '/workspace/uploads'}] : [])
    ];
    patches.push({target: {kind: 'Deployment', name: backend}, patch: JSON.stringify({
        apiVersion: 'apps/v1', kind: 'Deployment', metadata: {name: backend}, spec: {template: {spec: {
            containers: [{name: backend, env: [
                {name: 'SERVER_FORWARD_HEADERS_STRATEGY', value: 'framework'},
                ...(support ? [{name: 'FILE_UPLOAD_LOCAL_ROOT_DIRECTORY', value: '/workspace/uploads'}] : []),
                ...(!participant && backend === 'federation-learning-support' && publicSupportUrl
                    ? [{name: 'FILE_UPLOAD_PUBLIC_BASE_URL', value: publicSupportUrl}] : []),
                ...(config.javaTrustStoreSecret ? [{name: 'JDK_JAVA_OPTIONS', value: '-Djavax.net.ssl.trustStore=/etc/medol/tls/truststore.p12 -Djavax.net.ssl.trustStoreType=PKCS12 -Djavax.net.ssl.trustStorePassword=changeit'}] : [])
            ], ...(backendMounts.length ? {volumeMounts: backendMounts} : {})}],
            ...(backendVolumes.length ? {volumes: backendVolumes} : {}),
            ...(support ? {nodeSelector: {'kubernetes.io/hostname': node}} : {})
        }}}
    })});
}
patches.push({path: 'application.yaml'});
if (imagePullSecret) patches.push({target: {kind: 'Deployment'}, patch: JSON.stringify([
    {op: 'add', path: '/spec/template/spec/imagePullSecrets', value: pullSecrets}
])});
const output = join(root, 'operations/k3s/overlays/standalone', environment, site, instance);
mkdirSync(output, {recursive: true});
const write = (name, object) => writeFileSync(join(output, name), JSON.stringify(object, null, 2) + '\n');
const components = [];
const extraResources = [];
if (config.secureAggregation?.enabled === true) {
    components.push(relative(output, join(root, 'operations/extensions/secure-aggregation', site)));
    if (!participant) {
        const image = config.secureAggregation.image;
        if (!image || !/(:[^/:]+|@sha256:[a-f0-9]{64})$/.test(image) || image.endsWith(':latest'))
            throw Error('secureAggregation.image must specify the aggregation image version or digest');
        const engine = 'federation-learning-aggregation-runtime-engine';
        const template = readFileSync(join(root, 'operations/extensions/platform-runtime/platform-aggregation-runtime-engine.yaml'), 'utf8');
        writeFileSync(join(output, 'aggregation.yaml'), template.replaceAll('{{environment}}', environment));
        extraResources.push('aggregation.yaml');
        patches.push({target: {kind: 'Deployment', name: engine}, patch: JSON.stringify({
            apiVersion: 'apps/v1', kind: 'Deployment', metadata: {name: engine},
            spec: {template: {spec: {
                nodeSelector: {'$patch': 'replace', 'kubernetes.io/hostname': node},
                containers: [{name: 'runtime-engine', image}]
            }}}
        })});
        appEnv.FL_AGGREGATION_RUNTIME_ENGINE_ENDPOINT = 'http://' + engine + ':8080';
        appEnv.FL_AGGREGATION_MODE = 'runtime-engine';
    }
}
if (!controller) {
    for (const file of ['traefik-config.yaml', 'registry-bootstrap.yaml']) rmSync(join(output, file), {force: true});
}
if (controller) {
    write('traefik-config.yaml', controller);
    if (!participant) {
        // Bootstrap the registry before pulling workloads through its public hostname.
        write('registry-bootstrap.yaml', {apiVersion: 'v1', kind: 'List', items: resources.filter(
            item => item.metadata.name === 'site-registry' || item.metadata.name === 'site-registry-external'
        ).map(item => ({...item, metadata: {...item.metadata, namespace}}))});
    }
}
write('application.yaml', {apiVersion: 'apps/v1', kind: 'Deployment', metadata: {name: app}, spec: {
    replicas: 1,
    ...(participant ? {strategy: {type: 'Recreate', rollingUpdate: null}} : {}),
    template: {spec: {
        nodeSelector: {'kubernetes.io/hostname': node},
        automountServiceAccountToken: true,
        serviceAccountName: participant ? agentAccount : evaluationAccount,
        ...(participant ? {volumes} : {}),
        containers: [{name: app, env: Object.entries(appEnv).map(([name, value]) => ({name, value})),
            ...(participant ? {volumeMounts: mounts} : {})}]
    }}
}});
if (resources.length) write('site-resources.yaml', {apiVersion: 'v1', kind: 'List', items: resources});
write('kustomization.yaml', {apiVersion: 'kustomize.config.k8s.io/v1beta1', kind: 'Kustomization', namespace,
    resources: [relative(output, source), ...extraResources, ...(resources.length ? ['site-resources.yaml'] : [])], patches,
    ...(components.length ? {components} : {}),
    ...(config.images ? {images: config.images} : {})});
console.log(`Prepared ${relative(root, output)}. Render with kubectl kustomize and apply through the matching Rancher cluster context.`);
if (participant) console.log(`Label node ${node} with medol.dev/node-role=runtime and medol.dev/runtime-infrastructure-id=${config.runtimeInfrastructureId}.`);
