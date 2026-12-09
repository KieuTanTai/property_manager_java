# Build from the repository root so Maven can resolve the reactor and shared module:
# docker build -f backend/Dockerfile --build-arg SERVICE=gateway .
FROM maven:3.9-eclipse-temurin-21-alpine AS build

ARG SERVICE=gateway
ARG PROCESS=api
WORKDIR /workspace/backend

COPY backend/pom.xml ./pom.xml
COPY backend/.mvn ./.mvn
COPY backend/shared/pom.xml ./shared/pom.xml
COPY backend/gateway/pom.xml ./gateway/pom.xml
COPY backend/identity/pom.xml ./identity/pom.xml
COPY backend/premise/pom.xml ./premise/pom.xml
COPY backend/contract/pom.xml ./contract/pom.xml
COPY backend/payment/pom.xml ./payment/pom.xml
COPY backend/ticketandnotification/pom.xml ./ticketandnotification/pom.xml
# Copy the reactor source trees needed by the selected service and shared library.
COPY backend/shared ./shared
COPY backend/${SERVICE} ./${SERVICE}
RUN mvn -B -pl "${SERVICE}" -am -DskipTests package \
    && mkdir -p /out \
    && if [ "${PROCESS}" = "worker" ]; then \
         test "${SERVICE}" = "ticketandnotification" \
         && cp "${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT-worker.jar" /out/app.jar; \
       else \
         cp "${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT.jar" /out/app.jar; \
       fi

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build --chown=spring:spring /out/app.jar /app/app.jar
USER spring:spring

# The AWS load balancer can terminate TLS; the container listens on HTTP.
EXPOSE 8080
ENV PORT=8080
ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT} --server.ssl.enabled=false"]
