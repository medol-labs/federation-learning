// Compose the same Operations manifests for the multi-namespace deployment package.
const base = 'operations/extensions/secure-aggregation/';
const aggregator = 'federation-learning-aggregation-runtime-engine';

export function platformPackage(bundle, config) {
    if (config.secureAggregation?.enabled !== true) return bundle;
    if (!config.images?.[aggregator] || !config.instances.some(i => i.service === aggregator && i.replicas === 1))
        throw Error('Secure aggregation requires one aggregation engine and an explicit image');
    const result = structuredClone(bundle);
    for (const file of ['aggregation.yaml','service.yaml','platform.yaml','finalized.yaml','cluster-trust.yaml']) {
        result.files['secure-'+file] = {source:base+'platform/'+file};
        const path = '../secure-'+file;
        if (file === 'finalized.yaml') result.component.resources.push(path);
        else result.component.patches.push({path});
    }
    return result;
}

export function participantPackage(bundle, options) {
    if (options.secureAggregation?.enabled !== true) return bundle;
    return {...bundle, patches:[...bundle.patches, {path:base+'participant/agent.yaml'}]};
}
