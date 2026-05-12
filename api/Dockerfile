FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Create log directory for ISUP SDK
RUN mkdir -p /app/logs/EHomeSDK

# Copy ISUP 5.0 native libraries (.so files)
COPY libs/*.so* /usr/lib/

# Copy HCAapSDKCom component directory (required by ISUP SDK)
COPY libs/HCAapSDKCom/ /usr/lib/HCAapSDKCom/

# Register native libraries
RUN ldconfig

COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-Djava.library.path=/usr/lib", "-jar", "app.jar"]

