# Relevé Cocoon 3.12 sur AYN Thor

Observation USB directe le 9 décembre 2026. Travail en cours, ne pas annoncer une reproduction complète.

## État et restauration
Cocoon était le HOME choisi par l’utilisateur. Aucun lancement de jeu, suppression, rescan, scraping massif, modification de compte ou permission. Deux changements testés puis restaurés et vérifiés à l’écran : matériau Solid → Glass → Solid ; lignes 3 → 4 → 3. Les autres paramètres ont seulement été consultés. Aucun enregistrement d’illustration ni de dossier.

## Navigation observée
Accueil : grille en bas, hero+logo en haut. Scroll horizontal continu avec colonnes dépassant les bords. Trois lignes, quatre colonnes par page, éléments carrés et possibilité de widgets plus larges. Dock central en bas : Toutes les applis, cinq applis épinglées, Pods. Commandes X à gauche, Y menu contextuel à droite.

Menu global via Menu : panneau à gauche sur grille floutée : Applis, Manage presets, Nouveau, Trier, Rechercher, Modifier la grille, Paramètres. Gros coins lumineux roses animés entourant l’élément sélectionné ; surfaces noires légèrement dégradées, rayons généreux, texte blanc arrondi, icônes blanches avec contours/accent roses. Les menus ne sont pas un simple changement de couleur des composants Argosy.

Dossier Switch plein écran : header retour+titre à gauche, tri Manuel et changement de vue à droite. Trois lignes de tuiles carrées avec badge Switch en bas à droite. Dock conservé.

Menu contextuel dossier : icône sélectionnée à gauche et nom dessous ; actions Ouvrir/Modifier à droite ; fond flouté. Un premier tap déplace parfois le focus, le second active.

Édition dossier : nom, images, Smart folder settings, lancement écran du bas (off), jingle Aucun, suppression. Images : onglets Icône/Bannière/Logo, LB/RB, valider Y ; sources à gauche (intégré, SteamGridDB, fichier), aperçu et suppression à droite, résultats dessous. Annulation par retour, aucun choix enregistré. Smart folders : Manuel, Favoris, Random, Jeux Android, Players, Plateforme/Console, Genres, Regex.

Tiroir applis : grille verticale de cinq colonnes, noms sous les icônes ; applis épinglées en premier séparées par une ligne, index alphabétique à droite, recherche en haut, retour. Hero en haut remplacé par icône et nom de l’app sélectionnée.

Pods : petite palette horizontale sur grille floutée, cinq outils (bloc/pixel, clavier, feuille, chrono, image). Pas encore examinés en détail.

Panneau rapide en haut : capsule heure/WiFi/batterie ; ouverture d’un panneau droit avec WiFi/Bluetooth/ne pas déranger/écrans/paramètres Android, luminosité et notifications. Les paramètres du lanceur sont dans le menu global, pas via cet engrenage Android.

## Réglages du lanceur
Ils s’ouvrent en haut ; en bas une page décorative Cocoon Version 3.12. Deux colonnes : catégories à gauche, réglages à droite. Header retour/accueil, fil d’Ariane dans les sous-pages, reset et validation en haut à droite. Listes défilantes, coins lumineux, flèches haut/bas indiquant le contenu hors écran.

Personnalisation : thème, accent rose/violet actuel, matériau Solid actuel (Glass propose sous-page blur/refraction/rim), icônes de statut Colored, curseur Corners (Animated), épaisseur 100%, fonds, bannières, audio.
Fonds : Principal 1920x1080 vidéo avec icônes flottantes ; Externe 1240x1080 vidéo noire pointillée ; sélection indépendante et reset par écran, performance Équilibré 30 FPS. Ne pas supprimer la personnalisation du BG dans Eclosia.
Bannières : fond Full Screen (alternatives Vignette/None), dégradé None, logo jeu 58%, dossier 54%, animations des deux Float, aperçu All folders.

Grid & layout : Grid settings, style icônes, style dock, animations, écran d’activité ; dossiers plein écran on.
Grille : labels une ligne on, one-row view Plain row, scrolling navigation on, scroll smaller-screen pages on, lignes 3, colonnes 4 ; reset disposition et export debug présents mais non actionnés.
Icônes : taille 100%, sélection 100%, arrondi 13%, transparence fond 100%, pack Par défaut, afficher fond on, pause icônes animées off.
Dock : Circle, cinq applis épinglées, masquer fond off, dock en haut off, autohide off.
Animations : transition logos Reverse zoom, bannières Fade, menus Default, vitesses logos/bannières 50%.

Bibliothèque : plateformes, rescan, scrapeur, jingles, suivi sessions, backup/restauration. Scrapeur : toutes plateformes, Tout forcer, US-EN, remplacer champs protégés off. Métadonnées activées, toutes : ordre HowLongToBeat/LaunchBox/ScreenScraper/IGDB. Médias activés, tous : SteamGridDB/ScreenScraper/LaunchBox/IGDB. Ne pas déclencher ni effacer.
Intégrations : SteamGridDB configuré, ScreenScraper connecté, RA connecté ; accès notifications off, barre conversations on, Discord presence on. Aucun secret consulté/copier.
Système : Français, enhanced device access on, désactiver animations off, smart folders on, écran seul off, inverser rôles off, docking Automatic, prompts Handheld, swap A/B off, swap X/Y off, splash on, logs off.

## À finir
Thème et audio ; écran d’activité ; plateforme et launch options ; menus jeu/fiche et édition métadonnées ; recherche/tri/presets/grille édition ; widgets Pods ; variantes de listes/dialogues ; fonds animés/transition mesurés. Reproduire les surfaces Eclosia avec ses propres composants et conserver RomM/Peanuts et fiche en haut selon demande.

## Bugs Eclosia confirmés
Logcat physique : IllegalStateException BOX_SPINE has no artwork picker tab (trois occurrences). Six onglets ajoutés en a05 mais trois mappings UI incomplets (label, revert, file browser). Correctif a06 préparé.
ScreenScraper : vérification utilisait jeuRecherche.php ; remplacée par ssuserInfos.php et présence ssuser.id contrôlée. Compte réel encore non testé.
