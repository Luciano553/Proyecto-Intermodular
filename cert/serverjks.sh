keytool -genkeypair \
  -alias server \
  -keyalg RSA \
  -keysize 2048 \
  -validity 365 \
  -keystore server.jks \
  -storepass PiDrive \
  -keypass PiDrive \
  -dname "CN=172.29.225.198:8443, OU=Dev, O=Pi, L=Chiva, S=Valencia, C=ES"
