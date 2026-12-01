import {readFileSync} from 'node:fs';
import {resolve} from 'node:path';
import {prepareCaseData, trainingArguments, trainingDataPlan} from '../runtime/training-stages.mjs';
import {checkApproval, checkCases, checkCaseEnvironment} from '../../src/cases.mjs';
import {validateBaselineManifest} from '../../src/data-plan.mjs';
import {provisionFixtures} from '../../src/runtime/fixtures.mjs';

const isUuid = value => typeof value === 'string' && /^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/i.test(value);

export async function prepareJourneyTraining({environment, baseline, cases, inputs}, {root, runId}, {
    prepare = prepareCaseData,
    provision = provisionFixtures
} = {}) {
    const {participantCount, roundCount} = inputs ?? {};
    if (!Number.isInteger(participantCount) || participantCount < 1
        || participantCount > (environment?.participantDeployments?.length ?? 0)) {
        throw new Error('Participant count must fit the deployment');
    }
    if (!Number.isInteger(roundCount) || roundCount < 1) throw new Error('A positive round count is required');
    if (typeof runId !== 'string' || !/^[A-Za-z0-9][A-Za-z0-9_-]*$/.test(runId)) throw new Error('A valid run id is required');
    const scenario = JSON.parse(readFileSync(resolve(root, 'simulation/extensions/scenarios/twenty-participant-training.json'), 'utf8'));
    // The existing initializer uses the last value for each flag. The quorum follows participantCount.
    scenario.arguments.push('--participant-count', String(participantCount), '--max-rounds', String(roundCount),
        '--training-run-key', `journey-${runId}`);
    checkCases(cases);
    checkApproval(cases);
    checkCaseEnvironment(cases, environment);
    validateBaselineManifest(baseline, environment);
    trainingArguments(environment, scenario);
    trainingDataPlan(scenario, cases);
    provision(scenario.fixtures, environment, {root});
    const result = await prepare(environment, scenario, baseline, cases);
    const participants = result.records?.[0]?.participants;
    const configuration = participants?.[0]?.trainingRunConfigurationId;
    if (result.status !== 'ready' || !Array.isArray(participants)
        || participants.length !== participantCount || !isUuid(configuration)) {
        throw new Error('Expected a ready participant manifest with one shared training configuration');
    }
    const validParticipant = item => item?.trainingRunConfigurationId === configuration
        && isUuid(item.runtimeId) && Number.isInteger(item.slot)
        && item.slot >= 1 && item.slot <= participantCount;
    if (!participants.every(validParticipant)
        || new Set(participants.map(item => item.runtimeId.toLowerCase())).size !== participantCount
        || new Set(participants.map(item => item.slot)).size !== participantCount) {
        throw new Error('Expected distinct prepared runtime identities and slots for the shared configuration');
    }
    return {
        trainingRunConfigurationId: configuration,
        participants: participants.map(({runtimeId, slot}) => ({runtimeId, slot}))
    };
}
