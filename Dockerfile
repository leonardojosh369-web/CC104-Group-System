# ---- build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests package

# ---- run stage ----
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/roomsync-web-1.0.0.jar /app/roomsync-web-1.0.0.jar
# Data file lives on /data - attach a persistent disk/volume here or records are lost on redeploy
ENV JAVA_OPTS="-Droomsync.data-file=/data/roomsync-data.json -Djava.awt.headless=true"
VOLUME /data
EXPOSE 8080
CMD ["sh","-c","mkdir -p /data && exec java $JAVA_OPTS -jar /app/roomsync-web-1.0.0.jar"]
