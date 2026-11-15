# Altom - App de Mantenimiento y Servicios para Bicicletas 🚲⚡

<p align="center">
  <img src="app/src/main/res/drawable/png_altom.png" alt="Logo Proyecto Altom" width="180"/>
</p>

<p align="center">
  <b>Aplicación móvil nativa en Android con integración a servicios Cloud Firebase y simulación interactiva de pasarela de pago Webpay Plus (Transbank).</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green.svg" alt="Platform"/>
  <img src="https://img.shields.io/badge/Language-Java-orange.svg" alt="Language"/>
  <img src="https://img.shields.io/badge/Min%20SDK-27%20(Android%208.1)-blue.svg" alt="Min SDK"/>
  <img src="https://img.shields.io/badge/Target%20SDK-37-brightgreen.svg" alt="Target SDK"/>
  <img src="https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-yellow.svg" alt="Firebase"/>
  <img src="https://img.shields.io/badge/Institución-IPVG-red.svg" alt="IPVG"/>
</p>

---

## 📋 Descripción del Proyecto

**Altom** es una solución móvil diseñada para ciclistas y talleres de bicicletas que permite explorar catálogos de servicios técnicos (mantención general, purga de frenos, regulación de transmisión, suspensión), gestionar un carrito de compras interactivo, simular transacciones bancarias mediante una réplica de pasarela **Webpay Plus (Transbank) / Mercado Pago**, y realizar seguimiento de compras a través de historial en la nube.

Este proyecto fue desarrollado para la **3ra Evaluación (40%)** de la asignatura **Taller de Nuevas Tecnologías** en el **Instituto Profesional Virginio Gómez**.

---

## ✨ Características Principales

### 1. 🎬 Splash Screen Dinámico y Detección de Sesión
* Animación con video de fondo en bucle continuo (`fondo.mp4`).
* Comprobación automática del estado de autenticación mediante `FirebaseAuth`.
* Redirección inteligente: Si el usuario ya está autenticado ingresa directo al catálogo; de lo contrario, muestra el inicio de sesión.

### 2. 🔐 Autenticación Flexible (Google Sign-In & Modo Evaluación)
* **Google Sign-In:** Integración oficial con credenciales federadas de Google (`GoogleSignInClient` y `Play Services Auth`).
* **Modo Evaluación / Acceso Rápido:** Permite a docentes y evaluadores acceder directamente sin requerir registrar la huella SHA-1 de su máquina local en Firebase.

### 3. 🛠️ Catálogo de Servicios y Repuestos
* Carga asíncrona de datos desde la colección `servicios` en **Cloud Firestore**.
* **Mecanismo de Respaldo Local (Offline Fallback):** Si no hay conexión o no existe la colección en Firestore, la app carga automáticamente un catálogo preconfigurado de servicios (mantención, frenos hidráulicos, suspensión RockShox/Fox, centrado de ruedas).
* Badge visual con contador dinámico en tiempo real sincronizado con el carrito.

### 4. 🛒 Carrito de Compras Inteligente
* Gestión centralizada mediante patrón Singleton (`CarritoManager`).
* Controles para aumentar, disminuir cantidades y eliminar productos.
* Opción de **Vaciar Carrito** con soporte para acción **Deshacer (Undo)** mediante `Snackbar`.
* Pantalla de carro vacío con redirección inmediata al catálogo.

### 5. 💳 Pasarela de Pago Simulada (Webpay Plus / Transbank & Mercado Pago)
* Diálogo interactivo que replica la interfaz de cobro de **Webpay Plus (Transbank)**.
* Soporte para múltiples métodos:
  * **Débito Redcompra / CuentaRUT (BancoEstado)**
  * **Crédito / Visa (Santander)**
  * **Mercado Pago Chile**
* Animación de estados de autorización bancaria y generación de **Voucher oficial** con código de autorización y número de orden de compra único (`ALTOM-XXXXXX`).
* Simulación de flujo de rechazo de pago (fondos insuficientes o timeout) para pruebas de control de errores.
* Registro automático de la transacción completada en Firestore (colección `pedidos`).

