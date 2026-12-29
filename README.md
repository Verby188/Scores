# Scores

Application Android (Kotlin, Jetpack Compose) pour compter les points aux jeux de cartes. Elle fonctionne hors ligne, à partir d'Android 8.0.

| Jeu | Gagnant | Fin de partie par défaut |
|---|---|---|
| Belote | plus haut, en équipes | 1000 points |
| Coinche | plus haut, en équipes | 1000 points |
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

- À la coinche, le preneur marque ses points et son annonce s'il l'atteint ; sinon la défense marque 160 et l'annonce. Coinché ×2, surcoinché ×4.
- Au Skyjo, le score de celui qui termine est doublé s'il n'est pas seul à avoir le plus petit (scores positifs seulement). Au Uno, le gagnant marque les points restants des autres.
- Chaque saisie peut être annulée, et une manche se corrige dans le formulaire qui l'a calculée.
- Courbe des scores, statistiques par joueur, partage du résultat, export et import des parties.

## Compiler

Avec Android Studio, ou en ligne de commande (JDK 17 ou plus et SDK Android 35) :

```
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk, la version fluide à installer
./gradlew testDebugUnitTest   # tests ; captures d'écran dans app/build/captures
```

## Signature

Android n'accepte une mise à jour que si elle est signée avec la même clé. La clé officielle (`scores.jks`) n'est pas dans ce dépôt public et ne doit jamais y être ajoutée. Pour signer une version, placer à la racine du projet `scores.jks` et `keystore.properties`, tous deux ignorés par git :

```
storeFile=scores.jks
storePassword=…
keyAlias=scores
```

Sans ces fichiers, `assembleRelease` utilise la clé de débogage de la machine : l'application s'installe, mais pas par-dessus la version officielle.
