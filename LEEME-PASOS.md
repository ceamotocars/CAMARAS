# CEA Motocars Cámaras — Cómo armar tu APK

Esta es tu app para ver las cámaras sin Sulink. Sigue los pasos. No necesitas instalar nada en el PC.

## 1. Crear el repositorio en GitHub
1. Entra a https://github.com e inicia sesión con tu cuenta **ceamotocars**.
2. Arriba a la derecha, el botón **+** → **New repository**.
3. En "Repository name" escribe: **camaras**
4. Déjalo en **Public** (o Private, da igual).
5. NO marques nada más. Clic en **Create repository**.

## 2. Subir los archivos
1. En la página del repo nuevo, busca el enlace **"uploading an existing file"**
   (o el botón **Add file → Upload files**).
2. Abre la carpeta del proyecto en tu PC, **selecciona TODO lo de adentro**
   y arrástralo a la ventana de GitHub.
   - Importante: tiene que subir también la carpeta **.github** (es la que arma el APK).
3. Abajo, clic en el botón verde **Commit changes**.

## 3. Esperar a que se arme el APK (solo)
1. Arriba, entra a la pestaña **Actions**.
2. Verás un trabajo llamado **"Armar APK"** con un círculo amarillo (trabajando).
3. Espera unos 3–5 minutos hasta que salga un ✅ verde.

## 4. Descargar el APK al celular
1. Dentro de ese trabajo terminado (✅), baja hasta **Artifacts**.
2. Descarga **CEA-Motocars-Camaras-APK**. Viene en un .zip.
3. Descomprímelo: adentro está **app-debug.apk**.
4. Ábrelo en el celular para instalar. Si te avisa de "orígenes desconocidos",
   dale permiso (es normal, es tu propia app).

## 5. Usar la app
- Abre **CEA Motocars Cámaras**.
- Ya trae precargada la cámara de la Entrada.
- Botón rojo **+** (abajo) = agregar otra cámara.
- Mantén presionada una cámara = editarla o borrarla.
- Toca una cámara = verla en pantalla completa.

> Tiene que estar conectado al mismo WiFi del negocio (por ahora).
> Después le montamos lo de verlas desde afuera.

## ¿Algo falló?
Si en Actions sale un ✖ rojo, entra al trabajo, copia el error
y pásamelo. Lo arreglamos y subes el archivo corregido.
