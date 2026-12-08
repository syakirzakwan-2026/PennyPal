# PennyPal cloud deployment (Render.com or any Docker host)
FROM eclipse-temurin:21-jdk

WORKDIR /app

# JavaFX is only needed for the desktop app; the web UI runs on plain JDK
COPY src/ src/
RUN javac -d out $(find src -name "*.java")

# reference data (living costs, exchange rates) ships with the repo;
# runtime data files (users, expenses...) are created on first start
COPY data/ data/
RUN mkdir -p data

EXPOSE 8080
CMD ["java", "-cp", "out", "pennypal.MainWeb"]
