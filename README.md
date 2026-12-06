# ODOS Discipulado (Android)

App Android 100 % local (sin servidores ni internet) con las secciones:
Manual de Discipulado · MEP y Planeación · Anuario · Manual del Padre Espiritual ·
Papelería (formularios para escribir y exportar a PDF) · Donación.

Las lecciones son texto nativo (no PDF): se leen con la tipografía y el tamaño que elijas.

Requiere Android 10 o superior.

## Cómo obtener el APK (sin instalar nada en tu computadora)

1. Crea una cuenta en https://github.com (gratis) y entra.
2. Arriba a la derecha pulsa **+ → New repository**. Nómbralo `odos-discipulado`, déjalo **Private** y pulsa **Create repository**.
3. En la página del repositorio vacío pulsa **uploading an existing file**.
4. Descomprime el .zip del proyecto y **arrastra TODO el contenido de la carpeta** (incluida la carpeta oculta `.github`) a la página. Espera a que termine de subir y pulsa **Commit changes**.
   - Si GitHub no deja subir la carpeta `.github` arrastrando, usa en su lugar **Add file → Create new file**, escribe el nombre `.github/workflows/build.yml` y pega el contenido del archivo `build.yml` del paquete.
5. Entra a la pestaña **Actions**. Verás "Generar APK" ejecutándose (tarda 5–10 min). Si no arranca, ábrelo y pulsa **Run workflow**.
6. Cuando salga la palomita verde, abre esa ejecución y al final, en **Artifacts**, descarga **ODOS-Discipulado-APK** (es un .zip con `app-debug.apk`).
7. Pasa el `app-debug.apk` al teléfono, ábrelo y permite "instalar apps desconocidas" cuando lo pida.

## Códigos de activación
- Código maestro: `182806`.
- Los 100 códigos adicionales están en `CODIGOS_ACTIVACION_ODOS.txt` (archivo aparte, **no lo subas a GitHub**).
- En el proyecto solo se guardan versiones cifradas (hash) de los códigos.

## Notas
- El número de WhatsApp se abre con clave de México (+52): 937-169-4092.
- La activación se guarda por separado de los datos; restaurar un respaldo no la toca.
- Si desinstalas la app se borran sus datos y la activación; haz respaldo antes.
