# Frontend de Predia: compila la interfaz y la sirve con Caddy, que además pone el certificado HTTPS y pasa /api al backend.
FROM node:22-alpine AS compilar
WORKDIR /web
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM caddy:2-alpine
COPY --from=compilar /web/dist /srv
COPY Caddyfile /etc/caddy/Caddyfile
