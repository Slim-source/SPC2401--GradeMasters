# Build
javac -d bin src/*.java
# Start registry + server
java -cp bin Server
# Lecturer
java -cp bin LecturerClient localhost
# Student
java -cp bin StudentClient localhostE.md