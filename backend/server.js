// Servidor de salas efemeras: serve o front (web/) e faz a ponte WebSocket.
// Nada e gravado em disco. Mensagens existem so na memoria.
const http = require('http');
const fs = require('fs');
const path = require('path');
const { WebSocketServer, WebSocket } = require('ws');

const PORT = process.env.PORT || 8080;
const WEB_DIR = path.resolve(__dirname, '..', 'web');
const MAX_PESSOAS = 200;
const MAX_TEXTO = 280;
const TTL_VAZIA_MS = 2 * 60 * 60 * 1000;
const REACOES = new Set(['👏', '😂', '😮', '🔥', '🎉']);
const TIPOS = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.png': 'image/png',
  '.webp': 'image/webp',
  '.jpg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.apk': 'application/vnd.android.package-archive'
};

// Rotas amigaveis: / = landing Versatoria, /converse = sala de conversa.
const ROTAS = { '/': '/index.html', '/converse': '/converse.html' };

const salas = new Map();

const server = http.createServer((req, res) => {
  const url = req.url.split('?')[0];

  if (url === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    return res.end(JSON.stringify({ ok: true, salas: salas.size }));
  }

  const rota = ROTAS[url] || decodeURIComponent(url);
  const arquivo = path.resolve(WEB_DIR, '.' + rota);
  if (!arquivo.startsWith(WEB_DIR)) { res.writeHead(403); return res.end(); }

  fs.readFile(arquivo, (err, dados) => {
    if (err) {
      // APK ainda nao publicado: volta para a secao de download da landing.
      if (url === '/app/versatoria.apk') {
        res.writeHead(302, { Location: '/#app' });
        return res.end();
      }
      res.writeHead(404, { 'Content-Type': 'text/html; charset=utf-8' });
      return res.end('<!DOCTYPE html><html lang="pt-BR"><meta charset="utf-8"><title>Versatoria</title><body style="background:#f7f1dd;color:#123b36;font-family:system-ui;text-align:center;padding:64px 20px"><h1>Versatoria</h1><p>Essa pagina nao existe (ainda).</p><p><a style="color:#075e54" href="/">Voltar para o inicio</a> · <a style="color:#075e54" href="/converse">Entrar numa sala</a></p></body></html>');
    }
    const tipo = TIPOS[path.extname(arquivo)] || 'application/octet-stream';
    const cabecalhos = { 'Content-Type': tipo, 'X-Content-Type-Options': 'nosniff' };
    if (arquivo.endsWith('.apk')) cabecalhos['Content-Disposition'] = 'attachment; filename="versatoria.apk"';
    res.writeHead(200, cabecalhos);
    res.end(dados);
  });
});

const wss = new WebSocketServer({ server });

function enviar(ws, obj) {
  if (ws.readyState === WebSocket.OPEN) ws.send(JSON.stringify(obj));
}

function transmitir(sala, obj) {
  for (const c of sala.clientes) enviar(c, obj);
}

function atualizarContagem(sala) {
  transmitir(sala, { type: 'presence', count: sala.clientes.size });
}

function sair(ws) {
  const sala = ws.sala;
  if (!sala) return;
  sala.clientes.delete(ws);
  ws.sala = null;
  if (sala.clientes.size === 0) sala.vaziaDesde = Date.now();
  else atualizarContagem(sala);
}

function entrar(ws, { codigo, nick }) {
  const cod = String(codigo || '').toUpperCase().trim();
  const apelido = String(nick || '').trim().slice(0, 20);

  if (!/^[A-Z0-9-]{3,24}$/.test(cod))
    return enviar(ws, { type: 'error', message: 'Codigo de sala invalido.' });
  if (apelido.length < 2)
    return enviar(ws, { type: 'error', message: 'Apelido muito curto.' });

  sair(ws);

  let sala = salas.get(cod);
  if (!sala) {
    sala = { clientes: new Set(), vaziaDesde: null };
    salas.set(cod, sala);
  }
  if (sala.clientes.size >= MAX_PESSOAS)
    return enviar(ws, { type: 'error', message: 'Sala lotada.' });

  sala.clientes.add(ws);
  sala.vaziaDesde = null;
  ws.sala = sala;
  ws.nick = apelido;

  enviar(ws, { type: 'joined', room: cod, nick: apelido, count: sala.clientes.size });
  atualizarContagem(sala);
}

wss.on('connection', (ws) => {
  ws.sala = null;
  ws.nick = null;
  ws.vivo = true;
  ws.on('pong', () => { ws.vivo = true; });

  ws.on('message', (bruto) => {
    let msg;
    try { msg = JSON.parse(bruto); } catch { return; }

    if (msg.type === 'join') return entrar(ws, msg);
    if (!ws.sala) return;

    if (msg.type === 'msg') {
      const texto = String(msg.text || '').trim().slice(0, MAX_TEXTO);
      if (texto) transmitir(ws.sala, { type: 'msg', from: ws.nick, text: texto, ts: Date.now() });
    }

    if (msg.type === 'reaction' && REACOES.has(msg.emoji)) {
      transmitir(ws.sala, { type: 'reaction', emoji: msg.emoji });
    }
  });

  ws.on('close', () => sair(ws));
});

setInterval(() => {
  for (const ws of wss.clients) {
    if (!ws.vivo) { ws.terminate(); continue; }
    ws.vivo = false;
    ws.ping();
  }
}, 30 * 1000).unref();

setInterval(() => {
  const agora = Date.now();
  for (const [codigo, sala] of salas) {
    if (sala.clientes.size === 0 && sala.vaziaDesde && agora - sala.vaziaDesde > TTL_VAZIA_MS) {
      salas.delete(codigo);
    }
  }
}, 60 * 1000).unref();

server.listen(PORT, () => {
  console.log(`Hiperlocal rodando em http://localhost:${PORT}`);
});