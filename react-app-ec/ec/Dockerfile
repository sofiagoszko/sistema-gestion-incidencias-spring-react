FROM node:26-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .

ARG VITE_API_URL

RUN test -n "$VITE_API_URL" || { echo "Falta --build-arg VITE_API_URL (ej: http://localhost:8080/api)" >&2; exit 1; } \
 && API_ORIGIN=$(node -e "console.log(new URL(process.env.VITE_API_URL).origin)") \
 && sed "s#__API_ORIGIN__#${API_ORIGIN}#g" nginx.conf > /tmp/default.conf

RUN npm run build

FROM nginxinc/nginx-unprivileged:1.30-alpine

COPY --from=build /tmp/default.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 4173

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -q --spider http://127.0.0.1:4173/ || exit 1
