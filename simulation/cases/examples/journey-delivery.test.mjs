import assert from 'node:assert/strict';
import {createHash} from 'node:crypto';
import {mkdtempSync, readFileSync, rmSync} from 'node:fs';
import {join} from 'node:path';
import {tmpdir} from 'node:os';
import {fileURLToPath} from 'node:url';
import {test} from 'node:test';
import {adoptJourneyUpdate, loadJourneyUpdate, previewJourneyUpdate, selectJourneyParameters} from '../../src/journey-adoption.mjs';
import {compileJourneyCases} from '../../src/journey-compiler.mjs';
import {journeyCaseFingerprint} from '../../src/journey-case-bundle.mjs';
import {executeJourneyPhase, readJourneyRun} from '../../src/journey-run-record.mjs';
import {executeCases, executeJourneyRun} from '../../src/execute-cases.mjs';

const root = new URL('../../../', import.meta.url);
const read = path => JSON.parse(readFileSync(new URL(path, root), 'utf8'));
const config = read('simulation/journey-import.json-example');

test('the shipped reference journey compiles and reports cross-runtime model lineage', async t => {
    const model = read(config.model);
    const source = readFileSync(new URL('.medol/source.medol', root));
    assert.equal(model.metadata.source.sha256, createHash('sha256').update(source).digest('hex'));
    const entries = loadJourneyUpdate(config, fileURLToPath(root));
    const [{plan, error}] = entries;
    assert.ok(plan, error);
    const store = mkdtempSync(join(tmpdir(), 'journey-delivery-'));
    t.after(() => rmSync(store, {recursive: true, force: true}));
    const token = previewJourneyUpdate(store, entries).token;
    adoptJourneyUpdate(store, entries, token);
    const selected = selectJourneyParameters(store, plan, {id: 'local-example', version: 1});
    const parameterSet = {id: selected.id, version: selected.version, fingerprint: selected.fingerprint};
    const inputs = selected.values;
    assert.throws(() => selectJourneyParameters(store, plan, {...parameterSet, version: 2}), /Parameter set version not adopted/);
    const changed = structuredClone(entries);
    changed[0].parameterSets[0].values.participantCount++;
    changed[0].parameterSets[0].fingerprint = createHash('sha256')
        .update(JSON.stringify(changed[0].parameterSets[0].values)).digest('hex');
    assert.match(previewJourneyUpdate(store, changed).changes[0].error, /export a new version/);
    const id = suffix => '00000000-0000-0000-0000-' + String(suffix).padStart(12, '0');
    const participants = [{runtimeId: id(10), slot: 1}, {runtimeId: id(11), slot: 2}];
    assert.equal(inputs.participantCount, participants.length);
    const environment = {status: 'ready', environment: 'test', deploymentId: 'test-deployment'};
    const [{id: preparation}] = plan.cases[0].journey.preparations;
    const data = {
        schemaVersion: 1, status: 'ready', runId: 'lineage-test', environment: environment.environment,
        deploymentId: environment.deploymentId, parameterSet, inputs,
        casePlanFingerprint: createHash('sha256').update(JSON.stringify(plan)).digest('hex'),
        records: [{journey: {[preparation]: {trainingRunConfigurationId: id(1), participants}}}]
    };
    const page = (total, record) => ({status: 'ok', body: {content: record ? [record] : [], page: {totalElements: total}}});
    const execute = wrongSlot => executeCases(plan, environment, data, {
        capabilities: {steps: ['command', 'query'], assertions: ['query']},
        validateEnvironment() {}, validateData() {},
        execute({type, phase, request}) {
            if (request.path.endsWith('/createtrainingjob')) return {status: 'ok', body: {trainingJobId: id(2)}};
            if (type === 'command') return {status: 'ok', body: {}};
            if (request.path.endsWith('/trainingrunconfigurationcatalog')) return page(1, {federationId: id(3), state: 'Draft'});
            if (request.path.endsWith('/trainingjobdashboard')) return page(1, {state: phase === 'given' ? 'Draft' : 'Completed'});
            if (request.path.endsWith('/trainingroundprogress')) {
                const round = request.query['roundNumber.equals'];
                return round === undefined ? page(2) : page(1, {roundId: id(20 + round), aggregatedModelId: id(30)});
            }
            assert.equal(request.endpoint, 'participant');
            assert.equal(request.query['runtimeId.equals'], participants[request.target - 1].runtimeId);
            return page(1, {updateArtifactId: id(40), baseModelId: request.target === wrongSlot ? id(31) : id(30)});
        }
    });
    const passed = await execute();
    assert.equal(passed.status, 'passed', JSON.stringify(passed));
    assert.equal(passed.runId, data.runId);
    assert.deepEqual(passed.parameterSet, parameterSet);

    const request = {plan, environment, data, adapterFingerprint: 'test'};
    let calls = 0;
    const start = () => executeJourneyRun(store, request, async () => {calls++; return execute();});
    assert.equal((await start()).reused, false);
    assert.deepEqual(await start(), {reused: true, report: passed});
    assert.equal(calls, 1);
    await assert.rejects(() => executeJourneyRun(store, {...request, adapterFingerprint: 'different'}, async () => execute()),
        /different journey request/);
    const failed = await execute(2);
    assert.equal(failed.status, 'failed');
    const [, second] = failed.cases[0].steps.find(step => step.iterations).iterations;
    assert.deepEqual(second.target, {runtimeId: participants[1].runtimeId});
    const comparison = second.steps.find(step => step.output?.actual);
    assert.equal(comparison.phase, 'then');
    assert.equal(comparison.status, 'failed');
    assert.deepEqual(comparison.output, {actual: id(31), expected: id(30)});
});

