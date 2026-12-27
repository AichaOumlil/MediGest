-- Module Patients : à exécuter APRÈS sql/database.sql (phpMyAdmin > Importer). Peut être relancé sans risque.
USE medigest;

-- Comptes de connexion (mot de passe hashé en SHA-256)
CREATE TABLE IF NOT EXISTS utilisateur (
  id INT AUTO_INCREMENT PRIMARY KEY,
  identifiant VARCHAR(50) NOT NULL UNIQUE,
  mot_de_passe VARCHAR(255) NOT NULL,
  role ENUM('ADMINISTRATEUR','SECRETAIRE') NOT NULL
) ENGINE=InnoDB;

INSERT IGNORE INTO utilisateur (identifiant, mot_de_passe, role) VALUES
  ('admin',      SHA2('admin123', 256),  'ADMINISTRATEUR'),
  ('secretaire', SHA2('secret123', 256), 'SECRETAIRE');

-- Intégrité : un patient ayant des rendez-vous ne peut pas être supprimé
-- (avant : ON DELETE CASCADE supprimait aussi ses rendez-vous en silence)
ALTER TABLE rendez_vous DROP FOREIGN KEY fk_rdv_patient;
ALTER TABLE rendez_vous
  ADD CONSTRAINT fk_rdv_patient FOREIGN KEY (patient_id) REFERENCES patient(id)
      ON DELETE RESTRICT ON UPDATE CASCADE;