### 6. 👤 Perfil de Usuario e Historial de Pedidos
* Datos del usuario sincronizados con Google (foto de perfil mediante `Glide`, nombre y correo).
* Historial de compras en tiempo real: Consulta los comprobantes de órdenes generadas tanto en la nube (Firestore) como en la sesión activa.
* Modal con información de canales y métodos de pago habilitados.
* Cierre seguro de sesión de Firebase y Google.

---

## 🏗️ Arquitectura y Estructura del Código

El proyecto está estructurado dentro del paquete `cl.ipvg.proyectoaltom`:

```
app/src/main/java/cl/ipvg/proyectoaltom/
│
├── splash.java             # Splash inicial con video y enrutamiento condicional
├── MainActivity.java       # Login con Google Sign-In y botón Modo Evaluación
├── CatalogoActivity.java   # Catálogo de servicios con conexión a Firestore y fallback
├── Producto.java           # Modelo de datos de servicios/repuestos
├── ProductoAdapter.java    # Adaptador para el RecyclerView del catálogo
├── Carrito.java            # Pantalla del carrito y modal de Webpay Plus
├── CarritoManager.java     # Singleton para el estado en memoria de la compra
└── PerfilActivity.java     # Perfil del usuario, logout y diálogo de pedidos
```

---

## 🛠️ Tecnologías y Librerías Utilizadas

| Componente | Tecnología / Versión |
|---|---|
| **Lenguaje** | Java 11 |
| **Plataforma** | Android (minSdk 27, targetSdk 37, compileSdk 37) |
| **Build System** | Gradle con Kotlin DSL (`build.gradle.kts`) |
| **Autenticación** | Firebase Authentication + Google Play Services Auth (`21.0.0`) |
| **Base de Datos Cloud** | Cloud Firestore (`firebase-bom:34.19.0`) |
| **Carga de Imágenes** | Bumptech Glide (`4.16.0`) |
| **UI Components** | AndroidX Material Design 3, ConstraintLayout, RecyclerView, CardView |

---

## 🔒 Seguridad y Configuración de Credenciales

> [!IMPORTANT]
> Siguiendo las buenas prácticas de seguridad de software y control de versiones, el archivo de configuración privada **`google-services.json`** y el archivo **`local.properties`** han sido excluidos del control de versiones mediante `.gitignore` para proteger las API Keys y credenciales del proyecto.

### ¿Cómo configurar Firebase para ejecutar el proyecto en tu entorno local?

1. Crea un proyecto en la [Consola de Firebase](https://console.firebase.google.com/).
2. Registra una aplicación Android con el Package Name:
   ```
   cl.ipvg.proyectoaltom
   ```
3. Descarga tu archivo **`google-services.json`** generado por Firebase.
4. Coloca el archivo en la carpeta `app/` de este proyecto:
   ```
   proyectoconsimulacioncompra/app/google-services.json
   ```
   *(Puedes tomar como referencia la plantilla [app/google-services.json.example](app/google-services.json.example)).*
5. Habilita en Firebase Console:
   * **Authentication:** Proveedor Google y Anónimo.
   * **Firestore Database:** En modo de prueba o con reglas de lectura/escritura autenticada.

---

## 🚀 Instalación y Ejecución en Android Studio

1. **Clonar el repositorio:**
   ```bash
   git clone https://github.com/HerediaIPVG/Altom.git
   ```
2. **Abrir en Android Studio:**
   * Abre Android Studio y selecciona **Open**.
   * Navega hasta la carpeta del proyecto clonado y acéptalo.
3. **Sincronizar Gradle:**
   * Espera a que Android Studio descargue las dependencias y sincronice el proyecto.
4. **Ejecutar:**
   * Conecta un dispositivo físico con Depuración USB habilitada o inicia un Emulador Android (API 27 o superior).
   * Haz clic en **Run 'app'**.
