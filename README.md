Github repository link..
https://github.com/Slim-source/SPC2401--GradeMasters




phase 1
# Build
javac -d bin src/*.java
# Start registry + server
java -cp bin Server
# Lecturer
java -cp bin LecturerClient localhost
# Student
java -cp bin StudentClient localhostE.md


phase 2
mkdir -p src evidence bin
# copy the 7 .java files into src/

javac -d bin src/*.java

# Terminal 1 – server (optional custom port)
java -cp bin Server 1099

# Terminal 2 – student
java -cp bin StudentClient localhost 1099 KYU001

# Terminal 3 – lecturer (triggers all methods)
java -cp bin LecturerClient localhost 1099
