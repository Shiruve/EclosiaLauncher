# Eclosia Launcher — interface NeoStation

Frontend Android dérivé de [NeoStation](https://github.com/misobadev/neostation-frontend), sous GPL-3.0, basé sur le commit amont `33adeea64443df7b88f8eae9a4bacfed5ae3663c`. Branche : `eclosia-neostation`. Instructions et crédits amont : [README.neostation.md](README.neostation.md), [LICENSE.md](LICENSE.md).

## a0.0.1-11

L’application utilise les écrans, thèmes, listes, grilles, réglages et présentation secondaire standard de NeoStation. L’accueil personnalisé inspiré de Cocoon et ses illustrations embarquées ont été retirés. L’ancien préréglage Eclosia qui inversait automatiquement les écrans est rétabli une seule fois vers la disposition NeoStation ; l’inversion reste ensuite configurable dans ses réglages.

Connecter le serveur dans l’onglet RomM, puis ouvrir les dossiers de plateformes NeoStation :

- Jeux locaux et jeux RomM sont réunis dans les mêmes listes, grilles et carrousels de plateformes.
- Les plateformes distantes reconnues par le catalogue NeoStation apparaissent même sans jeu installé.
- Une entrée associée ouvre une fiche intermédiaire au thème NeoStation : Jouer, Télécharger, Supprimer la copie locale, Fermer.
- Un build Peanuts `.nup` ou `.nutshell` associé est prioritaire sur la ROM. L’association utilise un identifiant fiable ou le choix manuel, sans deviner à partir du titre affiché.
- Les pages RomM sont chargées progressivement. Les entrées distantes restent temporaires et ne sont pas inscrites comme faux fichiers installés dans SQLite.
- La suppression demande confirmation et conserve les sauvegardes ainsi que les fichiers du serveur. Les jeux stockés sous forme de dossiers et les packs privés Peanuts restent gérés dans leurs applications.
- Les illustrations distantes sont chargées par type dans les vues NeoStation, avec priorité aux illustrations locales existantes.

Les vues globales, favoris et collections continuent à utiliser la bibliothèque locale NeoStation. Le stockage des jeux téléchargés nécessite un dossier ROM configuré et accessible. La connexion, les téléchargements et le routage des deux écrans doivent encore être validés sur Thor pour cette version.

## Installation et mises à jour

Identité Android `fr.eclosia.launcher`, même certificat Eclosia, numéro Android `3000000 + build` (3000011 pour l’a11), version publique `a0.0.1-XX`. La pipeline produit un APK ARM64 signé, vérifie le certificat et le manifeste, puis publie l’APK et son SHA-256. Les mises à jour passent par les Releases de ce dépôt.

L’ancienne base Argosy reste sur `main` et `legacy/argosy-a0.0.1-08`. La migration des réglages/base Argosy vers NeoStation n’est pas implémentée. Aucune installation automatique sur la console. Le correctif de libération de l’écran secondaire lors d’un changement d’accueil Android est conservé.

## Vérification

Flutter 3.47.9 épinglé par `.fvmrc`. Formatage, analyse Flutter et régressions ciblées de bibliothèque, pagination, association, isolation des comptes, suppression locale, Peanuts, écrans et mise à jour. Voir les rapports dans `docs/validation-a0.0.1-*.md` pour les résultats et limites. Après lancement d’un build, ouvrir son job puis laisser l’utilisateur signaler sa fin.
