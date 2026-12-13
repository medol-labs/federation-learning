#!/usr/bin/env node
import {existsSync, mkdirSync, readFileSync, writeFileSync} from 'node:fs';
import {dirname, join, relative, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';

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
const app = participant ? 'federation-learning-runtime-agent' : 'federation-learning-platform';
const appEnv = {PLATFORM_RUNTIME_K3S_ENABLED: 'false'};
const resources = [];
const patches = [];
const pullSecrets = imagePullSecret ? [{name: imagePullSecret}] : [];
const agentAccount = 'runtime-engine-scheduler';
const engineAccount = 'runtime-engine';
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
}
patches.push({path: 'application.yaml'});
if (imagePullSecret) patches.push({target: {kind: 'Deployment'}, patch: JSON.stringify([
    {op: 'add', path: '/spec/template/spec/imagePullSecrets', value: pullSecrets}
])});
const output = join(root, 'operations/k3s/overlays/standalone', environment, site, instance);
mkdirSync(output, {recursive: true});
const write = (name, object) => writeFileSync(join(output, name), JSON.stringify(object, null, 2) + '\n');
write('application.yaml', {apiVersion: 'apps/v1', kind: 'Deployment', metadata: {name: app}, spec: {
    replicas: 1,
    ...(participant ? {strategy: {type: 'Recreate', rollingUpdate: null}} : {}),
    template: {spec: {
        nodeSelector: {'kubernetes.io/hostname': node},
        automountServiceAccountToken: participant,
        serviceAccountName: participant ? agentAccount : 'default',
        ...(participant ? {volumes} : {}),
        containers: [{name: app, env: Object.entries(appEnv).map(([name, value]) => ({name, value})),
            ...(participant ? {volumeMounts: mounts} : {})}]
    }}
}});
if (participant) write('runtime-rbac.yaml', {apiVersion: 'v1', kind: 'List', items: resources});
write('kustomization.yaml', {apiVersion: 'kustomize.config.k8s.io/v1beta1', kind: 'Kustomization', namespace,
    resources: [relative(output, source), ...(participant ? ['runtime-rbac.yaml'] : [])], patches,
    ...(config.images ? {images: config.images} : {})});
console.log(`Prepared ${relative(root, output)}. Render with kubectl kustomize and apply through the matching Rancher cluster context.`);
if (participant) console.log(`Label node ${node} with medol.dev/node-role=runtime and medol.dev/runtime-infrastructure-id=${config.runtimeInfrastructureId}.`);
