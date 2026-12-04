# Análisis — Taller 4

> ✍️ Las secciones marcadas con **✍️** son personales (predicción y dificultades): el profesor las califica como *tu* razonamiento, escríbelas con tus palabras.

## 1. Predicción inicial (escrita antes de programar)

✍️ *Responde aquí, con tus palabras, las 3 preguntas de la Parte 0 tal como las habrías respondido antes de programar:*

1. Si uso `remember { mutableStateOf(0) }` para un contador y roto la pantalla, ¿el valor se mantiene o se pierde? ¿Por qué?
2. Si tengo una lista creada con `remember { mutableListOf(...) }` y le agrego un elemento con `.add()`, ¿la pantalla se actualiza? ¿Por qué?
3. ¿Qué diferencia hay entre `remember` y `rememberSaveable`?

## 2. Verificación de la predicción

Lo que realmente ocurrió (✍️ añade al final de cada punto si acertaste o no):

1. **Contador con `remember` → se pierde.** Al rotar, el contador volvió a 0 (captura `04_rotacion_remember.png`). `remember` guarda el valor en la *composición*, y la composición se destruye junto con la Activity.
2. **Lista con `mutableListOf` → la pantalla no se actualiza.** El botón agrega elementos (Logcat lo confirma), pero la UI no se redibuja hasta que *otra* cosa provoca una recomposición (por ejemplo, presionar `+` en el contador: en ese momento aparecen de golpe todos los logros "escondidos").
3. **`remember` vs `rememberSaveable`:** ambos conservan el valor entre recomposiciones; solo `rememberSaveable` lo escribe además en el `Bundle` de estado guardado, por lo que sobrevive a cambios de configuración (rotación, cambio de idioma, modo oscuro) y a la muerte del proceso en segundo plano.

## 3. Diagnóstico del bug (Parte 2)

### Síntoma
Al presionar "Agregar logro", la lista no se actualiza en pantalla.

### ¿Por qué ocurre?
`mutableListOf()` devuelve un `java.util.ArrayList` común. Compose solo recompone cuando cambia un **objeto de estado observable** (`State`, `SnapshotStateList`, `SnapshotStateMap`...) que fue *leído* durante la composición: al leerlo, el runtime registra la lectura en el snapshot actual y, cuando ese objeto se escribe, invalida los scopes que lo leyeron. Un `ArrayList` no participa en el sistema de snapshots: `.add()` modifica la memoria pero no notifica a nadie, así que ningún scope se invalida y no hay recomposición.

`remember` no ayuda aquí: solo hace que *la misma instancia* de la lista se conserve entre recomposiciones (si no estuviera, cada recomposición crearía una lista nueva con solo "Primer commit"). `remember` **guarda** el objeto, pero no lo vuelve observable.

### Evidencia
Dentro del `onClick` hay un `Log.d("Taller4", "Tamaño de la lista: ${logros.size}")`. Con `DEMO_BUG_LISTA = true`, al presionar 3 veces Logcat muestra `2`, `3`, `4` mientras la pantalla sigue mostrando solo "Primer commit" (captura `02_bug_antes.png`). Prueba extra: al presionar `+` en el contador (que sí es estado observable) se recompone `PerfilScreen`, que vuelve a recorrer la lista, y aparecen todos los logros agregados. Eso demuestra que los datos estaban ahí: el problema era que Compose no se enteraba.

### Corrección aplicada
Opción A: `remember { mutableStateListOf("Primer commit") }`. Permite seguir usando `.add()` (la firma de `SeccionLogros` con `MutableList<String>` no cambia) y es la forma idiomática para listas que se modifican en el sitio.

### ¿Por qué funciona?
`mutableStateListOf` devuelve una `SnapshotStateList`, que implementa `MutableList` pero guarda su contenido en un registro de estado del snapshot. Cuando `SeccionLogros` itera la lista con `forEach`, esa lectura queda registrada; cuando `add()` escribe, se aplica el snapshot y Compose invalida exactamente ese scope y lo recompone en el siguiente frame. La Opción B (`mutableStateOf(listOf(...))` + reasignar `logros = logros + x`) funciona por el mismo principio, pero el cambio detectado es la *referencia* del `State`, no el contenido.

## 4. Experimento de rotación (Parte 3)

### Con `remember`
Contador en 5 → rotar → **vuelve a 0** (`04_rotacion_remember.png`).

### Con `rememberSaveable`
Contador en 5 → rotar → **se mantiene en 5** (`05_rotacion_saveable.png`). Lo mismo pasa con el nombre editado, el estado `editando` y el texto a medio escribir en `borrador`.

### Explicación técnica
Rotar es un cambio de configuración: por defecto Android **destruye la Activity** (`onPause` → `onStop` → `onSaveInstanceState` → `onDestroy`) y crea una instancia nueva (`onCreate` → `onStart` → `onResume`). El nuevo `onCreate` vuelve a llamar a `setContent`, que crea una composición desde cero; todo lo guardado con `remember` vivía en la composición anterior y se pierde.

`rememberSaveable` se registra en el `SaveableStateRegistry` que `ComponentActivity` conecta con `onSaveInstanceState`. Antes de destruirse, la Activity escribe esos valores en su `Bundle`; en la nueva Activity, `rememberSaveable` busca su clave (derivada de la posición en la composición) en el Bundle restaurado y usa ese valor en vez del inicial. Por eso solo admite tipos que caben en un Bundle (primitivos, `String`, `Parcelable`, `Serializable`...) o un `Saver` propio.

**Limitación conocida:** la lista de logros (`mutableStateListOf`) sigue con `remember`, porque `rememberSaveable` no sabe guardar una `SnapshotStateList` sin un `Saver` personalizado. Al rotar, los logros agregados se pierden. Se resuelve con un `Saver` (convertir a `ArrayList<String>` y de vuelta) o moviendo el estado a un `ViewModel` (Clase 08).

## 5. Justificación de los Modifier usados

1. **Avatar: `.size(96.dp).clip(CircleShape).background(...)`** — los modifiers se aplican en cadena, cada uno envolviendo a los siguientes. `clip` recorta lo que se dibuja *después* de él, así que el `background` debe ir detrás para quedar circular. Si se invierte (`background` antes de `clip`) el fondo se pinta cuadrado y el recorte solo afecta al texto (comprobado).
2. **Column principal: `.fillMaxSize().verticalScroll(...).padding(16.dp)`** — `fillMaxSize` primero para que el área ocupe toda la pantalla; `padding` al final para que sea un margen *interno* del contenido desplazable (si `padding` fuera antes de `verticalScroll`, el margen quedaría fijo y el contenido se cortaría al desplazarse por debajo de él). El scroll se añadió porque en horizontal la pantalla no tiene alto suficiente para el formulario.
3. **Card: `Modifier.fillMaxWidth()` en la Card y `.padding(20.dp)` en la Column interna** — si el padding se pusiera en el modifier de la Card, sería espacio *fuera* de la tarjeta y el contenido quedaría pegado a sus bordes. Dentro, el color de la tarjeta llega al borde y solo el contenido se separa.

## 6. Dificultades encontradas

✍️ *Escribe qué te costó más y cómo lo resolviste.*
