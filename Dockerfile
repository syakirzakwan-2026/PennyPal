# PennyPal cloud deployment (Render.com or any Docker host)
# The web UI runs on plain JDK; JavaFX desktop files are excluded from this build.
FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY src/ src/
# remove JavaFX-only classes (desktop app) - the web server does not use them
RUN rm -rf src/pennypal/ui src/pennypal/Main.java \
    && javac -d out $(find src -name "*.java")

# reference data (living costs, exchange rates) ships with the repo;
# runtime data files (users, expenses...) are created on first start
COPY data/ data/
RUN mkdir -p data

# HTML/CSS/JS frontend
COPY web/ web/

EXPOSE 8080
CMD ["java", "-cp", "out", "pennypal.MainWeb"]
