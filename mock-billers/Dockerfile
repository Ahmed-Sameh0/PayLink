# Mock billers: plain JDK, no dependencies. Built with javac, run on a small JRE.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY src ./src
RUN mkdir /out && javac -d /out src/mock/*.java

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /out ./
EXPOSE 9001 9002 9003
ENTRYPOINT ["java", "-cp", "/app", "mock.MockBillers"]
