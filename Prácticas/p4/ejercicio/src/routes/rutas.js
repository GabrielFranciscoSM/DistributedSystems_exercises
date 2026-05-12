import { dirname, join } from 'node:path';
import { readFile } from 'node:fs';
import { fileURLToPath } from 'node:url';

const ROUTES_DIR = dirname(fileURLToPath(import.meta.url));
const PUBLIC_DIR = join(ROUTES_DIR, '../../public');

export function manejarRutas(req, res) {
  let { url } = req;
  if (url === '/' || url === '/usuario.html') {
    url = '/usuario.html';
  } else if (url === '/sensores.html') {
    // ok
  } else if (url === '/favicon.ico') {
    res.writeHead(404); res.end(); return;
  }
  const filename = join(PUBLIC_DIR, url);
  readFile(filename, (err, data) => {
    if (!err) {
      // infer content type from extension
      const ext = url.split('.').pop().toLowerCase();
      const mimeMap = {
        html: 'text/html; charset=utf-8',
        css: 'text/css; charset=utf-8',
        js: 'application/javascript; charset=utf-8',
        png: 'image/png',
        jpg: 'image/jpeg',
        jpeg: 'image/jpeg',
        gif: 'image/gif',
        svg: 'image/svg+xml',
        json: 'application/json; charset=utf-8',
        ico: 'image/x-icon'
      };
      const contentType = mimeMap[ext] || 'application/octet-stream';
      res.writeHead(200, { 'Content-Type': contentType });
      res.write(data);
    } else {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.write('No encontrado: ' + url);
    }
    res.end();
  });
}
