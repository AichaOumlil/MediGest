# Module Patients + connexion

1. phpMyAdmin > Importer : `sql/database.sql` puis `sql/patients_module.sql`.
2. Lancer **`medigest/MediGestLauncher.java`** (Run As > Java Application) : écran de connexion
   (`admin` / `admin123`, `secretaire` / `secret123`) puis l'application complète.
   (`Launcher.java` lance toujours l'application sans connexion ni module Patients.)

Le code du module est isolé dans `medigest/patients/` et `resources/view/patients/` ; aucun fichier de l'espace
rendez-vous n'est modifié. `PatientsNav` s'accroche à la barre latérale existante par les `fx:id` des boutons.
