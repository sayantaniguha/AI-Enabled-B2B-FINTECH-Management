# Servlet API for the live demo: no MySQL needed. On every start it loads the
# 48,839 invoices into an in-memory H2 database (MySQL mode), so visitors' edits
# are reset whenever the server restarts. Build context: repository root.

# Stage 1: turn the CSV into INSERT statements
FROM python:3.13-slim AS seed
WORKDIR /work
COPY ["ML Model/dataset.csv", "dataset.csv"]
COPY server/database/build_seed.py .
RUN python build_seed.py dataset.csv seed.sql

# Stage 2: build hrc.war and fetch the H2 driver
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY server/Servlet/hrc/pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY server/Servlet/hrc/src ./src
RUN mvn -B -ntp package -DskipTests \
 && mvn -B -ntp dependency:copy -Dartifact=com.h2database:h2:2.3.232 -DoutputDirectory=/app/h2

# Stage 3: Tomcat with the app, H2 and the data
FROM tomcat:10.1-jre21
COPY --from=build /app/target/hrc.war /usr/local/tomcat/webapps/hrc.war
COPY --from=build /app/h2/ /usr/local/tomcat/lib/
COPY server/database/schema.sql /data/schema.sql
COPY --from=seed /work/seed.sql /data/seed.sql
ENV DB_URL="jdbc:h2:mem:demo;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1" \
    DB_USER=sa \
    DB_DRIVER=org.h2.Driver \
    DB_INIT_SCRIPTS=/data/schema.sql,/data/seed.sql \
    CATALINA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
EXPOSE 8080
