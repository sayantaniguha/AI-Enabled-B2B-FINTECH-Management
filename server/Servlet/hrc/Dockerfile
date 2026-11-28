# syntax=docker/dockerfile:1

# Stage 1: build hrc.war with Maven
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
COPY pom.xml .
COPY src ./src
# Tests run in CI; skipping them here also skips downloading test-only libraries
RUN mvn -B -ntp -Dmaven.test.skip=true package

# Stage 2: run it on Tomcat 10.1 at /hrc
FROM tomcat:10.1-jre21
COPY --from=build /app/target/hrc.war /usr/local/tomcat/webapps/hrc.war
EXPOSE 8080
