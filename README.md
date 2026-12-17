# ItemEditor 1.1.0

Editor de items con GUI interactivo para **PaperMC 26.3 (build 277+)**, Java 25.

## Compilar en GitHub

1. Crea un repositorio y sube el contenido de esta carpeta (incluida `.github/`).
2. Ve a la pestaña **Actions**. El workflow `Build` se ejecuta solo en cada push.
3. Cuando termine, descarga el artefacto `ItemEditor` (contiene `ItemEditor-1.1.0.jar`).
4. Pon el `.jar` en `plugins/`.

Localmente: `gradle build` con JDK 25 (el jar queda en `build/libs/`).

Si quieres fijar una build concreta de Paper, cambia en `build.gradle.kts`:
`paper-api:26.3.build.+` por `paper-api:26.3.build.277-stable` (o la que uses).

## Comandos y permisos

| Comando | Descripción |
|---|---|
| `/ie` | Abre el editor del item que llevas en la mano |
| `/ie advanced` | Abre directamente el editor avanzado (todo en un cuadro de texto) |
| `/ie guide` | Guía con todas las variables (copiable) |
| `/ie lang <código>` | Cambia tu idioma |
| `/ie reload` | Recarga config e idiomas |

Alias: `/itemeditor`, `/itemedit`.
Permisos (por defecto OP): `itemeditor.use`, `itemeditor.effects`, `itemeditor.admin`.

## Sin chat (compatible con SparkLogin)

Todo el texto se pide con **diálogos de Paper** (cuadros de texto en pantalla). El plugin no lee ni cancela el chat.

## Editor avanzado

Un solo cuadro de texto con todo el item. Se genera desde el item actual; editas y pulsas **Aplicar**.
Una variable ausente no se toca; una variable vacía se borra. Si hay errores no se aplica nada y se
te muestran encima del cuadro.

```
material: NETHERITE_SWORD
name: &c&lESPADA PODEROSA
lore:
&7una espada poderosa
&7que fue forjada por &edióses
&cantiguos.
enchants: sharpness 10, unbreaking 10, mending 1
flags: hide_enchants
unbreakable: true
attributes:
attack_damage 12 add_number mainhand
action_effects:
hold_main strength 2
hit_target wither 2 duration=5 chance=50 cooldown=3
hurt_attacker slowness 3 duration=4 chance=30
```

Variables: `material amount name lore enchants flags unbreakable glint rarity durability maxstack custommodeldata attributes action_effects` y, según el item, `color base_potion effects`.
El botón **Guía** (y `/ie guide`) muestra todo, con las listas reales de encantamientos, efectos y atributos
del servidor, en un cuadro que se copia con Ctrl+A / Ctrl+C (también hay una línea clicable en el chat que copia toda la guía).

Colores: `&c &l`, hex `&#RRGGBB` o etiquetas MiniMessage.

## Novedades de la 1.1.0

- **Efectos de pociones y flechas**: botón "Efectos" para pociones, pociones arrojadizas/persistentes y flechas con efecto
  (nivel, duración, partículas) y opción para quitar los efectos de la poción base. También hay botón de **Color**
  (pociones, flechas y armadura de cuero).
- El sistema anterior se llama ahora **Efecto por acción**.
- **Item frame invisible**: al editar un item frame (o glow item frame) aparece una flag especial "Invisible" en el menú de flags.
  El marco queda invisible al colocarlo. Si se rompe el marco, el item que suelta es un marco normal.
- **Encantamientos**: cada uno muestra el item al que suele ir (espada de hierro, arco, ballesta, botella de XP, escudo, pechera...),
  la lista de items donde se puede aplicar según el servidor y una descripción de lo que hace.
- Descripciones más claras en todos los botones, y descripciones de efectos, atributos y flags.
- Editor avanzado: nuevas variables `color`, `base_potion` y `effects` (pociones/flechas), `flags: invisible` (item frames).
  **Cambio:** las reglas por acción pasan de `effects:` a `action_effects:`.

## Efecto por acción

Cada regla guarda: activador, efecto, nivel, duración, probabilidad, enfriamiento y partículas.

| Activador | Qué hace |
|---|---|
| `hold_main` / `hold_off` | Efecto mientras sostienes el item en la mano principal / secundaria |
| `equipped` | Efecto mientras llevas el item puesto (ranura de armadura) |
| `hit_target` | Golpeas -> **la víctima** recibe el efecto |
| `hit_self` | Golpeas -> tú recibes el efecto |
| `hurt_self` | Te golpean -> tú recibes el efecto |
| `hurt_attacker` | Te golpean -> **el atacante** recibe el efecto |
| `interact_self` | Clic derecho -> tú recibes el efecto |
| `interact_target` | Clic derecho a una entidad -> ella recibe el efecto |
| `interacted_by` | Alguien te hace clic derecho -> **esa persona** recibe el efecto |
| `kill_self` | Matas algo -> tú recibes el efecto |

Los `hurt_*` e `interacted_by` funcionan con el item en la mano o puesto. Los efectos pasivos se refrescan
cada 10 ticks y se retiran al soltar/quitar el item (ver `config.yml`).

## Idiomas

Incluye `en` y `es`. Para añadir otro, copia `plugins/ItemEditor/lang/en.yml` a `lang/<código>.yml`, traduce y
haz `/ie reload`; aparece solo en Ajustes. Cada jugador elige su idioma en el menú de Ajustes.

## Ajustes (menú)

Idioma, sonidos del menú y (admin) encantamientos inseguros y recarga.
