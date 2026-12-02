// Synthetic plumbing fixtures, not a clinical cohort or a model-quality benchmark.
import {mkdirSync, writeFileSync} from 'node:fs';
import {resolve, join} from 'node:path';

if (!process.argv[2]) throw new Error('Provide a new fixture directory');
const root = resolve(process.argv[2]);
mkdirSync(root); // never overwrite existing participant data
const trajectory = ['scr', 'scr_to_index_h', 'scr_interval_h', 'scr_delta_from_latest'];
const columns = Array.from({length:6}, (_, i) => trajectory.map(k => k + '_' + i)).flat();
const schema = {modelPlugin:'PYTORCH_AKI_LSTM', staticFeatures:['synthetic_baseline'],
    stats:[[0,0,0,0],[1,1,1,1],[0],[1]]};
for (const [slot, count] of [[1,24],[2,40]]) {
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
    writeFileSync(path,rows.join('\n')+'\n');
    writeFileSync(path+'.schema.json',JSON.stringify(schema,null,2)+'\n');
}
