// Synthetic plumbing fixtures, not a clinical cohort or a model-quality benchmark.
import {linkSync, mkdirSync, writeFileSync} from 'node:fs';
import {resolve, join} from 'node:path';
import {createHash} from 'node:crypto';

if (!process.argv[2]) throw new Error('Provide a new fixture directory');
const architecture = process.argv[3] ?? 'LSTM';
const signal = process.argv.includes('--signal-control');
const tabular = ['LOGISTIC','TABNET'].includes(architecture);
if (!['LSTM', 'GRU'].includes(architecture) && !tabular) throw new Error('Unknown fixture architecture');
const root = resolve(process.argv[2]);
mkdirSync(root); // never overwrite existing participant data
const trajectory = ['scr', 'scr_to_index_h', 'scr_interval_h', 'scr_delta_from_latest'];
const columns = Array.from({length:6}, (_, i) => trajectory.map(k => k + '_' + i)).flat();
const schema = {staticFeatures:['synthetic_baseline'],
    stats:[[0,0,0,0],[1,1,1,1],[0],[1]]};
const modelInputConfig = tabular ? {features:[...columns,'synthetic_baseline'], label:'y',
    taskType:'BINARY_CLASSIFICATION', ...(architecture === 'TABNET' ? {classCount:2} : {})}
    : {channels:trajectory.map(k => Array.from({length:6}, (_, i) => k + '_' + i)),
    staticFields:schema.staticFeatures, label:'y'};
writeFileSync(join(root, 'model-input-config.json'), JSON.stringify(modelInputConfig, null, 2)+'\n');
const logistic = architecture === 'LOGISTIC';
const plugin = logistic ? 'SKLEARN_LOGISTIC_REGRESSION' : `PYTORCH_${architecture}_CLASSIFIER`;
const featureDomain = 'synthetic-aki-sequence';
const featureSchemaId = 'e9aa8c4b-dfb1-404b-ad43-29b094f0a06b';
const gru = architecture === 'GRU';
const modelId = logistic ? '96004c30-332d-49da-bd27-038648048b1a' : tabular ? '674e7b95-b351-4d88-9a45-d63ea048cab4'
    : gru ? 'a79b5d6b-bbd1-4ef8-baba-f22fbbddf58e' : '83623a69-196d-4f76-8581-a246a0e1b197';
const runtimeEngineProfileId = logistic ? '52863034-27e6-4ee8-bf0f-0879081f83ba' : tabular ? '76ff35a2-06b0-42b7-bf89-e38d9e1c4150'
    : gru ? 'e017a246-1cbb-43b8-9561-7af428268587' : 'da62633c-94d9-41e4-8141-30e917eaab5f';
