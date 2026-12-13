# Validation a0.0.1-10

## Refus d’installation

Les APK réellement publiés ont été téléchargés et examinés avec les outils Android :

- a08 : package `fr.eclosia.launcher`, versionCode `3000008`.
- a09 : même package, versionCode `9`.
- Les deux APK passent la vérification apksigner et portent le même certificat SHA-256 `20239dedd1b13ee3423bb42a33a8359fbc151404354698dce01013a6f57a31c5`.

L’a09 ne peut donc pas mettre à jour l’a08 normalement. La correction conserve l’offset historique 3000000 et utilise `3000010` pour l’a10. La pipeline compare le numéro de l’APK construit avec cette valeur et conserve la vérification de signature.

Huit tests Flutter de version/fusion passent après le changement : concordance des étiquettes, version du pubspec, ordre des mises à jour et continuité depuis le code de l’a08.

## Écran secondaire persistant

Le code hérité ne surveillait pas la perte du rôle HOME et ignorait la fermeture de l’activité secondaire pendant la destruction de l’activité principale. La correction désactive SECONDARY_HOME, ferme et retire la tâche secondaire, annule les reprises de focus et bloque les restaurations en arrière-plan après perte du rôle. L’ouverture explicite comme application et la récupération du rôle restent possibles.

Le test Java autonome vérifie : usage sans rôle HOME, ouverture de jeu sans perte du rôle, erreur de résolution, changement de lanceur, notifications répétées, reprise du rôle et réouverture explicite. Les assertions passent localement avec JDK 21 et sont aussi exécutées en CI.

Aucune Thor n’était détectée par adb au diagnostic. La fermeture réelle des deux écrans et l’installation de l’a10 restent à vérifier sur la console. L’APK NeoStation officiel n’est pas modifié.
