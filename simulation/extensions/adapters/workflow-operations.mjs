import {resolve} from 'node:path';
import {readFileSync, mkdtempSync, readdirSync} from 'node:fs';
import {createHash} from 'node:crypto';
import {execFileSync} from 'node:child_process';
import {provisionFixtures} from '../../src/runtime/fixtures.mjs';
import {prepareWithoutFixtures} from '../../src/workflow-tasks.mjs';
import {createAdapter, deploymentPlan, runProjectDeployment} from '../runtime/deploy.mjs';
import {prepareCaseData, enrollParticipants, trainingDataPlan} from '../runtime/training-stages.mjs';
import {prepareBaseline} from './baseline-data.mjs';
import {prepareTestEnvironment} from '../runtime/prepare-test-environment.mjs';

export async function configureTestEnvironment({config}, {root}) {
    return prepareTestEnvironment(root, config);
}

export async function deploy({config}) {
    deploymentPlan(config);
    return runProjectDeployment(config, async () => {
        const adapter = await createAdapter(config);
        const apply = adapter.deploy.bind(adapter);
        adapter.deploy = async () => {
            // This scheduling role belongs to this project's aggregation deployment.
            const env = {...process.env, KUBECONFIG: resolve(config.kubeconfigFile)};
            const nodes = JSON.parse(execFileSync('kubectl', ['get', 'nodes', '-o', 'json'], {env, encoding: 'utf8', timeout: 30000}));
            const workers = nodes.items.filter(node => !Object.hasOwn(node.metadata.labels || {}, 'node-role.kubernetes.io/control-plane')
                && !Object.hasOwn(node.metadata.labels || {}, 'node-role.kubernetes.io/master')).map(node => node.metadata.name);
            if (!workers.length) throw new Error('No worker node for aggregation');
            execFileSync('kubectl', ['label', 'node', ...workers, 'medol.dev/node-role=runtime', '--overwrite'], {env, timeout: 30000, stdio: 'inherit'});
            await apply();
        };
        return adapter;
    });
}

export const baseline = prepareBaseline;
export {select} from '../../src/workflow-tasks.mjs';
export const enroll = ({environment, scenario, baseline}) => enrollParticipants(environment, scenario, baseline);
function prepareAki(environment, scenario, root, directory, caseId, architecture) {
    const verification = JSON.parse(readFileSync(resolve(root,'simulation/pipelines/environment-verification.json')));
    if (environment.clusterName !== verification.clusterName) {
        throw new Error('AKI holdout configuration requires the isolated Simulation verification cluster');
    }
    const kubectl = (...args) => execFileSync('kubectl', ['--kubeconfig', environment.kubeconfigFile,
        '-n', environment.namespace || 'federation-learning-platform', ...args], {encoding:'utf8', timeout:200000});
    if (kubectl('config','current-context').trim() !== 'k3d-' + environment.clusterName ||
        environment.participantDeployments?.length !== 2) throw new Error('Expected dedicated two-participant K3d environment');
    const dir = resolve(mkdtempSync(resolve(directory,'aki-')), 'fixtures');
    const single = caseId === 'participants-complete-training';
    const variant = single ? '' : caseId.slice('aki-lstm-two-centers'.length);
    execFileSync(process.execPath, [resolve(root,'simulation/extensions/fixtures/prepare-aki-fixtures.mjs'),
        dir, architecture, '--signal-control', '--independent-test', ...(single ? ['--single-round'] : [])]);
    scenario.arguments.push('--seed-inputs',resolve(dir,'seed-inputs'+variant+'.json'),
        '--participant-dataset',resolve(dir,'center-{slot}/aki.csv'),
        '--runtime-participant-dataset','/workspace/datasets/center-{slot}/aki.csv');
    scenario.fixtures = [1,2].flatMap(slot => ['aki.csv','aki.csv.schema.json'].map(file => {
        const id = 'center-' + slot + '/' + file;
        const source = resolve(dir,id);
        return {id,source,sha256:createHash('sha256').update(readFileSync(source)).digest('hex'),
            destinations:[{transport:'k3d-node-file',nodeSelector:'kubernetes.io/hostname=k3d-' +
                environment.clusterName + '-agent-' + (slot-1),path:'/workspace/datasets/'+id}]};
    }));
    const holdout = resolve(dir,'holdout');
    const data = Object.fromEntries(readdirSync(holdout).map(file=>[file,readFileSync(resolve(holdout,file),'utf8')]));
    const name = 'simulation-eval-' + createHash('sha256').update(JSON.stringify(data)).digest('hex').slice(0,16);
    const deployment = 'deployment/federation-learning-aggregation-runtime-engine';
    const config = JSON.stringify({apiVersion:'v1',kind:'ConfigMap',metadata:{name},data});
    execFileSync('kubectl',['--kubeconfig',environment.kubeconfigFile,'-n',environment.namespace ||
        'federation-learning-platform','apply','-f','-'],{input:config,timeout:30000});
    const spec = {volumes:[{name:'simulation-eval',configMap:{name}}],containers:[{name:'runtime-engine',
        volumeMounts:[{name:'simulation-eval',mountPath:'/simulation-eval',readOnly:true}],
        env:[{name:'RUNTIME_ENGINE_EVALUATION_CONFIG',value:'/simulation-eval/index.json'}]}]};
    kubectl('patch',deployment,'--type=strategic','-p',JSON.stringify({spec:{template:{spec}}}));
    kubectl('rollout','status',deployment,'--timeout=180s');
}

export async function prepare({environment, fixtureScenarios, baseline, cases}, {root,directory}) {
    const ready = prepareWithoutFixtures(environment, baseline, cases);
    if (ready) return ready;
    const caseId = cases.cases[0]?.id;
    const architecture = process.env.FL_SIMULATION_CSV_MODEL;
    if (architecture && (cases.cases.length !== 1 || caseId !== 'participants-complete-training' ||
        !['LOGISTIC','TABNET','GRU'].includes(architecture))) throw new Error('Invalid CSV regression selection');
    const files = new Set(cases.cases.filter(c => c.dataRequirements.length).map(c =>
        fixtureScenarios[architecture ? 'aki-lstm-two-centers' : c.id]));
    if (files.size !== 1 || files.has(undefined)) throw new Error('Selection requires a configured, shared fixture scenario');
    const scenario = JSON.parse(readFileSync(resolve(root, [...files][0]), 'utf8'));
    trainingDataPlan(scenario, cases);
    if (scenario.fixture === 'aki-lstm') {
        if (cases.cases.length !== 1) throw new Error('Run each model in a separate preparation');
        if (architecture) scenario.arguments[scenario.arguments.indexOf('--max-rounds')+1] = '1';
        if (architecture === 'LOGISTIC') scenario.arguments[scenario.arguments.indexOf('--runtime-engine-plugin-profile')+1] = 'sklearn';
        prepareAki(environment,scenario,root,directory,caseId,architecture || 'LSTM');
    }
    const fixtures = provisionFixtures(scenario.fixtures || [], environment, {root});
    const result = await prepareCaseData(environment, scenario, baseline, cases);
    return {...result, fixtures};
}
