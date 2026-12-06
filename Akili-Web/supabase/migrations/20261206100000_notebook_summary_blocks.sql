-- Résumé du cours en blocs (étapes, définitions, rappels…), produit par le workflow Generate Notebook Details.
-- La colonne description garde un résumé en texte simple (anciens cours, aperçus, recherche).
-- Aucune information d'adaptation ici : la signature des skills est gardée par le backend (akili.generated_contents).
ALTER TABLE public.notebooks ADD COLUMN IF NOT EXISTS summary_blocks jsonb;
