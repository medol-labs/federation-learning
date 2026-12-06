// Synthetic plumbing fixtures, not a clinical cohort or a model-quality benchmark.
import {linkSync, mkdirSync, writeFileSync} from 'node:fs';
import {resolve, join} from 'node:path';
import {createHash} from 'node:crypto';

if (!process.argv[2]) throw new Error('Provide a new fixture directory');
const root = resolve(process.argv[2]);
mkdirSync(root); // never overwrite existing participant data
const trajectory = ['scr', 'scr_to_index_h', 'scr_interval_h', 'scr_delta_from_latest'];
const columns = Array.from({length:6}, (_, i) => trajectory.map(k => k + '_' + i)).flat();
const schema = {modelPlugin:'PYTORCH_LSTM_CLASSIFIER', staticFeatures:['synthetic_baseline'],
    stats:[[0,0,0,0],[1,1,1,1],[0],[1]]};
const modelInputConfig = {channels:trajectory.map(k => Array.from({length:6}, (_, i) => k + '_' + i)),
    staticFields:schema.staticFeatures, label:'y'};
writeFileSync(join(root, 'model-input-config.json'), JSON.stringify(modelInputConfig, null, 2)+'\n');
const plugin = schema.modelPlugin;
const featureDomain = 'synthetic-aki-sequence';
const featureSchemaId = 'e9aa8c4b-dfb1-404b-ad43-29b094f0a06b';
const modelId = '83623a69-196d-4f76-8581-a246a0e1b197';
const runtimeEngineProfileId = 'da62633c-94d9-41e4-8141-30e917eaab5f';
const profileName = 'Simulation PyTorch Sequence';
const modelName = 'Synthetic AKI LSTM';
const aggregationAlgorithm = 'FED_AVG_PYTORCH_STATE_DICT';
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
    trainingJob:{featureDomain,objective:'Synthetic two-center AKI LSTM simulation'}
};
writeFileSync(join(root, 'seed-inputs.json'), JSON.stringify(inputs,null,2)+'\n');
for (const mode of ['secure','fedamp']) {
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
for (const [slot, count] of [[1,24],[2,40],[3,17]]) {
    const path = join(root, 'aki-center-' + slot + '.csv');
    const rows = [[...columns,'synthetic_baseline','y'].join(',')];
    for (let n = 0; n < count; n++) {
        const latest = 0.8 + (n % 9) * 0.1 + slot * 0.06;
        const sequence = Array.from({length:6}, (_, i) => {
            const delta = (i-5)*(0.02 + n%4*0.01);
            return [(latest+delta).toFixed(3),(5-i)*4,4,delta.toFixed(3)];
        }).flat();
        rows.push([...sequence,(n%8)*0.1,(n+slot)%3===0?1:0].join(','));
    }
    const csv = rows.join('\n')+'\n';
    if (slot === 3) {
        const directory = join(root,'holdout');
        mkdirSync(directory);
        writeFileSync(join(directory,'validation.csv'),csv);
        writeFileSync(join(directory,'manifest.json'),JSON.stringify({version:'synthetic-aki-v1',file:'validation.csv',
            sha256:createHash('sha256').update(csv).digest('hex'),featureSchemaId,features:[...columns,...schema.staticFeatures],
            label:'y',sequenceContract:{...schema,mappedChannels:modelInputConfig.channels}}));
        continue;
    }
    writeFileSync(path,csv);
    writeFileSync(path+'.schema.json',JSON.stringify(schema,null,2)+'\n');
    const site = join(root, 'center-'+slot);
    mkdirSync(site);
    linkSync(path, join(site, 'aki.csv'));
    linkSync(path+'.schema.json', join(site, 'aki.csv.schema.json'));
}
