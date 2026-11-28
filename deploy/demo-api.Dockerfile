# syntax=docker/dockerfile:1
# Servlet API for the live demo: no MySQL needed. On every start it loads the
# 48,839 invoices into an in-memory H2 database (MySQL mode), so visitors' edits
# are reset whenever the server restarts. Build context: repository root.

# Stage 1: turn the CSV into INSERT statements
FROM python:3.13-slim AS seed
WORKDIR /work
COPY ["ML Model/dataset.csv", "dataset.csv"]
COPY server/database/build_seed.py .
RUN python build_seed.py dataset.csv seed.sql

# Stage 2: build hrc.war
FROM maven:3.9.9-eclipse-temurin-21 AS build
# Maven Central rate-limits shared build servers (HTTP 429), so download from
# Google's public mirror of it instead.
COPY <<'EOF' /root/.m2/settings.xml
<settings>
  <mirrors>
    <mirror>
      <id>google-maven-central</id>
      <url>https://maven-central.storage-download.googleapis.com/maven2/</url>
      <mirrorOf>central</mirrorOf>
    </mirror>
  </mirrors>
</settings>
EOF
WORKDIR /app
COPY server/Servlet/hrc/pom.xml .
COPY server/Servlet/hrc/src ./src
# Tests run in CI; skipping them here also skips downloading test-only libraries
RUN mvn -B -ntp -Dmaven.test.skip=true package

# Stage 3: Tomcat with the app, the H2 driver and the data
FROM tomcat:10.1-jre21
COPY --from=build /app/target/hrc.war /usr/local/tomcat/webapps/hrc.war
ADD --checksum=sha256:8dae62d22db8982c3dcb3826edb9c727c5d302063a67eef7d63d82de401f07d3 \
    https://maven-central.storage-download.googleapis.com/maven2/com/h2database/h2/2.3.232/h2-2.3.232.jar \
    /usr/local/tomcat/lib/h2-2.3.232.jar
COPY server/database/schema.sql /data/schema.sql
COPY --from=seed /work/seed.sql /data/seed.sql
ENV DB_URL="jdbc:h2:mem:demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1" \
    DB_USER=sa \
    DB_DRIVER=org.h2.Driver \
    DB_INIT_SCRIPTS=/data/schema.sql,/data/seed.sql \
    CATALINA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
EXPOSE 8080
