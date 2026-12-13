# Couverture Cocoon — alpha a0.0.1-07

Objectif utilisateur : au moins 90 % de reproduction. **Non atteint / non validé à ce stade.**
Ce tableau compare les comportements observés sur Cocoon 3.12, pas seulement la palette.

| Parcours | Implémentation Eclosia | Validation restante |
|---|---|---|
| Accueil trois lignes, défilement horizontal | Présent ; 2 à 6 lignes persistantes | Comparaison visuelle Thor |
| Bibliothèque en bas, hero et logo en haut | Routage et fiche indépendante déjà présents | Vérifier les deux panneaux physiques |
| Icônes de plateforme et bordures originales | Assets Shiru sans masque supplémentaire | Comparaison visuelle |
| Police et sélection | Nunito libre et halo renforcé, préparés en a06 | a06 a échoué à compiler ; correctif inclus ici |
| Menu global latéral | Applications, jeux, favoris, recherche, tri, grille, réglages | Préréglages et création absents |
| Menu de sélection | Ouvrir, favori, fichiers de build ou retrait du raccourci | Édition complète via fiche ; panneau différent de Cocoon |
| Tri et grille | Quatre tris persistants, 2–6 lignes | Ordre manuel et réorganisation absents |
| Dock | Sept destinations accessibles L1/R1 | Cinq applications épinglées personnalisables à reproduire |
| Fonds | Backdrops du thème conservés | Import indépendant haut/bas et vidéos à compléter |
| Artwork | Six types, import local, fournisseurs RomM et connexion directe ScreenScraper | Connexion avec identifiants réels et navigation Thor |
| Réglages | Fonctions héritées accessibles | Structure Cocoon à deux colonnes non reproduite |
| Pods / journal / galerie / clavier | Non reproduits | À implémenter après bibliothèque et lancement |
| Animations et transitions | Partielles | Comparaison des courbes et des temps |

## Intégrations de cette livraison

- Android `LauncherApps.PinItemRequest` : confirmation avant acceptation, stockage par package et ID, icône conservée, lancement par `startShortcut`. La demande vient de JoiPlay ou de l’application source ; pas de lecture de bases privées JoiPlay.
- Un nouvel ajout du même ID remplace son entrée. La synchronisation relit les raccourcis épinglés et actifs du lanceur courant. Le retrait désépingle sans désinstaller le jeu. Les anciens broadcasts INSTALL_SHORTCUT ne sont pas pris en charge.
- Peanuts `GameShortcuts.id()` documente `game-<TITLE_ID>`. Ce contrat masque le doublon d’une carte RomM connue et garde le build sur cette carte. Aucun rapprochement approximatif par titre.
- Les builds .nup et entrées .nutshell sont recherchés dans les dossiers Switch et le dossier de build configurable. Le résolveur commun au lancement et aux chemins d’émulateur préfère le build détecté au défaut de plateforme, en respectant le choix propre au jeu.
- La suppression de fichiers de build ne concerne que les fichiers scannés, dont l’identifiant est relu avant suppression. Ni dumps, ni saves, ni dossier arbitraire, ni suppression serveur. Les packs privés Android restent sous le contrôle de Peanuts : cette action ne constitue pas une désinstallation complète du build.
- Les raccourcis Peanuts seuls se lancent via Android. Les jeux associés gardent leur fiche et la commande native par title_id. Le badge NATIF indique ce chemin de lancement : un raccourci ne prouve pas que le pack est compilé. Si une préparation manque, Peanuts ouvre sa fiche pour la terminer. La synchronisation des sauvegardes RomM héritée reste à vérifier sur le serveur utilisateur.

## Acceptation sur la Thor

1. En accueil Eclosia : créer deux fois le même raccourci JoiPlay ; une carte, même icône, jeu correct après redémarrage.
2. Créer le raccourci Peanuts d’un jeu déjà dans RomM ; une carte Switch, badge NATIF et Jouer sans télécharger la ROM.
3. Vérifier le lancement par title_id et le retour, puis un jeu sans entrée RomM.
4. Choisir explicitement un autre émulateur pour ce jeu : ce choix reste prioritaire.
5. Supprimer des fichiers de build de test ; vérifier ROM, sauvegarde, autre build et entrée RomM intacts. Les packs privés restent dans Peanuts.
6. Vérifier menus au tactile et à la manette, toutes les lignes, retour au dossier, fiche en haut et bibliothèque en bas.

Références : [contrat des frontends Peanuts](https://github.com/igawa6/peanuts-native/blob/main/peanuts-docs/development/android/FRONTENDS.md), [raccourcis Peanuts](https://github.com/igawa6/peanuts-native/blob/main/android/app/src/main/java/dev/peanuts/launch/GameShortcuts.java), [confirmation Android](https://developer.android.com/reference/android/content/pm/LauncherApps.PinItemRequest).