test('a modeled command can address one participant through its logical target', () => {
    const bundle = read(config.bundle);
    const item = bundle.cases[0];
    const contracts = config.contracts.map(read);
    const operation = contracts[1].operations.find(op => op.name === 'ReprofileAgentDataset');
    const inputs = Object.fromEntries(operation.request.fields.filter(field => field.required).map(field =>
        [field.name, {literal: '00000000-0000-0000-0000-000000000002'}]));
    const command = {id: 'reprofile-agent', kind: 'command', elementId: operation.elementId, inputs};
    item.when.push(command);
    const compile = () => {
        item.approval.fingerprint = journeyCaseFingerprint(bundle.model, item);
        return compileJourneyCases(bundle, read(config.model), contracts, config, read(config.preparation))[0];
    };
    assert.match(compile().error, /endpoint target must match/);
    command.target = {parameter: 'participantCount'};
    const {plan, error} = compile();
    assert.ok(plan, error);
    const step = plan.cases[0].steps.find(step => step.journeyRow === command.id);
    assert.equal(step.request.endpoint, 'participant');
    assert.deepEqual(step.request.target, {$ref: 'data.inputs.participantCount'});
});

test('preparing the same request does not repeat side effects, including concurrent and interrupted starts', async t => {
    const store = mkdtempSync(join(tmpdir(), 'journey-preparation-'));
    t.after(() => rmSync(store, {recursive: true, force: true}));
    const request = {deploymentId: 'deployment', inputs: {participants: 2}};
    let finish;
    const first = executeJourneyPhase(store, 'same-run', 'preparation', request,
        () => new Promise(resolve => {finish = resolve;}));
    const never = () => {throw new Error('Must not prepare again');};
    assert.equal((await executeJourneyPhase(store, 'same-run', 'preparation', request, never)).report.status, 'pending-reconciliation');
    finish({status: 'ready', runId: 'same-run'});
    await first;
    assert.equal((await executeJourneyPhase(store, 'same-run', 'preparation', request, never)).report.status, 'ready');
    assert.equal(readJourneyRun(store, 'same-run').execution.status, 'not-started');
    await assert.rejects(() => executeJourneyPhase(store, 'interrupted', 'preparation', request, never), /Must not prepare/);
    assert.equal((await executeJourneyPhase(store, 'interrupted', 'preparation', request, never)).report.status, 'pending-reconciliation');
});
