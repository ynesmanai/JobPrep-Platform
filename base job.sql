-- ============================================================
--  JobPrep Platform — Schéma complet (version finale)
--  Nouveautés : rôle utilisateur (etudiant/recruteur),
--               offres enrichies (recruteur_id, localisation,
--               type_contrat, salaire)
-- ============================================================

CREATE DATABASE IF NOT EXISTS jobprep_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE jobprep_db;

-- ── Utilisateurs ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    nom         VARCHAR(100)  NOT NULL,
    prenom      VARCHAR(100)  NOT NULL,
    email       VARCHAR(150)  UNIQUE NOT NULL,
    mot_de_passe VARCHAR(255) NOT NULL,
    formation   VARCHAR(200),
    titre       VARCHAR(200),
    bio         TEXT,
    competences TEXT,
    photo_path  VARCHAR(500),
    role        ENUM('etudiant','recruteur') NOT NULL DEFAULT 'etudiant',
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ── CV ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS cv (
    id               INT PRIMARY KEY AUTO_INCREMENT,
    user_id          INT NOT NULL,
    titre            VARCHAR(200),
    template         VARCHAR(50)  DEFAULT 'moderne',
    resume_objectif  TEXT,
    lien_github      VARCHAR(300),
    lien_portfolio   VARCHAR(300),
    lien_linkedin    VARCHAR(300),
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ── Compétences CV ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS cv_competences (
    id         INT PRIMARY KEY AUTO_INCREMENT,
    cv_id      INT NOT NULL,
    competence VARCHAR(150) NOT NULL,
    niveau     INT DEFAULT 3,
    FOREIGN KEY (cv_id) REFERENCES cv(id) ON DELETE CASCADE
);

-- ── Langues CV ───────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS cv_langues (
    id      INT PRIMARY KEY AUTO_INCREMENT,
    cv_id   INT NOT NULL,
    langue  VARCHAR(100) NOT NULL,
    niveau  VARCHAR(100),
    FOREIGN KEY (cv_id) REFERENCES cv(id) ON DELETE CASCADE
);

-- ── Expériences (liées à l'utilisateur) ─────────────────────
CREATE TABLE IF NOT EXISTS experiences (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    user_id     INT NOT NULL,
    poste       VARCHAR(200) NOT NULL,
    entreprise  VARCHAR(200),
    date_debut  VARCHAR(20),
    date_fin    VARCHAR(20),
    description TEXT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ── Formations (liées à l'utilisateur) ──────────────────────
CREATE TABLE IF NOT EXISTS formations (
    id              INT PRIMARY KEY AUTO_INCREMENT,
    user_id         INT NOT NULL,
    diplome         VARCHAR(200) NOT NULL,
    etablissement   VARCHAR(200),
    annee_debut     INT,
    annee_fin       INT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ── Certifications ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS certifications (
    id          INT PRIMARY KEY AUTO_INCREMENT,
    user_id     INT NOT NULL,
    nom         VARCHAR(200) NOT NULL,
    organisme   VARCHAR(200),
    annee       INT,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ── Offres d'emploi ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS offres (
    id                    INT PRIMARY KEY AUTO_INCREMENT,
    recruteur_id          INT,                          -- NULL si offre système
    titre                 VARCHAR(200) NOT NULL,
    entreprise            VARCHAR(200),
    localisation          VARCHAR(200),
    type_contrat          ENUM('CDI','CDD','Stage','Alternance','Freelance','Autre') DEFAULT 'Stage',
    description           TEXT,
    competences_requises  TEXT,
    salaire               VARCHAR(100),
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (recruteur_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ── Association CV ↔ Offres ──────────────────────────────────
CREATE TABLE IF NOT EXISTS cv_offres (
    cv_id    INT,
    offre_id INT,
    PRIMARY KEY (cv_id, offre_id),
    FOREIGN KEY (cv_id)    REFERENCES cv(id)     ON DELETE CASCADE,
    FOREIGN KEY (offre_id) REFERENCES offres(id) ON DELETE CASCADE
);

-- ── Données de démonstration ─────────────────────────────────
INSERT INTO users (nom, prenom, email, mot_de_passe, formation, titre, bio, competences, role)
VALUES
('Demo', 'Etudiant', 'etudiant@demo.com', 'password', 'Master Informatique',
 'Développeur Full-Stack', 'Passionné par le développement web et mobile.',
 'Java,JavaScript,Python,SQL,Git', 'etudiant'),
('Demo', 'Recruteur', 'recruteur@demo.com', 'password', 'ABC Tech',
 'Responsable RH', 'Nous recrutons les meilleurs talents tech.',
 NULL, 'recruteur');

INSERT INTO offres (recruteur_id, titre, entreprise, localisation, type_contrat, description, competences_requises, salaire)
VALUES
(2, 'Développeur Java Spring Boot', 'ABC Tech', 'Tunis, Tunisie', 'Stage',
 'Rejoignez notre équipe pour développer des APIs RESTful robustes avec Spring Boot.',
 'Java,Spring Boot,MySQL,REST API', '600 DT/mois'),
(2, 'Développeur Full-Stack React/Node', 'ABC Tech', 'Remote', 'CDI',
 'Nous cherchons un développeur full-stack pour nos produits SaaS.',
 'React,Node.js,TypeScript,PostgreSQL', '2500–3500 DT/mois'),
(NULL, 'Data Scientist Junior', 'DataCorp', 'Sfax, Tunisie', 'Alternance',
 'Participez à l\'analyse de données massives et au déploiement de modèles ML.',
 'Python,Machine Learning,Pandas,SQL', '700 DT/mois');
ALTER TABLE users ADD COLUMN entreprise VARCHAR(255) DEFAULT NULL;