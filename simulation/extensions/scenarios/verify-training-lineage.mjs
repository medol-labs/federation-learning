import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {parseEnv} from 'node:util';
import {verifyArtifact} from './verify-artifact.mjs';

// Run after the business workflow completes, using a trusted deployment manifest.
const [manifest, jobId, plugin, count, reason] = process.argv.slice(2);
if (!reason) throw Error('Expected deployment.json jobId plugin completedRounds stopReason');
const env = JSON.parse(readFileSync(manifest, 'utf8'));
assert.ok(env.participantDeployments.length >= 2, 'Expected at least two participants');
assert.ok(Number.isSafeInteger(Number(count)) && Number(count) > 0);
const {platform, support} = env.endpoints;
const token = parseEnv(readFileSync(env.envFile, 'utf8')).MEDOL_SECURITY_INTERNAL_TOKEN;
assert.ok(token);
const headers = {'X-MEDOL-INTERNAL-TOKEN': token};
async function query(path, filters, base = platform) {
    const url = new URL(path, base);
    for (const [key, value] of Object.entries(filters)) url.searchParams.set(key + '.equals', value);
    url.searchParams.set('size', 100);
    const response = await fetch(url, {headers, redirect:'error', signal:AbortSignal.timeout(30000)});
    assert.ok(response.ok, path + ': HTTP ' + response.status);
    const page = await response.json();
    assert.equal(page.content.length, page.page.totalElements);
    return page.content;
}
const trainingJobId = jobId;
const [job] = await query('/trainingjob/trainingjobdashboard', {trainingJobId});
const rejected = reason === 'NO_ELIGIBLE_CHECKPOINT';
assert.equal(job.state?.toUpperCase(), rejected ? 'FAILED' : 'COMPLETED');
assert.equal(job.stopReason, reason);
const [config] = await query('/trainingrunconfiguration/trainingrunconfigurationcatalog',
    {trainingRunConfigurationId:job.trainingRunConfigurationId});
assert.equal(config.initialModelPlugin, plugin);
assert.ok(config.initialModelId && config.modelInputConfig);
if (rejected || reason === 'MAX_ROUNDS') assert.equal(config.maxRounds, Number(count));
const rounds = await query('/traininground/trainingroundprogress', {trainingJobId});
assert.equal(rounds.length, Number(count));
const models = await query('/modelartifact/modelartifactcatalog', {trainingJobId, modelScope:'GLOBAL'});
assert.equal(models.length, rounds.length);
let parent = config.initialModelId, best;
const evidence = [];
const updates = new Set();
for (const round of rounds.sort((a,b) => a.roundNumber-b.roundNumber)) {
    assert.equal(round.roundNumber, evidence.length+1);
    assert.equal(round.state?.toUpperCase(), rejected && round.roundNumber === Number(count) ? 'FAILED' : 'COMPLETED');
    assert.equal(round.baseModelId, parent);
    assert.equal(round.acceptedModelUpdateCount, env.participantDeployments.length);
    const participants = new Set();
    for (const slot of env.participantDeployments) {
        const executions = await query('/roundexecution/roundexecutioncatalog',
            {trainingJobId, roundId:round.roundId}, slot.endpoint);
        assert.equal(executions.length, 1);
        assert.ok(executions[0].updateArtifactId && executions[0].runtimeId);
        assert.ok(!updates.has(executions[0].updateArtifactId), 'Repeated participant update');
        updates.add(executions[0].updateArtifactId);
        assert.equal(executions[0].trainingJobId, jobId);
        assert.equal(executions[0].roundId, round.roundId);
        participants.add(executions[0].runtimeId);
    }
    assert.deepEqual(participants, new Set(round.selectedParticipants.map(p=>p.runtimeId)));
    assert.equal(participants.size, env.participantDeployments.length);
    const model = models.find(item => item.modelId === round.aggregatedModelId);
    assert.ok(model);
    assert.equal(model.baseGlobalModelId, parent);
    assert.equal(model.roundId, round.roundId);
    assert.equal(model.trainingJobId, trainingJobId);
    assert.equal(model.featureSchemaId, config.featureSchemaId);
    assert.equal(model.modelPlugin, plugin);
    assert.equal(model.trainingRunConfigurationId, job.trainingRunConfigurationId);
    assert.deepEqual(JSON.parse(model.modelInputConfig), JSON.parse(config.modelInputConfig));
    const snapshot = JSON.parse(model.trainingSnapshot);
    for (const key of ['optimizer','lossFunction','learningRate','localEpochs','batchSize','aggregationAlgorithm'])
        assert.equal(snapshot[key], config[key], key);
    assert.ok(model.evaluatedSampleCount > 0 && model.validationDatasetDigest);
    assert.equal(model.validationDatasetDigest, round.validationDatasetDigest);
    const summary = JSON.parse(model.evaluationSummary);
    const score = summary.metrics?.[job.selectionMetric || config.selectionMetric || 'ACCURACY'];
    let eligible = Number.isFinite(score) && score >= 0 && score <= 1;
    if (model.evaluationTaskType === 'BINARY_CLASSIFICATION') {
        const {truePositiveCount:tp, trueNegativeCount:tn, falsePositiveCount:fp, falseNegativeCount:fn} = summary;
        assert.ok([tp,tn,fp,fn].every(n => Number.isSafeInteger(n) && n >= 0));
        assert.equal(tp + tn + fp + fn, model.evaluatedSampleCount);
        eligible &&= tp > 0 && tn > 0;
    } else {
        const primary = model.evaluationTaskType === 'SEGMENTATION' ? 'DICE' : 'MACRO_F1';
        eligible &&= summary.metrics?.NON_DEGENERATE === 1 && summary.metrics[primary] > 0;
    }
    const gate = JSON.parse(config.evaluationConfig || '{}').qualityGate;
    for (const [metric, threshold] of Object.entries(gate?.minimumMetrics ?? {})) {
        const value = summary.metrics?.[metric];
        eligible &&= Number.isFinite(value) && value >= threshold && value <= 1;
    }
    if (eligible && (!best || score > best.score)) best = {score, modelId:model.modelId, iteration:round.roundNumber};
    const artifact = await verifyArtifact(model, [support], () => headers);
    evidence.push({round:round.roundNumber, roundId:round.roundId, participants:[...participants], parent,
        score, eligible, evaluated:model.evaluatedSampleCount, validationDigest:model.validationDatasetDigest, artifact});
    parent = model.modelId;
}
if (rejected) {
    assert.equal(best, undefined);
    assert.ok(job.blockedReason && job.finalModelId == null && job.bestIteration == null && job.bestScore == null);
} else {
    assert.ok(best, 'A successful job requires an eligible checkpoint');
    assert.equal(job.bestIteration, best.iteration);
    assert.equal(job.bestScore, best.score);
    if (reason === 'TARGET_REACHED') assert.ok(best.score >= (config.targetScore ?? config.minimumAccuracy));
    assert.equal(job.finalModelId, best.modelId);
}
assert.deepEqual(models.filter(m=>m.selectedForJob).map(m=>m.modelId), best ? [best.modelId] : []);
console.log(JSON.stringify({jobId, plugin, reason, best, evidence}, null, 2));
