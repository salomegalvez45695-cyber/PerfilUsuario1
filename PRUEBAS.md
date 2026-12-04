# Cómo probar y sacar las capturas — Taller 4

Abre la carpeta `taller4-perfil-compose` en Android Studio (File → Open), espera el Gradle sync y dale Run en un emulador.

Los interruptores están al inicio de `app/src/main/java/com/ucaldas/perfil/MainActivity.kt`. **Déjalos en `false` para entregar.**

| Captura | Cómo obtenerla |
|---|---|
| `01_layout_estatico.png` | Abre `MainActivity.kt` en vista Split/Design y captura el `@Preview` "Perfil" (o la app recién abierta). |
| `02_bug_antes.png` | Pon `DEMO_BUG_LISTA = true`, Run, presiona "Agregar logro" 3 veces: la lista no cambia. Abre Logcat con filtro `Taller4` y captura pantalla + Logcat mostrando "Tamaño de la lista: 2, 3, 4". *(Extra: presiona `+` y verás aparecer de golpe los logros.)* |
| `03_bug_despues.png` | Vuelve a `DEMO_BUG_LISTA = false`, Run, presiona "Agregar logro": aparecen al instante. |
| `04_rotacion_remember.png` | Pon `DEMO_BUG_ROTACION = true`, Run, sube el contador a 5, rota el emulador (botón de rotación de la barra lateral): vuelve a 0. |
| `05_rotacion_saveable.png` | Vuelve a `DEMO_BUG_ROTACION = false`, Run, sube a 5, rota: sigue en 5. |
| `06_nombre_vacio.png` | "Editar perfil" → borra todo el texto → "Guardar": el encabezado dice "Usuario sin nombre" y el avatar "?". |
| `07_animacion` (bonus) | Graba con el botón de grabación del emulador (⋮ → Record and Playback) al abrir/cerrar "Editar perfil". |

Guárdalas en la carpeta `capturas/` en la raíz del repo.

Otras cosas para verificar:
- Con el contador en 0, el botón `-` aparece gris (bonus B).
- Cambia el nombre a "Carlos Pérez": el avatar muestra "CP" (bonus C).
- Con la app en horizontal la pantalla se puede desplazar.
- Los logros agregados se pierden al rotar: es la limitación conocida que se documenta en el ANALISIS.md.
