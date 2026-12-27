-- Module Médecins : à importer APRÈS database.sql et patients_module.sql
USE medigest;
CREATE TABLE IF NOT EXISTS medecin (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(80) NOT NULL,
  prenom VARCHAR(80) NOT NULL,
  specialite VARCHAR(80) NOT NULL,
  telephone VARCHAR(20) NULL
) ENGINE=InnoDB;

INSERT IGNORE INTO medecin (id, nom, prenom, specialite, telephone) VALUES
(1, 'Bennani', 'Karim', 'Médecine générale', '06 11 22 33 44'),
(2, 'Idrissi', 'Nadia', 'Cardiologie', '06 55 66 77 88');

ALTER TABLE rendez_vous ADD COLUMN IF NOT EXISTS medecin_id INT NULL;
ALTER TABLE rendez_vous DROP FOREIGN KEY IF EXISTS fk_rdv_medecin;
ALTER TABLE rendez_vous ADD CONSTRAINT fk_rdv_medecin
  FOREIGN KEY (medecin_id) REFERENCES medecin(id) ON DELETE RESTRICT;

-- les anciens RDV sont attribués au premier médecin
UPDATE rendez_vous SET medecin_id = 1 WHERE medecin_id IS NULL;
