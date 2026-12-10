# Démo locale : manteaux et filtre de couleur

La galerie précédente ne contenait aucun manteau. Sur la photo du manteau rouge (extraite de la capture de démonstration), « Même couleur » a renvoyé 48 articles de huit autres types. L’API peut maintenant sélectionner « Manteaux » avant d’appliquer la couleur. Une recherche retourne moins de résultats si le stock de références compatibles est insuffisant. Le type manuel reste prioritaire.

La démo locale ajoute 16 références, dont un manteau-cape rouge en laine du Hunt Museum. Il s’agit d’exemples visuels, pas d’articles à vendre. Le manteau-cape n’est pas la référence exacte du manteau ceinturé dans la photo originale.

- Photographie du manteau-cape : Hunt Museum et Inés Rivilla López, [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Red_Coat_in_Wool_designed_by_Sybil_Connolly_-_Full_Lenght_Front.jpg), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/).
- Autres références : détails de provenance et licence dans le manifeste local, à partir du [jeu Fashionpedia](https://fashionpedia.github.io/home/Fashionpedia_download.html). Les photos sont recadrées selon les annotations de l’article.
- Vérification hors ligne : 5 manteaux reconnus sur 7 masqués ; 0 faux positif sur 800 anciennes requêtes sans manteaux. Ce petit test ne constitue pas une mesure générale du modèle.

Aucun extrait de la photo de recherche de l’utilisateur n’est indexé ni publié.

## Activer dans une nouvelle installation

Préparer, démarrer et charger le [catalogue étendu](ACCURACY.md). Installer Pillow, puis exécuter **python demo/seed_coats.py**. Le premier lancement récupère uniquement les sources publiques ; aucun fichier image n’est publié dans le dépôt.

Ajouter **STYLELENS_COAT_PROFILE_ENABLED=true** à .env.expanded et reconstruire avec **docker compose --env-file .env.expanded -p stylelens-expanded up -d --build**. Les options **VITE_CATALOG_HD=true** et **STYLELENS_SHOE_STYLE_ENABLED=true** activent les photos originales et le classement des chaussures. Réserver les options de classement au profil DINOv2 étendu. Laisser le profil manteaux désactivé si le catalogue n’a pas été chargé.

Le manifeste demo/coat-catalogue.json liste les sources et licences. L’import préserve les articles existants.