const profileName = tabular ? 'Simulation '+architecture : gru ? 'Simulation PyTorch GRU' : 'Simulation PyTorch Sequence';
const modelName = 'Synthetic AKI ' + architecture;
const aggregationAlgorithm = logistic ? 'FED_AVG_JSON' : 'FED_AVG_PYTORCH_STATE_DICT';
const schemaRef = {featureSchemaId, featureDomain};
const inputs = {
    featureSchema: {...schemaRef, features:[...columns,...schema.staticFeatures].map(featureName => ({
        featureName, dataType:'DECIMAL', required:true, nullable:false, validationRules:[], isIdentifier:false,
        isSensitive:false, featureTags:[] })), labels:[{labelName:'y',dataType:'INTEGER',cardinality:2,
        classLabels:['0','1'],isMultilabel:false,validationRules:[]}]},
    model:{modelId, modelName, modelPlugin:plugin, modelFormat:'PYTORCH_STATE_DICT'},
    runtimeEngineProfile:{runtimeEngineProfileId,profileName,pluginProfile:'pytorch-tabular',
        supportedModelPluginsDescription:plugin,supportedAggregationAlgorithmsDescription:aggregationAlgorithm},
    trainingRunConfiguration:{...schemaRef,initialModelId:modelId,initialModelName:modelName,initialModelPlugin:plugin,
        runtimeEngineProfileId,runtimeEngineProfileName:profileName,runtimeEnginePluginProfile:'pytorch-tabular',
        modelInputConfig:JSON.stringify(modelInputConfig),optimizer:'ADAMW',lossFunction:'BINARY_CROSS_ENTROPY',
        learningRate:0.001,maxRounds:2,minimumNodesPerRound:2,secureAggregationRequired:false,aggregationAlgorithm},
    dataset:schemaRef,binding:schemaRef,accessValidation:schemaRef,platformMetadata:schemaRef,
    trainingJob:{featureDomain,objective:`Synthetic two-center AKI ${architecture} simulation`}
};
if (tabular) {
    inputs.model.modelFormat = logistic ? 'JSON' : 'PYTORCH_STATE_DICT';
    inputs.runtimeEngineProfile.pluginProfile = logistic ? 'sklearn' : 'pytorch-tabular';
    Object.assign(inputs.trainingRunConfiguration, {runtimeEnginePluginProfile:inputs.runtimeEngineProfile.pluginProfile,
        optimizer:logistic ? 'SGD' : 'ADAM',lossFunction:logistic ? 'BINARY_CROSS_ENTROPY' : 'CROSS_ENTROPY'});
}
if (process.argv.includes('--single-round')) inputs.trainingRunConfiguration.maxRounds = 1;
// A previously registered profile is immutable even when a new image is published.
const image = process.env.FL_RUNTIME_ENGINE_IMAGE?.trim();
if (image) {
    const bytes = createHash('sha256').update(runtimeEngineProfileId + ':' + image).digest();
    bytes[6] = (bytes[6] & 15) | 128;
    bytes[8] = (bytes[8] & 63) | 128;
    const hex = bytes.toString('hex',0,16);
    const id = hex.replace(/(.{8})(.{4})(.{4})(.{4})(.{12})/,'$1-$2-$3-$4-$5');
    const name = profileName+' '+hex.slice(0,8);
    Object.assign(inputs.runtimeEngineProfile,{runtimeEngineProfileId:id,profileName:name});
    Object.assign(inputs.trainingRunConfiguration,{runtimeEngineProfileId:id,runtimeEngineProfileName:name});
}
if (process.env.MEDOL_PIPELINE_RUN_ID) {
    const name = modelName+' '+process.env.MEDOL_PIPELINE_RUN_ID;
    inputs.trainingRunConfiguration.configurationName = name;
    inputs.trainingJob.configurationName = name;
}
const independent = process.argv.includes('--independent-test');
const pins = {};
for (const [slot, count] of [[1,24],[2,40],[3,17],...(independent ? [[4,32]] : [])]) {
    const path = join(root, 'aki-center-' + slot + '.csv');
    const rows = [[...columns,'synthetic_baseline','y'].join(',')];
    for (let n = 0; n < count; n++) {
        const latest = 0.8 + (n % 9) * 0.1 + slot * 0.06;
        const sequence = Array.from({length:6}, (_, i) => {
            const delta = (i-5)*(0.02 + n%4*0.01);
            return [(latest+delta).toFixed(3),(5-i)*4,4,delta.toFixed(3)];
        }).flat();
        const baseline = signal ? (n%8 - 3.5) + slot * 0.02 : (n%8)*0.1;
        const label = signal ? Number(baseline > 0) : Number((n+slot)%3===0);
        rows.push([...sequence,baseline,label].join(','));
    }
    const csv = rows.join('\n')+'\n';
    if (slot >= 3) {
        const directory = join(root,'holdout');
        mkdirSync(directory,{recursive:true});
        const role = slot === 3 ? 'validation' : 'test';
        const version = slot === 3 ? 'synthetic-aki-v1' : 'synthetic-aki-test-v1';
        const sha256 = createHash('sha256').update(csv).digest('hex');
        pins[role+'Dataset'] = {id:role,version,sha256};
        writeFileSync(join(directory,role+'.csv'),csv);
        writeFileSync(join(directory,slot === 3 ? 'manifest.json' : 'test.json'),JSON.stringify({version,file:role+'.csv',
            sha256,featureSchemaId,features:[...columns,...schema.staticFeatures],
            label:'y',...(!tabular ? {sequenceContract:{...schema,mappedChannels:modelInputConfig.channels}} : {})}));
        continue;
    }
    writeFileSync(path,csv);
    writeFileSync(path+'.schema.json',JSON.stringify(schema,null,2)+'\n');
    const site = join(root, 'center-'+slot);
    mkdirSync(site);
    linkSync(path, join(site, 'aki.csv'));
    linkSync(path+'.schema.json', join(site, 'aki.csv.schema.json'));
}
if (independent) {
    writeFileSync(join(root,'holdout/index.json'), JSON.stringify({datasets:{
        validation:{role:'validation',manifest:'manifest.json'},test:{role:'test',manifest:'test.json'}
    }}));
    Object.assign(inputs.trainingRunConfiguration, {localEpochs:architecture === 'TABNET' ? 40 : 6, batchSize:8, learningRate:0.005,
        evaluationConfig:JSON.stringify({mode:'CENTRAL_VALIDATION',...pins})});
}
writeFileSync(join(root,'seed-inputs.json'), JSON.stringify(inputs,null,2)+'\n');
for (const mode of tabular ? [] : ['secure','fedamp']) {
    const variant = structuredClone(inputs);
    const config = variant.trainingRunConfiguration;
    config.secureAggregationRequired = mode === 'secure';
    if (mode === 'fedamp') {
        Object.assign(config, {aggregationAlgorithm:'FEDAMP', personalizationMode:'GLOBAL_ONLY',
            personalizationScope:'FEDERATION', personalizedArtifactPolicy:'NONE'});
        variant.runtimeEngineProfile.supportedAggregationAlgorithmsDescription = 'FED_AVG_PYTORCH_STATE_DICT,FEDAMP';
    }
    writeFileSync(join(root, 'seed-inputs-'+mode+'.json'), JSON.stringify(variant,null,2)+'\n');
}
