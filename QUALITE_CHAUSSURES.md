# StyleLens : photos originales et classification des chaussures

Les cartes peuvent charger les photos originales du jeu **Fashion Product Images** de Kaggle. La miniature locale reste disponible si la source n’est pas accessible. Les photos de petite taille ne sont pas agrandies et les uploads ne sont jamais envoyés à Kaggle. Certaines références n’ont pas de photo haute résolution, même à la source.

Le profil étendu peut activer le classement **chaussures habillées / baskets de sport / baskets de ville**. La couche ridge réutilise les 384 dimensions visuelles de DINOv2, sans changer l’index pgvector. Elle est entraînée sur les 585 chaussures fermées du catalogue. Sur une photo, elle remplace le bonus de type uniquement si la famille fermée et la prédiction ont assez de preuves, si l’article proposé existe parmi les vingt premiers candidats éligibles et si aucun type n’est imposé. Les filtres SQL de couleur, type et rayon restent inchangés.

| Premier résultat du bon type | Avant | Après |
| --- | ---: | ---: |
| Chaussures habillées | 19/20 | 19/20 |
| Baskets de sport | 42/50 | 45/50 |
| Baskets de ville | 30/50 | 32/50 |
| Total chaussures fermées | 91/120 | 96/120 |

Seuils choisis sur l’ancienne série de 600 photos, puis vérifiés sur les 120 chaussures fermées de la série de 800. Sur ces 800, 703 → 708 bons types au rang 1 ; ce n’est pas une deuxième validation indépendante. Les mesures concernent les étiquettes du jeu de données, pas les références exactes ni toutes les photos prises au téléphone.

Le profil est opt-in. Dans Docker Compose, passer l’argument de build `VITE_CATALOG_HD=true` au frontend et la variable `STYLELENS_SHOE_STYLE_ENABLED=true` à l’API catalogue du **catalogue étendu** uniquement. Le mode compact et les autres catalogues ne nécessitent pas ces options.
