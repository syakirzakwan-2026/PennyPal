#!/bin/zsh
# Build and run PennyPal.
# Requires: JDK 21 at ~/Tools (or JAVA_HOME set) and the JavaFX SDK.
export JAVA_HOME="$HOME/Tools/jdk-21.0.13.1+2/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
JAVAFX="$HOME/Tools/javafx-sdk-21.0.5/lib"

rm -rf out
mkdir -p out
javac --module-path "$JAVAFX" --add-modules javafx.controls -d out $(find src -name "*.java") || exit 1

if [ "$1" = "web" ]; then
  echo "Starting PennyPal web UI at http://localhost:8080 ..."
  java -cp out pennypal.MainWeb
else
  java --module-path "$JAVAFX" --add-modules javafx.controls -cp out pennypal.Main
fi
