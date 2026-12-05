/* Tiny MQTT 3.1.1 over WebSocket client: connect, subscribe, publish QoS0, ping.
   Enough for a two-player room on a free public broker, about 3 KB instead of a 300 KB library. */
(function () {
  function encLen(n) {
    var b = [];
    do { var d = n % 128; n = Math.floor(n / 128); if (n > 0) d |= 0x80; b.push(d); } while (n > 0);
    return b;
  }
  function str(s) {
    var u = new TextEncoder().encode(s);
    return [u.length >> 8, u.length & 255].concat(Array.prototype.slice.call(u));
  }
  function MQ(url, clientId) {
    this.url = url; this.clientId = clientId; this.handlers = {}; this.ws = null; this.ok = false;
  }
  MQ.prototype.connect = function (onOpen, onErr) {
    var self = this;
    var ws = new WebSocket(this.url, 'mqtt');
    ws.binaryType = 'arraybuffer';
    this.ws = ws;
    var opened = false;
    ws.onopen = function () {
      var vh = [].concat(str('MQTT'), [4, 0x02, 0, 60]).concat(str(self.clientId));
      ws.send(new Uint8Array([0x10].concat(encLen(vh.length), vh)));
    };
    ws.onmessage = function (ev) { self._data(new Uint8Array(ev.data)); };
    ws.onerror = function () { if (!opened) onErr('socket'); };
    ws.onclose = function () { self.ok = false; if (self.onclose) self.onclose(); };
    this.onconnack = function () { opened = true; self.ok = true; onOpen(); };
  };
  MQ.prototype._data = function (buf) {
    var i = 0;
    while (i < buf.length) {
      var type = buf[i] >> 4, mul = 1, len = 0, j = i + 1, d;
      do { d = buf[j++]; len += (d & 127) * mul; mul *= 128; } while (d & 128);
      var p = buf.subarray(j, j + len);
      if (type === 2) { if (this.onconnack) this.onconnack(); }
      else if (type === 3) {
        var tl = (p[0] << 8) | p[1];
        var topic = new TextDecoder().decode(p.subarray(2, 2 + tl));
        var body = new TextDecoder().decode(p.subarray(2 + tl));
        var h = this.handlers[topic];
        if (h) h(body);
      }
      i = j + len;
    }
  };
  MQ.prototype.on = function (topic, fn) { this.handlers[topic] = fn; };
  MQ.prototype.sub = function (topic) {
    if (!this.ok) return;
    var vh = [0, 1].concat(str(topic), [0]);
    this.ws.send(new Uint8Array([0x82].concat(encLen(vh.length), vh)));
  };
  MQ.prototype.pub = function (topic, msg) {
    if (!this.ok) return;
    var t = Array.prototype.slice.call(new TextEncoder().encode(topic));
    var body = Array.prototype.slice.call(new TextEncoder().encode(msg));
    var vh = [t.length >> 8, t.length & 255].concat(t, body);
    this.ws.send(new Uint8Array([0x30].concat(encLen(vh.length), vh)));
  };
  MQ.prototype.ping = function () { if (this.ok) this.ws.send(new Uint8Array([0xC0, 0])); };
  MQ.prototype.close = function () { try { this.ws.send(new Uint8Array([0xE0, 0])); } catch (e) {} try { this.ws.close(); } catch (e) {} };
  window.MQ = MQ;
})();
