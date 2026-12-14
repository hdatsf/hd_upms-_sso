'use strict';

// Node.js 22+ 移除了 `process.binding('http_parser')`，spdy@4 依赖的 http-deceiver
// 在模块加载阶段即抛错。Umi 的 bundler-utils 在构建时也会 import spdy（只为 HTTPS dev server），
// 导致 Node 26 上无法启动 `max build`/`max dev`。
//
// 本项目 dev server 使用 HTTP/1.1，不需要 HTTP/2，因此用 http/https 原生实现替代 spdy。
// 若将来需要 HTTP/2 dev server，请换用支持新 Node 的 Umi 版本并移除该 shim。
const http = require('http');
const https = require('https');

function createServer(options, listener) {
  if (options && (options.key || options.cert)) {
    return https.createServer(options, listener);
  }
  return http.createServer(listener);
}

module.exports = { createServer };
module.exports.createServer = createServer;
