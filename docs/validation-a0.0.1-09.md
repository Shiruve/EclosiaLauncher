# Validation a0.0.1-09

Environnement local : Windows, Flutter 3.47.9, Dart 3.13.7, dépendances du lockfile amont.

- `flutter analyze --no-pub` : aucune erreur ni avertissement après les corrections finales.
- `dart format --output=none --set-exit-if-changed .` : 1220 fichiers, aucun changement nécessaire.
- Régressions ciblées : 66 tests réussis, aucun échec (fusion Eclosia, traductions, lancement Peanuts, sérialisation des écrans, téléchargements RomM, vérification de connexion).
- Contrat de version exécuté avec le runner Flutter : un test réussi, vérifiant la concordance pubspec/updater/étiquette a0.0.1-09.
- La suite complète hors réseau a été exécutée une première fois : 5777 succès, 159 échecs et 92 tests ignorés. Dix échecs de traduction ont ensuite été corrigés et les tests concernés repassés. La suite complète n'est donc pas annoncée verte. Parmi les autres échecs observés : chemins Windows comparés à des chemins POSIX, tests de sources supposant des fins de ligne LF, renommage atomique refusé sous Windows. Tous les autres échecs n'ont pas été attribués.

La release utilise les régressions ciblées et le contrat de version pour limiter le temps de CI. Le contrôle complet reste disponible séparément. La compilation Android et la vérification du certificat ont lieu dans le job de release ; ce document ne prétend pas qu'elles ont déjà réussi.

Aucune installation sur la Thor pendant cette livraison. Restent à valider sur matériel : routage réel des deux écrans, parcours manette, ajouts JoiPlay/Peanuts, lancement d'un build, suppression locale et synchronisation des sauvegardes. Une conformité Cocoon à 90 % n'est pas attestée.
