Trabajo Final - Programacion Orientada a Objetos
================================================

Proyecto de consola desarrollado para INSO 2ºB.

## Integrantes

- Javier Santos
- Lucas Dapelo
- Adrian
- Isaac

## Ejecutar

Requisitos:

- Java JDK 21

Compilacion desde la raiz (requiere Maven para descargar Gson):

```powershell
mvn package
mvn dependency:copy-dependencies
java -cp "target/classes;target/dependency/*" Main
```

## Juego

El juego permite crear una party de entre uno y cuatro avatares. Cada personaje distribuye sus propios puntos de vida, daño y armadura y elige su arma inicial.
En combate, cada personaje vivo tiene su turno; los enemigos atacan a un miembro vivo de la party. La experiencia se concede individualmente y cada personaje conserva sus propias estadísticas, estados, arma y cristales.
Las recompensas de los cofres pueden asignarse al personaje que se elija. Los combates permiten atacar, usar cristales o habilidades especiales.

Las recompensas pueden ser armas o cristales. Al completar pisos, el arma equipada sube de nivel.

La aventura incluye tres mundos con tres sectores cada uno. Derrotar al jefe del tercer sector desbloquea el mundo siguiente; las partidas guardadas conservan el mundo y el sector actuales.

Los enemigos dejan oro al ser derrotados y los jefes dan más. Entre mundos hay una tienda con armas y cristales; el oro, las compras, las armas guardadas y el inventario pendiente de la tienda se conservan al guardar la partida.

Durante un combate, selecciona `[4] Save and quit`; entre sectores, selecciona `[2] Save and quit`. En la tienda, selecciona `[9] Save and quit`; el oro y las ofertas pendientes se conservan.
Las partidas se guardan en `GameSavesFiles`, relativa al directorio desde el que se ejecuta el proyecto. Al guardar, solo hay que indicar un nombre y una contraseña. Para cargar, selecciona `[2] Load saved game` y elige una partida `.sao` de la lista; `[0]` vuelve al menú principal. Los archivos `.bak` no aparecen en la lista, pero se puede intentar recuperar la copia si una partida no se puede cargar.
Los datos se serializan en formato binario y pasan por una transformación propia de `SaveCipher`, que usa una contraseña de cinco caracteres imprimibles y un checksum; no es un cifrado criptográfico robusto. Al sobrescribir una partida se conserva su copia `.bak`.
