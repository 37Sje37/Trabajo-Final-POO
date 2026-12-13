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

Compilacion desde la raiz:

```powershell
javac -encoding UTF-8 -d out *.java */*.java */*/*.java */*/*/*.java */*/*/*/*.java
java -cp out Main
```

## Juego

El juego permite crear una party de entre uno y cuatro avatares. Cada personaje distribuye sus propios puntos de vida, daño y armadura y elige su arma inicial.
En combate, cada personaje vivo tiene su turno; los enemigos atacan a un miembro vivo de la party. La experiencia se concede individualmente y cada personaje conserva sus propias estadísticas, estados, arma y cristales.
Las recompensas de los cofres pueden asignarse al personaje que se elija. Los combates permiten atacar, usar cristales o habilidades especiales.

Las recompensas pueden ser armas o cristales. Al completar pisos, el arma equipada sube de nivel.
