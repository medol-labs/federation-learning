import test from 'node:test';
import assert from 'node:assert/strict';
import {cpSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {dirname, join, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';
import {spawnSync} from 'node:child_process';

const project = resolve(dirname(fileURLToPath(import.meta.url)), '..');

test('renders isolated Rancher-managed K3s sites with business-selected dynamic engines', () => {
    const root = mkdtempSync(join(tmpdir(), 'fl-rancher-sites-'));
    try {
        mkdirSync(join(root, 'scripts'), {recursive: true});
        const script = join(root, 'scripts/prepare-k3s-site.mjs');
        cpSync(join(project, 'scripts/prepare-k3s-site.mjs'), script);
        for (const name of ['secure-aggregation', 'platform-runtime']) {
            const path = 'operations/extensions/' + name;
            cpSync(join(project, path), join(root, path), {recursive:true});
        }
        for (const file of ['operations/k3s/scripts/site-ingress.mjs', 'operations/rancher/prod/configuration.json']) {
            mkdirSync(dirname(join(root, file)), {recursive: true});
            cpSync(join(project, file), join(root, file));
        }
        for (const env of ['prod', 'test']) {
            cpSync(join(project, `operations/k3s/environments/${env}/sites`), join(root, `operations/k3s/environments/${env}/sites`), {recursive: true});
            mkdirSync(join(root, `operations/model/${env}`), {recursive: true});
            cpSync(join(project, `operations/model/${env}/operations-model.json`), join(root, `operations/model/${env}/operations-model.json`));
        }
        const run = config => {
            const file = join(root, `${config.instance}.json`);
            writeFileSync(file, JSON.stringify(config));
            return spawnSync(process.execPath, [script, '--config', file], {encoding: 'utf8'});
        };
        const render = config => {
            const prepared = run(config);
            assert.equal(prepared.status, 0, prepared.stderr);
            const output = join(root, 'operations/k3s/overlays/standalone', config.environment, config.site, config.instance);
            const rendered = spawnSync('kubectl', ['kustomize', output], {encoding: 'utf8'});
            assert.equal(rendered.status, 0, rendered.stderr);
            return {yaml: rendered.stdout, output};
        };
        const platform = JSON.parse(readFileSync(join(project, 'operations/k3s/standalone/platform.example.json')));
        const central = render(platform);
        assert.match(central.yaml, /name: PLATFORM_RUNTIME_K3S_ENABLED\s+value: "false"/);
        assert.match(central.yaml, /name: PLATFORM_RUNTIME_EVALUATION_MODE\s+value: kubernetes/);
        assert.match(central.yaml, /serviceAccountName: global-evaluation-scheduler/);
        assert.match(central.yaml, /name: FILE_UPLOAD_LOCAL_ROOT_DIRECTORY\s+value: \/workspace\/uploads/);
        assert.match(central.yaml, /path: \/data\/federation-learning\/uploads/);
        const platformResources = JSON.parse(readFileSync(join(central.output, 'site-resources.yaml'))).items;
        assert.deepEqual(platformResources.find(item => item.kind === 'Role').rules.flatMap(rule => rule.resources).sort(), ['jobs', 'services']);
        assert.match(central.yaml, /zot.example.com:8443\/fl\/library\/postgres:16/);
        assert.doesNotMatch(central.yaml, /hostPort:|nodePort:|site-https|rancher.example.com|HelmChartConfig/);
        assert.match(central.yaml, /host: zot.example.com/);
        assert.match(central.yaml, /kind: EndpointSlice/);
        assert.match(central.yaml, /host: platform.example.com/);
        const chart = JSON.parse(readFileSync(join(central.output, 'traefik-config.yaml')));
        const bootstrap = JSON.parse(readFileSync(join(central.output, 'registry-bootstrap.yaml')));
        assert.deepEqual(bootstrap.items.map(i => i.kind), ['Service', 'EndpointSlice', 'Ingress']);
        assert.ok(bootstrap.items.every(i => i.metadata.namespace === 'federation-learning-platform'));
        const {ports} = JSON.parse(chart.spec.valuesContent);
        assert.equal(ports.web.expose.default, false);
        assert.equal(ports.websecure.exposedPort, 8443);
        assert.match(central.yaml, /name: FILE_UPLOAD_PUBLIC_BASE_URL\s+value: https:\/\/platform.example.com:8443\/api\/federation-learning-support/);
        assert.match(run({...platform, tls: {...platform.tls, provider: 'traefik', httpsPort: 9443}}).stderr, /same Traefik/);
        assert.doesNotMatch(central.yaml, /name: (training-engine|aggregation-engine)/);
        const participant = JSON.parse(readFileSync(join(project, 'operations/k3s/standalone/participant.example.json')));
        assert.doesNotMatch(central.yaml, /PAILLIER|aggregation-finalized/);
        assert.match(run({...platform, secureAggregation:{enabled:true}}).stderr, /secureAggregation.image/);
        const secure = render({...platform, instance:'encrypted', secureAggregation:{enabled:true,image:'registry.example.com/fl/aggregate:1.2'}});
        assert.match(secure.yaml, /image: registry.example.com\/fl\/aggregate:1.2/);
        assert.match(secure.yaml, /SECURE_AGGREGATION_PAILLIER_ENABLED/);
        assert.match(secure.yaml, /secretName: aggregation-custody/);
        assert.match(secure.yaml, /port: 18110/);
        assert.match(secure.yaml, /port: 8080/);
        assert.doesNotMatch(secure.yaml, /medol.dev\/node-role: runtime|\{\{environment\}\}/);
        const enrolled = render({...participant, instance:'enrolled', secureAggregation:{enabled:true}});
        assert.match(enrolled.yaml, /value: aggregation-enrollment/);
        assert.doesNotMatch(enrolled.yaml, /aggregation-custody|wrapping-key|PAILLIER_DATABASE_URL/);
        const first = render({...participant, imagePullSecret: 'registry-pull', javaTrustStoreSecret: 'java-ca', engineCaSecret: 'service-ca'});
        assert.match(first.yaml, /name: RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_MODE\s+value: kubernetes/);
        assert.match(first.yaml, /name: RUNTIME_AGENT_ENDPOINT\s+value: https:\/\/participant-a.example.com:8443\/api\/federation-learning-runtime-agent/);
        assert.match(first.yaml, /name: FEDERATION_LEARNING_SUPPORT_URL\s+value: https:\/\/platform.example.com:8443\/api\/federation-learning-support/);
        assert.match(first.yaml, /host: participant-a.example.com/);
        assert.doesNotMatch(first.yaml, /nodePort:|kind: EndpointSlice|site-https/);
        assert.match(first.yaml, /automountServiceAccountToken: true/);
        assert.match(first.yaml, /kind: RoleBinding/);
        assert.doesNotMatch(first.yaml, /kind: ClusterRole|name: training-engine|prestarted|fl\/federation-learning-runtime-engine:/);
        assert.match(first.yaml, /name: JDK_JAVA_OPTIONS/);
        assert.match(first.yaml, /secretName: java-ca/);
        assert.match(first.yaml, /name: RUNTIME_AGENT_LOCAL_RUNTIME_ENGINE_KUBERNETES_CA_SECRET\s+value: service-ca/);
        const rbac = JSON.parse(readFileSync(join(first.output, 'site-resources.yaml'))).items;
        const engineAccount = rbac.find(item => item.kind === 'ServiceAccount' && item.metadata.name === 'runtime-engine');
        assert.equal(engineAccount.automountServiceAccountToken, false);
        assert.deepEqual(engineAccount.imagePullSecrets, [{name: 'registry-pull'}]);
        const role = rbac.find(item => item.kind === 'Role');
        assert.deepEqual(role.rules.flatMap(rule => rule.resources).sort(), ['deployments', 'pods', 'services']);
        const second = render({...participant, instance: 'participant-b', node: 'participant-b-01',
            tls: {...participant.tls, domain: 'participant-b.example.com'},
            agentEndpoint: 'https://participant-b.example.com:8443/api/federation-learning-runtime-agent',
            runtimeAgentId: '44444444-4444-4444-8444-444444444444'});
        assert.notEqual(second.output, first.output);
        assert.match(second.yaml, /participant-b-01/);
        assert.doesNotMatch(second.yaml, /participant-a.example.com/);
        const rerendered = spawnSync('kubectl', ['kustomize', first.output], {encoding: 'utf8'});
        assert.equal(rerendered.stdout, first.yaml);
        assert.match(render({...participant, environment: 'test'}).yaml, /federation-learning-runtime-agent-test-config/);
        const withoutTls = render({...participant, ...participant.tls.direct, instance: 'external-proxy', tls: undefined, images: []});
        assert.doesNotMatch(withoutTls.yaml, /hostPort: 443/);
        const legacy = render({...participant, ...participant.tls.direct, images: [], instance: 'legacy', tls: {
            image: 'nginx:stable-alpine', domain: 'participant-a.example.com', secretName: 'site-tls'
        }, agentEndpoint: 'https://participant-a.example.com/api/federation-learning-runtime-agent'});
        assert.match(legacy.yaml, /hostPort: 443/);
        assert.match(run({...participant, ...participant.tls.direct, tls: {...participant.tls, provider: 'traefik', httpsPort: 0}}).stderr, /Invalid ingress/);
        const invalid = run({...participant, platformUrl: 'file:///tmp/platform'});
        assert.notEqual(invalid.status, 0);
        assert.match(invalid.stderr, /platformUrl must be an HTTP/);
        const modelPath = join(root, 'operations/model/prod/operations-model.json');
        const model = JSON.parse(readFileSync(modelPath));
        model.environments.find(e => e.name === 'prod').traefik.enabled = false;
        writeFileSync(modelPath, JSON.stringify(model));
        for (const site of [platform, participant]) {
            const direct = render(site);
            assert.match(direct.yaml, /nodePort: 30080/);
            assert.match(direct.yaml, /zot.example.com:5000\/fl/);
            assert.match(direct.yaml, /http:\/\/platform.example.com:30080\/api/);
            assert.doesNotMatch(direct.yaml, /kind: Ingress|site-https|EndpointSlice|:8443|\{registry\}/);
            for (const f of ['traefik-config.yaml', 'registry-bootstrap.yaml']) {
                assert.throws(() => readFileSync(join(direct.output, f)), {code: 'ENOENT'});
            }
        }
    } finally {
        rmSync(root, {recursive: true, force: true});
    }
});
