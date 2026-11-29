Herramientas locales de Antony

Verificar el backend con JDK 27 y Python 3:
  ./tools/antony/Verify-Backend.ps1
Si Python no esta en PATH:
  ./tools/antony/Verify-Backend.ps1 -PythonExecutable RUTA_AL_PYTHON
El script resuelve el agente Mockito desde las dependencias de Maven y ejecuta
clean verify completo, seguido de las pruebas del receptor. Requiere acceso
a los repositorios de dependencias si aun no estan en la cache local.

Receptor de demostracion
Crear fuera del repositorio un JSON privado con demo_notification_token y un
token aleatorio propio. No versionar ese archivo ni los recibos generados.
  python tools/antony/receptor_notificaciones.py --config RUTA_PRIVADA --port 8091
Escucha solo en 127.0.0.1. GET /health verifica disponibilidad sin credenciales;
POST /alerts y GET /receipts requieren Authorization: Bearer TOKEN.
Los recibos se guardan junto al JSON privado, uno por alertId. No envia SMS.

Perfil demo del backend
Activar demo explicitamente junto al perfil de conexion apropiado, por ejemplo
SPRING_PROFILES_ACTIVE=dev,demo. Configurar DEMO_NOTIFICATIONS_URL y
DEMO_NOTIFICATIONS_TOKEN externamente. El token no se imprime ni se versiona.
El intervalo 0..80 C es ilustrativo, no un limite del fabricante.
Un backend sin demo no recibe implicitamente ese criterio.

Alcance actual de la demostracion
Las pruebas Java de dominio/configuracion validan lecturas normales y anomalas;
las pruebas Java del adaptador usan un servidor HTTP local real.
La prueba Python comprueba autenticacion, recibos idempotentes y cuerpo chunked.
El adaptador HTTP aun no esta conectado a un handler Spring de alertas persistidas.
Los endpoints de sensores y la cadena automatica dependen de los contratos
indicados en docs/antony-integration.txt. No se anuncia una demo integrada ni
reintentos durables antes de resolver esas dependencias.
