# MySQL with the invoice table created and the dataset loaded on first start.
# Build context is the repository root (see compose.yaml).

# Stage 1: turn the CSV into INSERT statements
FROM python:3.13-slim AS seed
WORKDIR /work
COPY ["ML Model/dataset.csv", "dataset.csv"]
COPY server/database/build_seed.py .
RUN python build_seed.py dataset.csv seed.sql

# Stage 2: MySQL runs everything in /docker-entrypoint-initdb.d once, on an empty data volume
FROM mysql:8.4
COPY server/database/schema.sql /docker-entrypoint-initdb.d/01-schema.sql
COPY --from=seed /work/seed.sql /docker-entrypoint-initdb.d/02-seed.sql
