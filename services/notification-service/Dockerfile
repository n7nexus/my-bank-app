FROM eclipse-temurin:25-jre

COPY ./build/libs/*-SNAPSHOT.jar /app/application.jar

CMD ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "/app/application.jar"]