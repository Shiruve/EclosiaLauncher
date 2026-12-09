# Illustrations et navigation Eclosia

L1/R1 parcourt les sept entrées du dock. A ouvre l’entrée sélectionnée, notamment
les réglages. L’accueil utilise trois lignes après la mise à jour a05 ; ce nombre
reste modifiable dans Réglages > Interface.

Avec deux écrans actifs, une fiche de jeu ouvre sa propre navigation en haut.
La bibliothèque reste en bas. B revient dans la fiche, puis ferme sa navigation.
Sur un écran unique, la fiche utilise la navigation habituelle.

## Corriger une image

Dans une fiche, ouvrir Plus > Illustrations. Choisir le type : jaquette, fond,
logo, boîte 3D, tranche ou dos. Une image du téléphone peut être importée. Les
onglets se parcourent au toucher ou à la manette. Le choix local reste prioritaire
sur la source du scraper ; Réinitialiser revient à cette source.

Pour le fond, choisir une illustration ou un fanart. Pour le nom du jeu en image,
choisir un logo transparent. En l’absence d’un logo utilisable, le titre texte
reste le repli. Les anciennes captures provisoires ne doivent pas masquer une
source de fond connue. Les anciennes illustrations de fond hors ligne restent
utilisables.

## ScreenScraper direct

Dans Réglages > Fournisseurs de métadonnées, la section ScreenScraper direct
accepte les identifiants développeur (`devid`, `devpassword`) et ceux du compte
utilisateur (`ssid`, `sspassword`). Le bouton de test vérifie l’accès. Les champs
peuvent être remplacés ou effacés individuellement.

Le sélecteur d’illustrations interroge ensuite l’API officielle, sans passer par
RomM. La recherche par nom peut couvrir plusieurs éditions et plateformes :
vérifier l’image choisie. Le fond propose les fanarts, le logo les wheels, et les
faces de boîte les médias correspondants. Il s’agit d’un choix manuel d’images,
pas d’une réécriture automatique des métadonnées de la bibliothèque.

La connexion à un vrai compte reste à valider avec les identifiants de son
propriétaire. Aucun identifiant développeur tiers n’est embarqué.
Documentation : https://www.screenscraper.fr/webapi2.php

## Autres sources

IGDB, RetroAchievements et libretro-thumbnails sont les fournisseurs locaux
existants. SteamGridDB, ScreenScraper et LaunchBox restent aussi accessibles
selon la configuration et les images du serveur RomM. Renommer et rechercher
une meilleure association de métadonnées sont des actions existantes de la fiche,
avec les limites de chaque source.
