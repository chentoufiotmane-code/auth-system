# Build stage
FROM node:20-alpine AS build

WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration=docker

# Runtime stage
FROM nginx:1.27-alpine

# The official nginx image renders /etc/nginx/templates/*.template with
# environment variables at startup, so BACKEND_HOST can point to the backend
# of this composition (backend-initiale or backend-amenage).
ENV BACKEND_HOST=backend-initiale

RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/auth-frontend/browser /usr/share/nginx/html

EXPOSE 80
