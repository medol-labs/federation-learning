import assert from 'node:assert/strict';
import {test} from 'node:test';
import {readFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import {prepareJourneyTraining} from './prepare-training-journey.mjs';

const root = fileURLToPath(new URL('../../../', import.meta.url));
const cases = JSON.parse(readFileSync(new URL('../../cases/approved/training-workflow-v2.json', import.meta.url)));
const environment = {status: 'ready', target: 'kubernetes', environment: 'test', deploymentId: 'test-deployment',
    kubeconfigFile: '/tmp/test-config', endpoints: {platform: 'http://platform', support: 'http://support'},
    participantDeployments: [{slot: 1}, {slot: 2}]};
const baseline = {schemaVersion: 1, mode: 'baseline', status: 'ready', environment: 'test', deploymentId: 'test-deployment', records: []};

const trainingRunConfigurationId = '10000000-0000-0000-0000-000000000001';
const runtimeIdFor = slot => `20000000-0000-0000-0000-00000000000${slot}`;

test('journey preparation parameterizes the existing setup and exposes only modeled outputs', async () => {
    const calls = [];
    const result = await prepareJourneyTraining({environment, baseline, cases, inputs: {participantCount: 2, roundCount: 3}}, {root, runId:'run-3'}, {
        provision: () => calls.push('provision'),
        prepare: async (deployment, scenario, data, plan) => {
            calls.push('prepare');
            assert.equal(deployment, environment);
            assert.equal(data, baseline);
            assert.equal(plan, cases);
            assert.deepEqual(scenario.arguments.slice(-6), ['--participant-count', '2', '--max-rounds', '3', '--training-run-key', 'journey-run-3']);
            return {status: 'ready', records: [{participants: [1, 2].map(slot => ({
                runtimeId: runtimeIdFor(slot), slot, trainingRunConfigurationId, runtimeAgentEndpoint: 'http://internal'
            }))}]};
        }
    });
    assert.deepEqual(calls, ['provision', 'prepare']);
    assert.deepEqual(result, {trainingRunConfigurationId, participants: [
        {runtimeId:runtimeIdFor(1),slot:1}, {runtimeId:runtimeIdFor(2),slot:2}
    ]});
});

test('journey preparation rejects invalid parameters or baselines before provisioning', async () => {
    const provision = () => assert.fail('must not provision');
    const params = {root, runId:'run-4'};
    await assert.rejects(prepareJourneyTraining({environment, baseline, cases, inputs: {participantCount: 4, roundCount: 2}}, params, {provision}), /fit the deployment/);
    await assert.rejects(prepareJourneyTraining({environment, baseline: {...baseline, deploymentId:'other'}, cases, inputs: {participantCount: 2, roundCount: 2}}, params, {provision}), /different/);
});
