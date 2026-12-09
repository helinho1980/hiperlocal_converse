# Hiperlocal

- android/ App Android (Kotlin + Nearby Connections). Offline BLE/Wi-Fi Direct.
- backend/ Servidor Node.js (WebSocket + salas efemeras + serve o front).
- web/ Front-end web (entrar, chat, reacoes, modo cinema).
- docs/ UX/UI.

## Testar a web no PC
cd backend
npm install
npm start
Abrir http://localhost:8080 em duas janelas (uma anonima) com o mesmo codigo.

## Testar o Android
cd android
.\gradlew.bat assembleDebug
APK em app\build\outputs\apk\debug\app-debug.apk. Testar em 2 celulares fisicos.