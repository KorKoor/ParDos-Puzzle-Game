# ParDos 2027: "El Jardín y los Guardianes"

Plan vivo de 12 entregas para Android. La tarea programada mensual lee este archivo, construye la entrega que toca y actualiza el
registro del final.

## Reglas para cada entrega
- Trabajar en una rama nueva `mensual/AAAA-MM`; nunca en `main`. No publicar en Play, no gastar dinero, no lanzar builds de iOS.
- La lógica va en `:shared` con pruebas; la pantalla en `:app`. Nada de flotas de subagentes.
- No tocar el progreso de los jugadores (niveles, estrellas, pase, colección). No rediseñar el título PARDOS.
- Honesto: sin vidas que se recargan, sin cuentas atrás falsas, sin más anuncios.
- Antes de cerrar: `:shared:testDebugUnitTest`, `:app:testDebugUnitTest`, `lintDebug`, `assembleRelease`/`bundleRelease`.
- Lo que no se pueda probar en un dispositivo se anota como "sin probar".
- Si algo pide servidor con coste, arte externo o una decisión del usuario, se deja preparado y se pregunta en el informe.

## Las 12 entregas

| Mes | Temporada | Juego nuevo | Modo o sistema | Para volver e invitar |
|---|---|---|---|---|
| Ene | La Semilla | Fichas comodín y bomba | Menú progresivo y primera sesión nueva | Resultado del reto diario para compartir |
| Feb | Corazones | Ficha imán y cadena | Expedición (mejoras entre tableros) | Invitación con premio para los dos |
| Mar | Brotes | Ficha semilla que crece | Jardín zen, primera parte | Widget de racha y reto |
| Abr | Lluvia | Ficha hielo | Panteón en Android y jefes con ataques | Duelos por enlace |
| May | Flores | Tableros con forma (corazón, cruz, anillo) | Compañeros con habilidades | Jardines visitables con código |
| Jun | Sol | Ficha portal | Puzzles de un solo movimiento | Evento semanal con tabla |
| Jul | Mar | Gravedad y marea | Contrarreloj sin fin | Carrera contra el fantasma de un amigo |
| Ago | Aventura | Niebla | Historia: capítulos con guardianes que hablan | Inglés y portugués |
| Sep | Fiesta | Dos tableros a la vez | Editor de niveles | Compartir niveles por enlace |
| Oct | Brujas | Ficha fantasma | Evento Halloween con jefe propio | Reto cooperativo por código |
| Nov | Cosecha | Tablero hexagonal | Árbol de talentos | Clubes (requiere decisión sobre Firebase) |
| Dic | Luz | Recopilatorio de fichas especiales | Año nuevo 2028 y "Tu año" con imagen | Regalos entre amigos |

## En cada entrega, además
20 niveles nuevos que presenten la mecánica del mes, 1 jefe nuevo, 1 skin de temporada, 4 eventos semanales programados,
revisión de rendimiento y accesibilidad, textos de Play (es/en) y notas de versión.

## Pendientes permanentes
Logros de Play Games publicados · guardado en la nube · tablets y plegables · música que cambia según se juega ·
ficha de Play (capturas, video corto) · revisar en la analítica en qué nivel abandonan.

## Registro
- 2026-12-29: 3.1 (24) Año Nuevo lista, sin probar en dispositivo, pendiente de subir.
