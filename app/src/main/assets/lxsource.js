(function (W) {
  'use strict';
  if (W.__lxSourceRuntimeInstalled) return;
  W.__lxSourceRuntimeInstalled = true;

  var instances = W.__lxInstances || (W.__lxInstances = {});

  function utf8Encode(str) {
    if (typeof TextEncoder !== 'undefined') return new TextEncoder().encode(String(str));
    var s = unescape(encodeURIComponent(String(str)));
    var a = new Uint8Array(s.length);
    for (var i = 0; i < s.length; i++) a[i] = s.charCodeAt(i);
    return a;
  }

  function toUint8(data) {
    if (data == null) return new Uint8Array(0);
    if (data instanceof Uint8Array) return data;
    if (Object.prototype.toString.call(data) === '[object ArrayBuffer]') return new Uint8Array(data);
    if (Array.isArray(data)) return new Uint8Array(data);
    if (typeof data === 'string') return utf8Encode(data);
    if (data.words && typeof data.sigBytes === 'number') {
      var out = new Uint8Array(data.sigBytes);
      for (var i = 0; i < data.sigBytes; i++) {
        out[i] = (data.words[i >>> 2] >>> (24 - (i % 4) * 8)) & 0xff;
      }
      return out;
    }
    return utf8Encode(String(data));
  }

  function bytesToHex(bytes) {
    var h = '0123456789abcdef', out = '';
    for (var i = 0; i < bytes.length; i++) {
      var b = bytes[i];
      out += h[(b >>> 4) & 15] + h[b & 15];
    }
    return out;
  }

  function bytesToBase64(bytes) {
    var bin = '';
    for (var i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }

  function base64ToBytes(b64) {
    var bin = atob(String(b64 || ''));
    var out = new Uint8Array(bin.length);
    for (var i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  function toWordArray(v) {
    if (typeof v === 'string') return W.CryptoJS.enc.Utf8.parse(v);
    return W.CryptoJS.enc.Hex.parse(bytesToHex(toUint8(v)));
  }

  function aesEncrypt(data, algorithm, key, iv) {
    var algo = String(algorithm || 'aes-128-ecb').toLowerCase();
    var keyWA = toWordArray(key);
    var cfg = { padding: W.CryptoJS.pad.Pkcs7 };
    if (algo.indexOf('ecb') >= 0) cfg.mode = W.CryptoJS.mode.ECB;
    else {
      cfg.mode = W.CryptoJS.mode.CBC;
      cfg.iv = toWordArray(iv);
    }
    var msgWA = typeof data === 'string' ? W.CryptoJS.enc.Utf8.parse(data) : W.CryptoJS.enc.Hex.parse(bytesToHex(toUint8(data)));
    var enc = W.CryptoJS.AES.encrypt(msgWA, keyWA, cfg);
    var out = new Uint8Array(enc.ciphertext.sigBytes);
    var ws = enc.ciphertext.words;
    for (var i = 0; i < out.length; i++) out[i] = (ws[i >>> 2] >>> (24 - (i % 4) * 8)) & 0xff;
    return out;
  }

  function aesDecrypt(data, algorithm, key, iv) {
    var algo = String(algorithm || 'aes-128-ecb').toLowerCase();
    var keyWA = toWordArray(key);
    var cfg = { padding: W.CryptoJS.pad.Pkcs7 };
    if (algo.indexOf('ecb') >= 0) cfg.mode = W.CryptoJS.mode.ECB;
    else {
      cfg.mode = W.CryptoJS.mode.CBC;
      cfg.iv = toWordArray(iv);
    }
    var msgWA = typeof data === 'string' ? W.CryptoJS.enc.Base64.parse(data) : W.CryptoJS.lib.WordArray.create(toUint8(data));
    if (typeof data !== 'string') msgWA = W.CryptoJS.enc.Hex.parse(bytesToHex(toUint8(data)));
    var dec = W.CryptoJS.AES.decrypt({ ciphertext: msgWA }, keyWA, cfg);
    var out = new Uint8Array(dec.sigBytes);
    var ws = dec.words;
    for (var i = 0; i < out.length; i++) out[i] = (ws[i >>> 2] >>> (24 - (i % 4) * 8)) & 0xff;
    return out;
  }

  function lxRequest(state, url, opts, cb) {
    var t0 = Date.now();
    function pushLog(entry) {
      try {
        state.httpLog = state.httpLog || [];
        state.httpLog.push(entry);
        while (state.httpLog.length > 24) state.httpLog.shift();
      } catch (e) {}
    }
    var callback = (typeof opts === 'function') ? opts : (typeof cb === 'function' ? cb : null);
    var options = (opts && typeof opts === 'object') ? opts : {};
    if (typeof url !== 'string' || !url) {
      var e0 = new Error('invalid url');
      pushLog({ m: 'GET', u: String(url).slice(0, 100), err: 'invalid url' });
      if (callback) { try { callback(e0); } catch (e) {} return function () {}; }
      return Promise.reject(e0);
    }
    var timeout = Number(options.timeout) > 0 ? Number(options.timeout) : 20000;
    var method = String(options.method || 'GET').toUpperCase();
    var headers = {};
    var rawH = options.headers || {};
    for (var k in rawH) {
      if (Object.prototype.hasOwnProperty.call(rawH, k) && rawH[k] != null) headers[k] = String(rawH[k]);
    }
    var body = options.body != null ? options.body : null;
    if (body != null && typeof body !== 'string') body = JSON.stringify(body);
    var binary = options.binary === true || options.responseType === 'arraybuffer' || options.responseType === 'binary';

    var timer = null;
    var raced = new Promise(function (resolve, reject) {
      timer = setTimeout(function () { reject(new Error('lx request timeout')); }, timeout);
      var p;
      try {
        if (typeof W.__mfHttpRaw === 'function') {
          p = W.__mfHttpRaw(url, method, headers, body, null, binary);
        } else {
          p = W.fetch(url, { method: method, headers: headers, body: body }).then(function (r) {
            return r.text().then(function (t) { return { status: r.status, text: t, headers: {} }; });
          });
        }
      } catch (e) { p = Promise.reject(e); }
      p.then(function (v) { clearTimeout(timer); resolve(v); }, function (e) { clearTimeout(timer); reject(e); });
    }).then(function (r) {
      var isBinData = (typeof Uint8Array !== 'undefined' &&
        Object.prototype.toString.call(r.data) === '[object Uint8Array]');
      var bodyVal, byteLen;
      if (isBinData) {
        bodyVal = r.data;
        byteLen = (r.data.byteLength != null ? r.data.byteLength : r.data.length) || 0;
      } else {
        var txt = (r.text != null) ? String(r.text) : (typeof r.data === 'string' ? r.data : '');
        bodyVal = txt;
        byteLen = txt.length;
      }
      var sc = r.status != null ? r.status : 200;
      var resp = {
        statusCode: sc,
        statusMessage: '',
        headers: r.headers || {},
        body: bodyVal,
        bytes: byteLen
      };
      if (typeof bodyVal === 'string') resp.raw = bodyVal;
      var ct = '';
      try { ct = (r.headers && (r.headers['content-type'] || r.headers['Content-Type'])) || ''; } catch (e0) {}
      pushLog({ m: method, u: url.slice(0, 110), st: sc, ms: Date.now() - t0, blen: byteLen, ct: String(ct).slice(0, 40) });
      return resp;
    }).catch(function (err) {
      if (err && err.statusCode != null) {
        var sc2 = Number(err.statusCode) || 0;
        var txt2 = typeof err.body === 'string' ? err.body : '';
        var ct2 = '';
        try { ct2 = (err.headers && (err.headers['content-type'] || err.headers['Content-Type'])) || ''; } catch (e1) {}
        pushLog({ m: method, u: url.slice(0, 110), st: sc2, ms: Date.now() - t0, blen: txt2.length, ct: String(ct2).slice(0, 40) });
        return {
          statusCode: sc2,
          statusMessage: '',
          headers: err.headers || {},
          body: txt2,
          bytes: txt2.length,
          raw: txt2
        };
      }
      pushLog({ m: method, u: url.slice(0, 110), err: String((err && err.message) || err).slice(0, 90), ms: Date.now() - t0 });
      throw err;
    });

    if (callback) {
      raced.then(
        function (resp) { try { callback(null, resp, resp.body); } catch (e) {} },
        function (err) { try { callback(err); } catch (e) {} }
      );
      return function () {};
    }
    return raced;
  }

  function makeLx(state) {
    var EVENT_NAMES = { request: 'request', inited: 'inited' };
    return {
      EVENT_NAMES: EVENT_NAMES,
      version: '2.9.0',
      env: 'mobile',
      request: function (u, o, c) { return lxRequest(state, u, o, c); },
      on: function (event, handler) {
        if (typeof handler === 'function') state.handlers[String(event)] = handler;
      },
      send: function (event, data) {
        if (event === EVENT_NAMES.inited || event === 'inited') {
          state.inited = true;
          state.status = !data || data.status !== false;
          state.sources = (data && data.sources) ? data.sources : {};
        }
      },
      utils: {
        buffer: {
          from: function (buf, encoding) {
            if (buf instanceof Uint8Array) return buf;
            if (typeof buf === 'string' && String(encoding || '').toLowerCase() === 'base64') return base64ToBytes(buf);
            return toUint8(buf);
          },
          bufToString: function (buf, encoding) {
            var b = toUint8(buf);
            var enc = String(encoding || 'utf-8').toLowerCase();
            if (enc === 'hex') return bytesToHex(b);
            if (enc === 'base64') return bytesToBase64(b);
            if (typeof TextDecoder !== 'undefined') return new TextDecoder('utf-8').decode(b);
            var s = '';
            for (var i = 0; i < b.length; i++) s += String.fromCharCode(b[i]);
            return decodeURIComponent(escape(s));
          }
        },
        crypto: {
          md5: function (text) {
            if (typeof text === 'string') return W.CryptoJS.MD5(text).toString(W.CryptoJS.enc.Hex);
            var wa = W.CryptoJS.enc.Hex.parse(bytesToHex(toUint8(text)));
            return W.CryptoJS.MD5(wa).toString(W.CryptoJS.enc.Hex);
          },
          aesEncrypt: aesEncrypt,
          aesDecrypt: aesDecrypt
        }
      }
    };
  }

  function restoreLx(prev) {
    if (prev === undefined) { try { delete W.lx; } catch (e) { W.lx = undefined; } } else W.lx = prev;
  }

  function loadScript(id, code) {
    clearInstance(id);
    var state = { id: id, handlers: {}, sources: {}, inited: false, status: true };
    var lx = makeLx(state);
    var prev = W.lx;
    W.lx = lx;
    try {
      var fn = new Function('lx', 'module', 'exports', String(code));
      var mod = { exports: {} };
      fn(lx, mod, mod.exports);
    } finally {
      restoreLx(prev);
    }
    instances[id] = { state: state, lx: lx };
    return state;
  }

  function clearInstance(id) {
    try { delete instances[id]; } catch (e) { instances[id] = undefined; }
  }

  W.__lxClearOne = function (id) { clearInstance(id); return true; };
  W.__lxHttpLog = function (id) { return instances[id] ? (instances[id].state.httpLog || []) : []; };

  W.__lxClearAll = function () {
    for (var k in instances) {
      if (Object.prototype.hasOwnProperty.call(instances, k)) clearInstance(k);
    }
    return true;
  };

  W.__lxLoad = function (id, code) {
    return new Promise(function (resolve) {
      try {
        var state = loadScript(id, code);
        var waited = 0;
        var tick = function () {
          if (state.inited || waited >= 4000) {
            resolve({
              ok: state.handlers.request != null,
              inited: state.inited,
              status: state.status,
              sources: state.sources || {},
              actions: Object.keys(state.handlers)
            });
          } else {
            waited += 100;
            setTimeout(tick, 100);
          }
        };
        tick();
      } catch (e) {
        resolve({ ok: false, error: String((e && e.message) || e) });
      }
    });
  };

  function withLxContext(inst, payload) {
    var prev = W.lx;
    W.lx = inst.lx;
    var finish = function () { restoreLx(prev); };
    try {
      var res = inst.state.handlers.request.call(inst.lx, payload);
      if (res && typeof res.then === 'function') {
        return res.then(function (v) { finish(); return v; }, function (e) { finish(); throw e; });
      }
      finish();
      return Promise.resolve(res);
    } catch (e) {
      finish();
      return Promise.reject(e);
    }
  }

  W.__lxMusicUrl = function (id, platform, quality, musicInfo) {
    var inst = instances[id];
    if (!inst || typeof inst.state.handlers.request !== 'function') return Promise.resolve(null);
    var payload = {
      action: 'musicUrl',
      source: platform,
      info: {
        type: quality || '128k',
        musicInfo: musicInfo
      }
    };
    return withLxContext(inst, payload).then(function (res) {
      var url = '';
      if (typeof res === 'string') url = res;
      else if (res && typeof res.url === 'string') url = res.url;
      if (url && url.indexOf('http') === 0) return { url: url, platform: platform, quality: quality || '' };
      return null;
    }).catch(function (e) { return { error: String((e && e.message) || e).slice(0, 200) }; });
  };
})(window);