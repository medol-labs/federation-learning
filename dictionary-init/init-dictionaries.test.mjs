import assert from 'node:assert/strict';
import {execFile} from 'node:child_process';
import {mkdtemp, rm, writeFile} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import test from 'node:test';
import {fileURLToPath} from 'node:url';
import {promisify} from 'node:util';

test('fixture values use the existing dictionary ID rather than the fixture ID', async t => {
    const existingId = '00000000-0000-4000-8000-000000000011';
    const fixtureId = '00000000-0000-4000-8000-000000000022';
    const dir = await mkdtemp(join(tmpdir(), 'dictionary-fixture-'));
    t.after(() => rm(dir, {recursive: true, force: true}));
    const data = join(dir, 'fixture.json');
    await writeFile(data, JSON.stringify({dictionaries: [{
        dictionaryCode: 'EXAMPLE', dictionaryId: fixtureId, values: [{valueCode: 'NEW'}]
    }]}));
    const fetchStub = `globalThis.fetch = async (url, options) => {
        const path = new URL(url).pathname;
        if (options.method === 'POST') {
            console.log('TEST_WRITE ' + JSON.stringify({path, body: JSON.parse(options.body)}));
            return Response.json({});
        }
        return Response.json({content: path === '/dictionary/dictionarycatalog'
            ? [{dictionaryCode: 'EXAMPLE', dictionaryId: '${existingId}'}] : []});
    };`;
    const script = fileURLToPath(new URL('./init-dictionaries.mjs', import.meta.url));
    const {stdout} = await promisify(execFile)(process.execPath, [
        '--import', `data:text/javascript,${encodeURIComponent(fetchStub)}`,
        script, '--base-url', 'http://test.invalid',
        '--data', data, '--insert-only', '--strict'
    ], {cwd: dir});
    const writes = stdout.split('\n').filter(line => line.startsWith('TEST_WRITE '))
        .map(line => JSON.parse(line.slice('TEST_WRITE '.length)));
    assert.deepEqual(writes.map(item => item.path), ['/dictionaryvalue/adddictionaryvalue']);
    assert.equal(writes[0].body.dictionaryId, existingId);
});
