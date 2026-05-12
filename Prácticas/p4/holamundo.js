import http from 'node:http';

http.createServer((req, res) => {
    console.log(req.headers);
    res.writeHead(200, { 'Content-Type': 'text/plain' });
    res.end('Hola Mundo');
    res.end();
}).listen(8080);

console.log('Servidor escuchando en el puerto 8080');