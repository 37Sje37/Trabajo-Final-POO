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

El juego crea un avatar, permite distribuir puntos de vida, daño y armadura y elegir un arma inicial.
Después atraviesa tres mundos con tres etapas cada uno. Cada etapa genera enemigos y el tercer piso contiene un jefe.
Los combates permiten atacar, usar cristales o consultar el estado.

Las recompensas pueden ser armas o cristales. Al completar pisos, el arma equipada sube de nivel.
