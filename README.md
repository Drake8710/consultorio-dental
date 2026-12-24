# consultorio-dental — sistema para consultorio dental

Aplicación web en español basada en el diseño compartido de Figma. El frontend React/Vite consume una API Java 17/Spring Boot y PostgreSQL. La base relacional se crea y versiona con Flyway; las operaciones de negocio con varias escrituras usan transacciones.

## Funciones disponibles

- Acceso con usuario y contraseña, sesiones con token y contraseñas BCrypt. El administrador puede crear, desactivar y reactivar cuentas, además de configurar permisos por rol y módulo.
- Pacientes: alta, edición, baja lógica, búsqueda y expediente con antecedentes médicos/odontológicos, notas clínicas, odontograma, diagnósticos/tratamientos disponibles por API y archivos privados (radiografías, fotos, consentimientos y PDF).
- Agenda: alta y cancelación de citas, consulta por rango de fechas y prevención de traslapes por profesional. Los recordatorios se registran en la base y el servicio los despacha cada cinco minutos cuando hay credenciales configuradas.
- Catálogo de servicios con código, categoría, costo, precio, duración y baja lógica.
- Presupuestos personalizados con varios servicios, descuento, vigencia y estado; se pueden imprimir desde el navegador y enviar por correo o WhatsApp cuando el proveedor esté configurado.

## Requisitos

Node.js 20+, Java 17, Maven y Docker con Docker Compose.

## Arranque local

Desde la raíz del proyecto, inicia PostgreSQL:

```sh
docker compose up -d
```

Configura la cuenta administradora inicial antes de arrancar el backend (cambia la contraseña por una propia de 12 caracteres o más):

```sh
export APP_ADMIN_USERNAME=admin
export APP_ADMIN_PASSWORD='cambia-esta-clave-por-una-segura'
export APP_ADMIN_NAME='Administración'
cd backend
mvn spring-boot:run
```

Flyway crea el esquema y el catálogo inicial al iniciar. Si omites las variables de administrador, el sistema no crea una cuenta predeterminada.

En otra terminal:

```sh
cd frontend
npm install
npm run dev
```

Abre `http://localhost:5173`. La API escucha en `http://localhost:8080/api`. Para otro host, define `VITE_API_URL` en `frontend/.env.local`, por ejemplo `VITE_API_URL=http://localhost:8080/api`.

Para producción, activa `SPRING_PROFILES_ACTIVE=prod` y proporciona `DATABASE_URL`, `DATABASE_USER`, `DB_PASSWORD` y `APP_ALLOWED_ORIGINS` con los orígenes exactos del frontend separados por comas. No uses las credenciales de desarrollo incluidas para Docker Compose.

## Análisis de seguridad

GitHub Actions ejecuta CodeQL con consultas `security-extended` para Java y JavaScript en cada push y pull request, además de un análisis semanal. Los resultados aparecen en la pestaña **Security / Code scanning** del repositorio. Dependabot revisa semanalmente dependencias Maven, npm, Docker Compose y GitHub Actions.

El inicio de sesión limita fallos a 10 por nombre de usuario y 50 por dirección de red en ventanas de 15 minutos. En despliegues detrás de un proxy, configura correctamente la infraestructura para conservar una dirección de cliente confiable; la API usa la dirección remota de la conexión y no confía por defecto en encabezados reenviados.

## Correo y WhatsApp

Correo de recordatorios y presupuestos: define `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH=true`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE=true` y `APP_REMINDER_MAIL_FROM`.

WhatsApp requiere una cuenta de WhatsApp Business Cloud API, token, identificador del número y plantillas aprobadas. Define `WHATSAPP_ACCESS_TOKEN`, `WHATSAPP_PHONE_NUMBER_ID`, `WHATSAPP_TEMPLATE_NAME`, `WHATSAPP_QUOTE_TEMPLATE` y, si corresponde, `WHATSAPP_TEMPLATE_LANGUAGE`. Las citas quedan pendientes mientras falten credenciales, y se intentan enviar cuando están disponibles.

## Archivos y datos

PostgreSQL almacena registros clínicos y metadatos; los archivos se guardan en `APP_FILES_DIR` (por defecto `backend/private-files`) fuera del directorio público. Configura respaldo de base de datos y de esa carpeta antes de usar información real. Puedes cambiar conexión con `DATABASE_URL`, `DATABASE_USER` y `DB_PASSWORD`.

## Alcance y estado de validación

El frontend ya se ejecuta en Vite y se ha validado con `npm run build`; el backend se compila con Java 17/Maven. La base de datos requiere Docker para comprobar el flujo completo desde login hasta persistencia; Docker no está disponible en el entorno actual, así que esa prueba de extremo a extremo queda pendiente. Correo y WhatsApp requieren credenciales externas. La exportación actual de presupuestos/expediente usa impresión del navegador; generación de PDF con formato dedicado, almacenamiento de archivos en objeto cifrado, auditoría clínica integral y despliegue endurecido requieren una fase adicional antes de producción con datos de pacientes.

## Cobertura del backend

JaCoCo genera el informe de cobertura al ejecutar `mvn verify` desde `backend`. El HTML queda en `backend/target/site/jacoco/index.html` y los datos XML en `backend/target/site/jacoco/jacoco.xml`.

## Pruebas del backend

Ejecuta `cd backend && mvn test`. La suite contiene pruebas unitarias JUnit/Mockito y pruebas HTTP del controlador de pacientes con MockMvc, incluyendo búsqueda, creación y validación de campos requeridos. Las pruebas no requieren Docker ni una base de datos externa.
