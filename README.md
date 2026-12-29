# Scores

Application Android (Kotlin, Jetpack Compose) pour compter les points aux jeux de cartes. Elle fonctionne hors ligne, à partir d'Android 8.0.

| Jeu | Gagnant | Fin de partie par défaut |
|---|---|---|
| Belote | plus haut, en équipes | 1000 points |
| Manille | plus haut, en équipes | 100 points |
| Tarot | plus haut | sans limite |
| 5 Rois | plus bas | 11 manches |
| Total 10 | plus haut | 5 manches |
| Uno | plus haut | 500 points |
| Skyjo | plus bas | 100 points |

Ces réglages se modifient à la création de chaque partie.

- Le joueur qui distribue est affiché et change à chaque manche.
- On peut ajouter, retirer, faire revenir, renommer et réordonner les joueurs en cours de partie.
- Les scores sont positifs ou négatifs ; chaque manche peut être corrigée ou supprimée.
- À la belote et à la manille (deux équipes ou deux joueurs), les scores dépendent du preneur : on saisit les points d'un camp, l'autre reçoit la différence. Chute, capot, belote-rebelote et litige sont gérés.
- La belote se compte par défaut à la dizaine (160 points, capot à 250), ou sur 162.
- Au tarot (3 à 5 joueurs), les scores se calculent à partir du contrat, chelem compris.
- À la manille (68 points), le gagnant marque ce qui dépasse 34 et l'autre 0 ; le capot vaut 34.
- Au Total 10, on indique qui l'a annoncé et le nombre de cartes restantes des autres.
- Les parties sont enregistrées automatiquement sur le téléphone.

## Compiler

Avec Android Studio, ou en ligne de commande (JDK 17 ou plus et SDK Android 35) :

```
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk, la version fluide à installer
./gradlew testDebugUnitTest   # tests ; captures d'écran dans app/build/captures
```
