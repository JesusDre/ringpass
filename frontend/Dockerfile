# ---------- build de React ----------
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# Ruta base de la app detrás del proxy (/ringpass/ o /ringpass-test/)
ARG VITE_BASE=/
RUN VITE_BASE=$VITE_BASE npm run build

# ---------- Nginx sirve la SPA y reenvía /api al backend ----------
FROM nginx:1.27-alpine
# Plantilla: al arrancar se genera /etc/nginx/conf.d/default.conf con el BACKEND_HOST del ambiente
COPY nginx.conf /etc/nginx/templates/default.conf.template
ENV BACKEND_HOST=backend
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=15s --timeout=3s --retries=3 CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
