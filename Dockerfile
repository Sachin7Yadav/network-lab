FROM eclipse-temurin:21-jdk
WORKDIR /lab
COPY Broker.java Producer.java ./
RUN javac -d out Broker.java Producer.java
CMD ["java", "-cp", "out", "Broker"]
