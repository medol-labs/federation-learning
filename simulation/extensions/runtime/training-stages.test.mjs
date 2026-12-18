import {test} from 'node:test';
import assert from 'node:assert/strict';
import {prepareCaseData, enrollParticipants, trainingArguments} from './training-stages.mjs';
import {approveCases} from '../../src/cases.mjs';
import {readFileSync, mkdtempSync, rmSync} from 'node:fs';
import {execFileSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
import {trainingDataPlan} from './training-stages.mjs';

test('immutable profiles follow the engine image while configurations follow the run', t => {
  const dir = mkdtempSync(join(tmpdir(), 'engine-profile-'));
  t.after(() => rmSync(dir, {recursive:true, force:true}));
  const prepare = (run, image) => {
    const folder = join(dir, run);
    execFileSync(process.execPath, [fileURLToPath(new URL('../fixtures/prepare-aki-fixtures.mjs', import.meta.url)),
      folder, 'TABNET', '--signal-control', '--independent-test', '--single-round'], {
      env: {...process.env, MEDOL_PIPELINE_RUN_ID:run, FL_RUNTIME_ENGINE_IMAGE:image}
    });
    const seed = JSON.parse(readFileSync(join(folder, 'seed-inputs.json')));
    const config = seed.trainingRunConfiguration;
    assert.equal(config.runtimeEngineProfileId, seed.runtimeEngineProfile.runtimeEngineProfileId);
    assert.equal(config.runtimeEngineProfileName, seed.runtimeEngineProfile.profileName);
    assert.equal(config.configurationName, seed.trainingJob.configurationName);
    return config;
  };
  const first = prepare('first', 'engine:v1');
  const retry = prepare('retry', 'engine:v1');
  const upgrade = prepare('upgrade', 'engine:v2');
  assert.equal(first.runtimeEngineProfileId, retry.runtimeEngineProfileId);
  assert.notEqual(first.configurationName, retry.configurationName);
  assert.notEqual(first.runtimeEngineProfileId, upgrade.runtimeEngineProfileId);
  assert.notEqual(first.runtimeEngineProfileName, upgrade.runtimeEngineProfileName);
});

test('CSV regression variants bind the intended model, evaluation pins and algorithm', t => {
  const dir = mkdtempSync(join(tmpdir(), 'csv-regression-'));
  t.after(() => rmSync(dir, {recursive:true, force:true}));
  for (const [model, plugin] of Object.entries({
    LSTM:'PYTORCH_LSTM_CLASSIFIER', GRU:'PYTORCH_GRU_CLASSIFIER',
    TABNET:'PYTORCH_TABNET_CLASSIFIER', LOGISTIC:'SKLEARN_LOGISTIC_REGRESSION'
  })) {
    const folder = join(dir,model);
    execFileSync(process.execPath,[fileURLToPath(new URL('../fixtures/prepare-aki-fixtures.mjs',import.meta.url)),
      folder, model, '--signal-control', '--independent-test', ...(model === 'LSTM' ? [] : ['--single-round'])]);
    for (const suffix of model === 'LSTM' ? ['', '-secure', '-fedamp'] : ['']) {
      const seed = JSON.parse(readFileSync(join(folder,'seed-inputs'+suffix+'.json')));
      const config = seed.trainingRunConfiguration;
      assert.equal(config.initialModelPlugin, plugin);
      assert.equal(seed.model.modelPlugin, plugin);
      assert.equal(config.maxRounds, model === 'LSTM' ? 2 : 1);
      assert.equal(config.secureAggregationRequired, suffix === '-secure');
      assert.equal(config.aggregationAlgorithm, suffix === '-fedamp' ? 'FEDAMP' :
        model === 'LOGISTIC' ? 'FED_AVG_JSON' : 'FED_AVG_PYTORCH_STATE_DICT');
      assert.ok(JSON.parse(config.evaluationConfig).testDataset.sha256);
    }
  }
});

test('AKI K3d preparation matches the approved case and pins distinct evaluation data', t => {
  const load = path => JSON.parse(readFileSync(new URL(path, import.meta.url)));
  const plan = load('../../cases/approved/aki-training-v2.json');
  const scenario = load('../scenarios/aki-training.json');
  assert.deepEqual(trainingDataPlan(scenario, plan).caseIds, ['aki-lstm-two-centers']);
  const dir = mkdtempSync(join(tmpdir(), 'aki-test-'));
  t.after(() => rmSync(dir, {recursive:true, force:true}));
  const root = join(dir,'fixtures');
  execFileSync(process.execPath, [fileURLToPath(new URL('../fixtures/prepare-aki-fixtures.mjs',import.meta.url)),
    root,'LSTM','--signal-control','--independent-test']);
  const read = file => readFileSync(join(root,file),'utf8');
  const seed = JSON.parse(read('seed-inputs.json')).trainingRunConfiguration;
  assert.deepEqual(JSON.parse(seed.modelInputConfig),plan.cases[0].variables.modelInputConfig);
  const pins = JSON.parse(seed.evaluationConfig);
  const index = JSON.parse(read('holdout/index.json'));
  const sha = path => createHash('sha256').update(read(path)).digest('hex');
  const hashes = [1,2].map(slot => sha('center-'+slot+'/aki.csv'));
  for (const role of ['validation','test']) {
    const pin = pins[role+'Dataset'];
    const item = index.datasets[pin.id];
    assert.equal(item.role, role);
    const manifest = JSON.parse(read('holdout/'+item.manifest));
    assert.equal(manifest.version,pin.version);
    assert.equal(sha('holdout/'+manifest.file),pin.sha256);
    hashes.push(pin.sha256);
  }
  assert.equal(new Set(hashes).size,4);
});
const scenario = JSON.parse(readFileSync(new URL('../scenarios/two-participant-training.json', import.meta.url)));

const environment = {status: 'ready', target: 'kubernetes', environment: 'local', deploymentId: 'test', kubeconfigFile: '/tmp/test-config', participantDeployments: [{slot: 1}, {slot: 2}], endpoints: {platform: 'http://platform', support: 'http://support'}};
const baseline = {schemaVersion: 1, mode: 'baseline', status: 'ready', environment: 'local', deploymentId: 'test', records: []};
test('enrollment only registers deployed participants and requires actual endpoints', async () => {
  const calls = [];
  let complete = true;
  const factory = async () => ({participantCount: 2, validateConnection: async () => {}, waitReady: async () => {}, verifyBaseline: async () => {},
    enrollParticipant: async slot => calls.push(slot),
    dataSnapshot: () => ({participants: [1, 2].map(id => ({runtimeId: String(id), runtimeAgentEndpoint: complete ? `http://agent-${id}` : null}))}),
    cleanup: async () => calls.push('cleanup')});
  const result = await enrollParticipants(environment, {}, baseline, factory);
  assert.equal(result.mode, 'enrollment');
  assert.deepEqual(calls, [1, 2, 'cleanup']);
  complete = false;
  await assert.rejects(enrollParticipants(environment, {}, baseline, factory), /incomplete/);
  await assert.rejects(enrollParticipants(environment, {}, {...baseline, deploymentId: 'other'}, factory), /different/);
});
const approved = approveCases({schemaVersion: 2, cases: [{id: 'test', title: 'Test', origin: 'manual', status: 'review', reviewIssues: [], prerequisites: [], dataRequirements: [{id: 'participants'}], timeoutMs: 1000, cleanupPolicy: 'retain',
  steps: [{id: 'submit', type: 'command', command: 'SubmitTraining'}, {id: 'verify', type: 'query', query: 'VerifyTraining'}],
  assertions: [{type: 'query', stepId: 'verify', path: 'verified', operator: 'equals', expected: true}]}]}, 'test');
test('case preparation rejects missing or foreign baselines and unapproved cases before side effects', async () => {
  const create = () => assert.fail('must not create adapter');
  await assert.rejects(prepareCaseData(environment, {}, null, approved, create), /baseline/);
  await assert.rejects(prepareCaseData(environment, {}, {...baseline, deploymentId: 'other'}, approved, create), /different/);
  const draft = structuredClone(approved); draft.cases[0].status = 'draft';
  await assert.rejects(prepareCaseData(environment, {}, baseline, draft, create), /approval/);
});
test('data preparation never invokes infrastructure creation or deployment', async () => {
  const calls = [];
  const data = await prepareCaseData(environment, {...scenario, arguments: []}, baseline, approved, async args => {
    assert.equal(args[args.indexOf('--kubeconfig-file') + 1], '/tmp/test-config');
    return {participantCount: 2, validateConnection: async () => calls.push('connect'), waitReady: async () => {},
      bootstrap: async () => assert.fail('must not reinitialize baseline'), verifyBaseline: async () => {}, prepareParticipant: async slot => calls.push(slot),
      dataSnapshot: () => ({trainingRunKey: 'configuration', participants: ['one', 'two'].map(id => ({runtimeAgentId: id, runtimeId: id, datasetId: id, trainingRunConfigurationId: 'configuration'}))}), cleanup: () => calls.push('cleanup')};
  });
  assert.deepEqual(calls, ['connect', 1, 2, 'cleanup']);
  assert.equal(data.deploymentId, environment.deploymentId);
  assert.equal(data.status, 'ready');
  assert.equal(data.mode, 'case');
  assert.deepEqual(data.caseIds, ['test']);
});
test('unidentified deployment is rejected before adapter creation', () => {
  assert.throws(() => trainingArguments({}, {}), /ready deployment/);
});
test('data preparation keeps the deployed registry and gateway rather than local defaults', () => {
  const args = trainingArguments({...environment, imagePrefix: 'registry.example/fl', imageVersion: 'test-release', endpoints: {...environment.endpoints, gateway: 'http://host:31080'}}, {});
  assert.equal(args[args.indexOf('--app-image-prefix') + 1], 'registry.example/fl');
  assert.equal(args[args.indexOf('--image-version') + 1], 'test-release');
  assert.equal(args[args.indexOf('--gateway-url') + 1], 'http://host:31080');
});
test('platform-only deployment cannot silently provision agents during data preparation', () => {
  assert.throws(() => trainingArguments({...environment, participantDeployments: []}, {}), /Deploy participant slots/);
});
test('dry runs and skipped business preparation cannot create ready fixtures', () => {
  const args = trainingArguments(environment, {arguments: ['--dry-run', 'true', '--skip-runtime-agent-data', 'true']});
  assert.equal(args[args.lastIndexOf('--dry-run') + 1], 'false');
  assert.equal(args[args.lastIndexOf('--skip-runtime-agent-data') + 1], 'false');
});
test('incomplete prepared fixtures fail and still clean up tunnels', async () => {
  let cleaned = false;
  await assert.rejects(prepareCaseData(environment, scenario, baseline, approved, async () => ({participantCount: 1,
    validateConnection: async () => {}, waitReady: async () => {}, verifyBaseline: async () => {},
    prepareParticipant: async () => {}, dataSnapshot: () => ({participants: []}), cleanup: () => {cleaned = true;}
  })), /incomplete/);
  assert.equal(cleaned, true);
});
test('unmapped data requirements are rejected before creating adapters', async () => {
  await assert.rejects(prepareCaseData(environment, {...scenario, dataRequirements: {}}, baseline, approved,
    () => assert.fail('must not create adapter')), /Unmapped/);
});
