# Stage 1: build hrc.war with Maven (tests run in CI, so they're skipped here)
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp package -DskipTests

# Stage 2: run it on Tomcat 10.1 at /hrc
FROM tomcat:10.1-jre21
COPY --from=build /app/target/hrc.war /usr/local/tomcat/webapps/hrc.war
EXPOSE 8080
