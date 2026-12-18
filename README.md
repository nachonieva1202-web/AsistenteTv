# Asistente TV

Controlá tu tele Android con la voz desde el celular. Mantenés apretado el micrófono, hablás natural
y las órdenes se van ejecutando **mientras hablás**, sin esperar a que termines la frase.

Son dos apps:

| App | Dónde va | Qué hace |
|---|---|---|
| **celu** | Tu celular Android | Botón de micrófono, entiende lo que decís (reglas fijas en español, sin IA), touchpad y flechas |
| **tele** | La tele (Android TV) | Servicio de accesibilidad: lee la pantalla, abre apps, escribe en buscadores, numera opciones y muestra la burbuja |

## Instalación

1. En GitHub, pestaña **Actions** (o **Releases**), bajá los dos APK: `AsistenteTV-celu.apk` y `AsistenteTV-tele.apk`.
2. **Celu:** instalá `AsistenteTV-celu.apk` y aceptá los permisos (micrófono, dispositivos cercanos, notificaciones).
3. **Tele:** pasá `AsistenteTV-tele.apk` con *Send Files to TV* e instalalo desde el explorador de archivos.
4. En la tele abrí **Asistente TV** > *Abrir ajustes de accesibilidad* > **Asistente TV** > activalo.
   (Si la tele no abre ese menú: Ajustes > Accesibilidad.)
5. **WiFi:** con el celu y la tele en el mismo WiFi, abrí el celu > menú > *Conexión*. Cuando encuentre la tele,
   escribí el código de 4 dígitos que se ve en la tele y tocá *Emparejar*. Se hace una sola vez.
6. **Bluetooth:** en *Conexión* tocá *Vincular una tele nueva* y seguí los pasos (Ajustes de la tele >
   Controles remotos y accesorios > Vincular accesorio). Esto permite flechas, volumen, **cambiar canales**
   y el touchpad.

## Cómo hablarle

Mantené apretado el botón del micrófono y soltalo cuando termines.

- **Abrir apps:** "abrí YouTube", "poné Netflix", "abrí los canales" (Televisión en vivo). Va directo, sin moverse por menús.
- **Buscar:** "buscá Luck Ra" escribe en el buscador y busca. "escribí hola", "borrá el texto".
- **Moverse:** "andá abajo", "dos a la derecha", "arriba a la izquierda". "ese" / "abrilo" abre lo seleccionado.
- **Números:** "mostrá los números" y después "el 3". "ocultá los números".
- **Canales (Televisión en vivo):** "subí", "bajá", "poné el 9", "buscá el 15".
- **Volumen:** "subí el volumen", "bajá el volumen", "más fuerte", "silencio".
- **Video:** "pausa", "seguí", "adelantá", "sacá el video" (volver), "cerrá la app" (inicio).
- **Varias juntas:** "abrí YouTube y buscá Luck Ra".
- **Seguridad:** si algo dice comprar, alquilar, instalar, pagar o suscribirse, la tele pregunta y respondés "sí" o "no".

## Cómo funciona

```
Voz → reconocedor del celu (es-AR) → intérprete en vivo (nucleo) → órdenes
        ├─ Bluetooth (celu como teclado/mouse/control): flechas, OK, volumen, canales, atrás, inicio, touchpad
        └─ WiFi (app de la tele): abrir app, buscar/escribir, ir a, números, confirmaciones
```

- `nucleo/`: intérprete en español, coincidencia de nombres de apps y protocolo. Java puro con 141 pruebas (`gradle :nucleo:pruebas`).
- `celu/`: app del celular (Java, sin librerías).
- `tele/`: app de la tele (servicio de accesibilidad).

## Limitaciones conocidas

- **Cambiar canales** en Televisión en vivo necesita el Bluetooth: un servicio de accesibilidad no puede apretar teclas reales.
- Algunas apps arman su pantalla sin datos de accesibilidad: ahí los números o el "ir a" pueden no encontrar nada. El touchpad y las flechas siguen sirviendo.
- Si la tele no deja abrir apps desde segundo plano, probá darle a *Asistente TV* el permiso de "mostrar sobre otras apps" en los ajustes de la tele.
- El reconocimiento de voz del celu usa el servicio de Google y necesita internet.
- El código se compila en GitHub Actions; probalo en tu Noblex y avisá qué ajustar.
