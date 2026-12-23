// Only the isolated JavaScript process has access to these calls. Kotlin validates every request.
(() => {
  'use strict';
  const stringify = JSON.stringify.bind(JSON);
  const parse = JSON.parse.bind(JSON);
  const freeze = Object.freeze;
  const resolve = Promise.resolve.bind(Promise);
  const queue = [];
  const callbacks = new Map();
  const names = freeze({inited:'inited', request:'request', updateAlert:'updateAlert'});
  let handler, sources, result, failure, attempts = 0;

  Object.defineProperty(globalThis, '__toki', { value: freeze({
    setup(encoded) {
      const currentScriptInfo = freeze(parse(encoded));
      Object.defineProperty(globalThis, 'lx', { value: freeze({
        currentScriptInfo, version:'2.0.0', env:'mobile', EVENT_NAMES:names,
        on(name, callback) {
          if (name !== names.request || typeof callback !== 'function') throw Error('unsupported event');
          handler = callback;
        },
        send(name, payload) {
          if (name === names.inited) sources = payload && payload.sources;
          else if (name !== names.updateAlert) throw Error('unsupported event');
        },
        request(url, options, callback) {
          if (typeof options === 'function') { callback = options; options = {}; }
          if (typeof callback !== 'function') throw Error('missing callback');
          if (++attempts > 5) throw Error('request limit');
          callbacks.set(attempts, callback);
          queue.push({id:attempts, url, options:options || {}});
        },
      })});
    },
    begin(encoded) {
      try {
        if (!handler) throw Error('missing request handler');
        resolve(handler(parse(encoded))).then(
          value => { if (typeof value === 'string') result = value; else failure = true; },
          () => { failure = true; }
        );
      } catch (_) { failure = true; }
    },
    poll() {
      const supported = {};
      for (const key of ['wy','tx']) {
        const source = sources && sources[key];
        if (handler && source && source.type === 'music' && Array.isArray(source.actions) &&
            source.actions.includes('musicUrl') && Array.isArray(source.qualitys)) {
          const qualities = source.qualitys.filter(q => ['128k','320k','flac','flac24bit'].includes(q));
          if (qualities.length) supported[key] = [...new Set(qualities)];
        }
      }
      return stringify({requests:queue.splice(0), supported, initialized:!!sources, result, failure});
    },
    reply(id, encoded) {
      const callback = callbacks.get(id);
      if (!callback) return;
      callbacks.delete(id);
      const response = parse(encoded);
      try {
        if (response) callback(null, response, response.body);
        else callback(Error('network request unavailable'), null, null);
      } catch (_) { failure = true; }
    }
  })});
})();
