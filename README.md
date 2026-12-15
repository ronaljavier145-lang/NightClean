# NightClean 🦊

Borra los items tirados en el suelo cada cierto tiempo y avisa antes con una cuenta atrás.
Menos items en el suelo = menos lag.

- Servidor: Paper 26.3 · Java 25 o superior
- Gratis, hecho por NightFox
- Mensajes con colores (acepta colores hex `&#RRGGBB`)

## Instalar
1. Pon `NightClean-1.1.0.jar` en la carpeta `plugins`.
2. Reinicia el servidor.
3. Edita `plugins/NightClean/config.yml` si quieres cambiar los tiempos, los colores o los mensajes.

## Comandos
| Comando | Qué hace | Permiso |
|---|---|---|
| `/nightclean time` | Dice cuánto falta para la próxima limpieza | `nightclean.time` (todos) |
| `/nightclean now` | Limpia ahora mismo | `nightclean.admin` (OP) |
| `/nightclean reload` | Recarga la configuración | `nightclean.admin` (OP) |

Alias: `/nclean`

## Qué NO borra
- Items que acaban de caer (por defecto, menos de 5 segundos en el suelo).
- Items con nombre puesto (items especiales de tu servidor). Se puede apagar.
- Los materiales que pongas en `ignored-materials`.
- Los mundos que pongas en `excluded-worlds`.
- Solo toca items del suelo: no borra mobs, ni cofres, ni nada de los jugadores.

## Compilar
Necesitas Java 21 o superior y Maven:

```
mvn package
```

El `.jar` queda en la carpeta `target`.

## Seguridad
No usa internet, no guarda datos, no pide permisos raros y no depende de otros plugins.

## Licencia
MIT. Mira el archivo `LICENSE`.
