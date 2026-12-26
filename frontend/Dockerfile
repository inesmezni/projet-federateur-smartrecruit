# Étape 1 : build React
FROM node:22-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# Même origine que le site : Nginx transmet /api au backend
ENV VITE_API_URL=/api
RUN npm run build

# Étape 2 : fichiers statiques servis par Nginx
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
