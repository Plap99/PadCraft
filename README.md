# Padcraft

Mod cliente para añadir control con mando a Minecraft Java. El transporte del mando es transparente: USB, Bluetooth u otro método reconocido por el sistema operativo.

## Estado

Versión 1.1.0 disponible para Fabric 26.4 y 26.2, y Forge 26.3 y 26.2. Minecraft 26.3 y posteriores usan SDL3 para leer el mando; 26.2 usa el mapeo estándar de gamepad de GLFW. En ambas rutas traduce sticks, gatillos y botones a movimiento, cámara, salto, agacharse, correr, atacar y usar.

La compatibilidad inicial cubre mandos que SDL reconoce como gamepads; controles genéricos sin mapeo necesitarán una pantalla de asignación. La pantalla se abre con F6 o con el botón Xbox/Guía por defecto (F6 es editable en Controles) y muestra el logo de Padcraft. La pestaña Acciones está paginada y reasigna agacharse/Shift, saltar, correr, usar, atacar, ranura anterior y siguiente, inventario, pausa/Esc, opciones, captura, configuración y dos acciones extra asociadas a teclas compatibles con los `KeyMapping` de Minecraft y otros mods. RB/R1 avanza de ranura y LB/L1 retrocede; L3 corre por defecto. Al reasignar, pulsa el botón grande y luego cualquier botón del mando. El selector de tecla extra muestra nombres legibles y marca las teclas ocupadas por Minecraft/mods y las que ya usa la otra acción extra. La pestaña Palancas ajusta la sensibilidad hasta 100, las zonas muertas de cada stick hasta 50% e inversión independiente de X/Y para movimiento (stick izquierdo) y cámara (stick derecho). En menús, ambos sticks mueven suavemente el cursor, la cruceta mueve el foco, A hace clic y B vuelve. En inventarios, A usa clic izquierdo para tomar/dejar stacks completos; B usa clic derecho para tomar la mitad cuando la mano está vacía y colocar una pieza por clic cuando llevas un stack. Mantén el botón al mover el cursor para arrastrar y distribuir objetos. View/Back cierra el inventario. SDL detecta familias Xbox, PlayStation y Nintendo y ajusta los nombres de los botones. Captura usa R3 de forma predeterminada porque Xbox Game Bar puede interceptar Share en Windows. Menú abre Opciones de Minecraft, Vista pausa/Esc y Xbox/Guía abre la configuración por defecto. Los ajustes se guardan en `config/padcraft.properties`.

## Estructura

- `common/`: lectura SDL3 y estado compartido.
- `fabric/`: adaptador cliente para Fabric.
- `forge/`: adaptador cliente para Forge.

## Requisitos e instalación

- Fabric 26.4: Java 25, Fabric Loader 0.20.1 o posterior y Fabric API 0.169.2+26.4.
- Fabric 26.2: Java 25, Fabric Loader 0.19.5 o posterior y Fabric API 0.161.1+26.2.
- Forge 26.4: Java 25 y Forge 67.0.0 o posterior.\n- Forge 26.3: Java 25 y Forge 66.1.8 o posterior.
- Forge 26.2: Java 25 y Forge 65.1.7 o posterior.
- Es un mod de cliente. Descarga el JAR del loader que uses y colócalo en la carpeta `mods` de tu perfil.

Cada módulo incluye su propio wrapper de Gradle.

## Compilar

Desde `fabric/` o `forge/`, ejecutar `gradlew.bat build` en Windows. Para iniciar una instancia de desarrollo, usar `gradlew.bat runClient`.

## Controles planeados

| Mando | Acción |
| --- | --- |
| Stick izquierdo | Moverse |
| Stick derecho | Mirar |
| A / cruz inferior | Saltar / aceptar |
| B / círculo derecho | Agacharse / cancelar |
| X / cuadrado izquierdo | Usar objeto |
| RT / R2 | Atacar |
| LB / L1 y RB / R1 | Cambiar ranura |
| D-pad | Seleccionar ranura |

Los controles se pueden reasignar y tienen sensibilidad y zona muerta configurables.
