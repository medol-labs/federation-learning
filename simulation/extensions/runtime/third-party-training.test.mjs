import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import test from 'node:test';
import {checkCaseEnvironment, loadCaseLibrary, selectCases} from '../../src/cases.mjs';
import {trainingArguments} from './training-stages.mjs';

const read = path => JSON.parse(readFileSync(path, 'utf8'));
for (const mode of ['global', 'personalized']) test('third-party training: ' + mode, () => {
  const selection = read('simulation/pipelines/select-third-party-22-' + mode + '.json');
  const plan = selectCases(loadCaseLibrary(read('simulation/cases/catalog.json')), selection);
  const environment = {status: 'ready', deploymentId: 'test', environment: 'local', target: 'k3d',
    kubeconfigFile: 'test.yaml', endpoints: {platform: 'http://platform', support: 'http://support'}};
  for (const n of [2, 20, 23]) assert.throws(() => checkCaseEnvironment(plan, {...environment, participantDeployments: Array(n).fill({})}));
  environment.participantDeployments = Array.from({length:22}, (_,i) => ({slot:i+1}));
  if (mode === 'personalized') {
    assert.throws(() => checkCaseEnvironment(plan, environment), /densenetLocalAdaptationEndToEnd/);
    environment.verifiedCapabilities = {densenetLocalAdaptationEndToEnd:true};
  }
  checkCaseEnvironment(plan, environment);
  const fixtures = read('simulation/extensions/scenarios/training-fixtures.json');
  const args = trainingArguments(environment, read(fixtures[selection.ids[0]]));
  assert.equal(args[args.indexOf('--participant-count')+1], '22');
  assert.equal(args[args.indexOf('--federation-mode')+1], mode);
});
