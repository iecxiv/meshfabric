# Actualizaciones opcionales de la app (desde 1.5.2)

[English](../updates.md) | Español

Desde la versión 1.5.2, MeshFabric puede buscar versiones nuevas en GitHub y, si quieres, instalarlas. La función está **desactivada por defecto**. No se comprueba ni se descarga nada hasta que la actives o pulses el botón manual.

## Dónde está

Ajustes > **Actualizaciones desde GitHub**:

- Un interruptor de búsqueda automática (desactivado por defecto). Al activarlo se muestra una explicación que debes aceptar.
- **Buscar actualizaciones ahora**, una comprobación manual que no necesita el interruptor.
- Si hay una versión más reciente, se muestran su número y sus notas con **Descargar e instalar**.

## Cómo funciona

1. Con el interruptor activado, aproximadamente una vez al día al arrancar la app, MeshFabric pregunta a `api.github.com` por la última versión de `iecxiv/meshfabric`. Si hay una más reciente, muestra una notificación (si el permiso de notificaciones está concedido). Nunca descarga ni instala nada por sí sola.
2. Al pulsar **Descargar e instalar**, el APK se descarga únicamente desde `https://github.com/iecxiv/meshfabric/releases/download/`.
3. La descarga se compara con el SHA-256 publicado con la versión (`SHA256SUMS-<versión>.txt` o el resumen que informa GitHub). Si no coincide, el archivo se borra y no se instala nada.
4. El APK se entrega al instalador de paquetes de Android. Android siempre te pide confirmar y solo acepta la actualización si está firmada con la misma clave que la app instalada.

La primera vez, Android te pedirá permitir que MeshFabric **instale aplicaciones desconocidas**. Es el permiso del sistema `REQUEST_INSTALL_PACKAGES`.

## Privacidad

- No se envían datos de cuenta, servidor ni dispositivos de MeshFabric. Son peticiones HTTPS normales a GitHub, que puede ver tu dirección IP como en cualquier petición web.
- No hay seguimiento ni analíticas. Solo se guardan localmente la fecha de la última comprobación y la última versión notificada.

## F-Droid y otras tiendas

Esta función omite las comprobaciones de F-Droid y de otras tiendas. Si instalaste MeshFabric desde una tienda, se recomienda actualizar desde ella; el diálogo de consentimiento lo indica cuando detecta una instalación desde F-Droid. Deja el interruptor desactivado si prefieres las actualizaciones de la tienda.

## Límites

- Solo se consideran versiones estables que publiquen un APK; se ignoran borradores y preversiones.
- Una versión sin SHA-256 publicado no se puede instalar desde la app.
- Actualizar requiere conexión a GitHub y espacio libre suficiente para el APK.
- No se usa instalación silenciosa: confirmas cada actualización en el diálogo de Android.
- Si instalaste una compilación firmada con otra clave (por ejemplo, una versión de depuración desde Android Studio), Android rechazará la actualización; desinstálala antes o instala la versión publicada manualmente.
