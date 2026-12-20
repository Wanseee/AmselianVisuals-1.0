// AMSELIAN Globals: маленький сервер «кто сейчас пользуется AMSELIAN VISUALS».
// Хранит только ники и время последнего сигнала (в памяти, без базы). Запуск: node server.js
// Нужен Node.js 18+. Подходит для Render, Railway, любого VPS или своего ПК.
const http = require('http');
const users = new Map();           // ник в нижнем регистре -> {name, t}
const TTL = 120000;                // пользователь пропадает через 2 минуты без сигнала
const MAX = 5000;
const send = (res, code, obj) => { res.writeHead(code, { 'Content-Type': 'application/json' }); res.end(JSON.stringify(obj)); };
const clean = () => { const now = Date.now(); for (const [k, v] of users) if (now - v.t > TTL) users.delete(k); };

http.createServer((req, res) => {
  if (req.method === 'POST' && req.url === '/ping') {
    let body = '';
    req.on('data', c => { body += c; if (body.length > 1024) req.destroy(); });
    req.on('end', () => {
      try {
        const name = JSON.parse(body).name;
        if (typeof name !== 'string' || !/^\w{3,16}$/.test(name)) return send(res, 400, { error: 'bad name' });
        if (users.size >= MAX) clean();
        if (users.size >= MAX) return send(res, 503, { error: 'full' });
        users.set(name.toLowerCase(), { name, t: Date.now() });
        send(res, 200, { ok: true });
      } catch { send(res, 400, { error: 'bad json' }); }
    });
    return;
  }
  if (req.method === 'GET' && req.url === '/online') { clean(); return send(res, 200, { users: [...users.keys()] }); }
  clean();
  send(res, 200, { service: 'AMSELIAN Globals', online: users.size });
}).listen(process.env.PORT || 3000, () => console.log('AMSELIAN Globals запущен'));
