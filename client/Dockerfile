# Stage 1: build the static site. The APIs are reached through nginx on the same
# address (see nginx.conf), so the app calls relative paths /hrc and /ml.
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ARG VITE_API_URL=/hrc
ARG VITE_PREDICT_URL=/ml
ENV VITE_API_URL=$VITE_API_URL VITE_PREDICT_URL=$VITE_PREDICT_URL
RUN npm run build

# Stage 2: serve it with nginx
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
