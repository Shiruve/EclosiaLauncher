# Validation a0.0.1-11

## Présentation

Les écrans AppScreen et SecondaryScreen correspondent à la base NeoStation importée (`33adeea64443df7b88f8eae9a4bacfed5ae3663c`). MainScreen ne fait qu’ajouter le raccordement des plateformes RomM autour de l’application standard. L’accueil EclosiaHome, EclosiaStage, leur état partagé, leur thème et leurs illustrations embarquées ont été retirés. Aucun fichier du pack Shiru/Cocoon du workspace n’a été modifié.

## Contrôles

- Analyse Flutter finale : aucune erreur ni avertissement.
- Format : 1220 fichiers Dart, aucun changement nécessaire au contrôle final.
- Régressions de release : 74 tests réussis, couvrant notamment les comptes RomM, téléchargements, fusion, Peanuts, écrans et versions.
- Régressions NeoStation et plateformes : 57 tests réussis pour les listes tactiles, compteurs, réutilisation des vues, navigation par sous-dossiers et plateformes distantes (certains tests recoupent le groupe précédent).
- Après le dernier ajustement de mise à jour réactive de la fiche : les six tests d’intégration de catalogue ont été repassés, tous réussis.

Les nouveaux tests vérifient l’ajout de plateformes connues sans duplication, la coexistence installé/distant, la pagination, le rejet d’une page d’un ancien compte, l’association manuelle d’un nup et la suppression d’une copie locale sans toucher la sauvegarde. La dernière vérifie aussi la réouverture du dossier : une ligne SQLite devenue obsolète ne transforme pas le fichier supprimé en jeu installé.

Les entrées distantes sont des modèles d’affichage temporaires ; elles ne sont pas insérées dans SQLite. Le contexte de compte est vérifié avant les actions. Les jeux sous forme de dossiers restent protégés contre la suppression depuis cette fiche.

## Limites

Aucune installation automatique ni validation visuelle sur Thor pendant cette livraison. Le test du serveur réel, des illustrations et des deux écrans reste à faire sur matériel. Les plateformes absentes du catalogue NeoStation et les vues globales/favoris/collections ne reçoivent pas de faux jeux distants. La suite complète héritée n’est pas annoncée verte ; voir le rapport a09 pour ses échecs sous Windows.

La pipeline contrôle le certificat Eclosia et le numéro Android 3000011 avant publication de l’a0.0.1-11. Après lancement du job, aucune surveillance du build n’est effectuée.
