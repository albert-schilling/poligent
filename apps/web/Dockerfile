# Web image. Build from the repo root:
#   docker build -f apps/web/Dockerfile .

# Stage 1: build the static files with Vite.
FROM node:26-slim AS build
WORKDIR /src

# Workspace manifests first, so the install layer stays cached.
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
# Node 25+ has no corepack: install the pnpm version package.json pins.
RUN npm install -g "$(node -p 'require("./package.json").packageManager')"
COPY apps/web/package.json apps/web/
# Scripts are off: the only root one installs git hooks.
RUN pnpm install --frozen-lockfile --ignore-scripts

COPY tsconfig.base.json ./
COPY apps/web/ apps/web/
RUN pnpm --filter @poligent/web exec vite build

# Stage 2: serve them with nginx, which also forwards backend calls.
FROM nginx:stable-alpine
COPY apps/web/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /src/apps/web/dist /usr/share/nginx/html
EXPOSE 80
