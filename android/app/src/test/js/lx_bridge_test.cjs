// Synthetic fixtures only; does not import or execute third-party scripts or make network requests.
'use strict';
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { createContext, runInContext } = require('node:vm');
const assert = require('node:assert/strict');

const bridge = readFileSync(join(__dirname, '../../main/assets/toki_lx_bridge.js'), 'utf8');
const instance = () => {
  const vm = createContext(Object.create(null), { microtaskMode: 'afterEvaluate' });
  const exec = source => runInContext(source, vm, { timeout: 2000 });
  exec(bridge);
  exec('__toki.setup(\'{"name":"Synthetic source"}\')');
  return { exec, poll: () => JSON.parse(exec('__toki.poll()')) };
};

let { exec, poll } = instance();
exec(`
  lx.on(lx.EVENT_NAMES.request, ({source,action,info}) => new Promise((resolve,reject) => {
    if (source !== 'wy' || action !== 'musicUrl' || info.musicInfo.songmid !== '123') return reject();
    lx.request('https://api.example.com/resolve', {method:'POST', body:{id:info.musicInfo.songmid}},
      (error, response, body) => error ? reject(error) : resolve(response.statusCode === 200 && body.audio));
  }));
  lx.send(lx.EVENT_NAMES.inited, {sources:{
    wy:{name:'NetEase', type:'music', actions:['musicUrl'], qualitys:['128k','128k','unknown']},
    tx:{name:'QQ', type:'music', actions:['lyrics'], qualitys:['128k']},
    kg:{name:'Other', type:'music', actions:['musicUrl'], qualitys:['128k']}
  }});
`);
assert.deepEqual(poll().supported, {wy:['128k']});
exec('__toki.begin(\'{"source":"wy","action":"musicUrl","info":{"type":"128k","musicInfo":{"songmid":"123"}}}\')');
assert.deepEqual(poll().requests, [{id:1,url:'https://api.example.com/resolve',options:{method:'POST',body:{id:'123'}}}]);
exec('__toki.reply(1, \'{"statusCode":200,"body":{"audio":"https://cdn.example.com/test.mp3"}}\')');
assert.equal(poll().result, 'https://cdn.example.com/test.mp3');
assert.deepEqual(poll().requests, []);
assert.equal(exec('typeof process'), 'undefined');
assert.equal(exec('typeof require'), 'undefined');

({ exec, poll } = instance());
exec(`lx.on(lx.EVENT_NAMES.request, () => { for (let i = 0; i < 8; i++) lx.request('https://example.com', {}, () => {}); });`);
exec("__toki.begin('{}')");
assert.equal(poll().failure, true);

({ exec, poll } = instance());
exec(`lx.on(lx.EVENT_NAMES.request, () => 'https://cdn.example.com/test.flac');`);
exec("__toki.begin('{}')");
assert.equal(poll().result, 'https://cdn.example.com/test.flac');

console.log('LX bridge: passed synthetic capabilities, asynchronous HTTP callback, limits, direct response');
