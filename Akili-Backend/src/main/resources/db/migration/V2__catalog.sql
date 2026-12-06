-- V2 — Catalogue pédagogique : classes, matières, programme de chaque classe.
-- Les données ci-dessous ne sont qu'un point de départ : tout est modifiable via /api/admin/catalog.

CREATE TABLE grades (
    code        varchar(20)  PRIMARY KEY CHECK (code ~ '^[a-z0-9-]+$'),
    label       varchar(60)  NOT NULL,
    cycle_label varchar(60)  NOT NULL,
    sort_order  integer      NOT NULL,
    active      boolean      NOT NULL DEFAULT true,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE subjects (
    code       varchar(40)  PRIMARY KEY CHECK (code ~ '^[a-z0-9-]+$'),
    label      varchar(80)  NOT NULL,
    icon       varchar(40)  NOT NULL CHECK (icon ~ '^[a-z0-9-]+$'),
    color      varchar(7)   NOT NULL CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),
    sort_order integer      NOT NULL,
    active     boolean      NOT NULL DEFAULT true,
    created_at timestamptz  NOT NULL DEFAULT now(),
    updated_at timestamptz  NOT NULL DEFAULT now()
);

-- Programme : quelles matières sont proposées dans quelle classe, dans quel ordre,
-- et lesquelles sont cochées par défaut pour un nouvel élève (les spécialités ne le sont pas).
CREATE TABLE grade_subjects (
    grade_code       varchar(20) NOT NULL REFERENCES grades (code) ON UPDATE CASCADE ON DELETE CASCADE,
    subject_code     varchar(40) NOT NULL REFERENCES subjects (code) ON UPDATE CASCADE ON DELETE CASCADE,
    sort_order       integer     NOT NULL,
    default_selected boolean     NOT NULL DEFAULT true,
    PRIMARY KEY (grade_code, subject_code)
);

CREATE INDEX idx_grade_subjects_subject ON grade_subjects (subject_code);

INSERT INTO grades (code, label, cycle_label, sort_order) VALUES
    ('6e',        '6e',        'Cycle 3', 10),
    ('5e',        '5e',        'Cycle 4', 20),
    ('4e',        '4e',        'Cycle 4', 30),
    ('3e',        '3e',        'Cycle 4', 40),
    ('2nde',      '2nde',      'Lycée',   50),
    ('1re',       '1re',       'Lycée',   60),
    ('terminale', 'Terminale', 'Lycée',   70);

INSERT INTO subjects (code, label, icon, color, sort_order) VALUES
    ('francais',                  'Français',                                         'book-open',     '#F0624F',  10),
    ('mathematiques',             'Mathématiques',                                    'pi',            '#8B5FBF',  20),
    ('histoire-geo',              'Histoire-Géo & EMC',                               'landmark',      '#D9A441',  30),
    ('lv1',                       'Langue vivante 1',                                 'globe',         '#1E9E6B',  40),
    ('lv2',                       'Langue vivante 2',                                 'languages',     '#E0A530',  50),
    ('svt',                       'SVT',                                              'leaf',          '#4CAF50',  60),
    ('physique-chimie',           'Physique-Chimie',                                  'atom',          '#2F5FA8',  70),
    ('sciences-technologie',      'Sciences et technologie',                          'microscope',    '#3E8E7E',  75),
    ('technologie',               'Technologie',                                      'settings',      '#E8622C',  80),
    ('enseignement-scientifique', 'Enseignement scientifique',                        'flask-conical', '#5B8C3A',  85),
    ('philosophie',               'Philosophie',                                      'brain',         '#7A5C99',  90),
    ('ses',                       'Sciences économiques et sociales',                 'trending-up',   '#C2563A', 100),
    ('snt',                       'Sciences numériques et technologie',               'monitor',       '#4A6FA5', 110),
    ('nsi',                       'Numérique et sciences informatiques',              'cpu',           '#34495E', 120),
    ('hggsp',                     'Histoire-géo, géopolitique et sciences politiques', 'scroll',        '#A0703A', 130),
    ('hlp',                       'Humanités, littérature et philosophie',            'feather',       '#B35C7D', 140),
    ('eps',                       'EPS',                                              'footprints',    '#14A6B5', 150),
    ('arts',                      'Enseignements artistiques',                        'palette',       '#D6407E', 160);

-- Collège
INSERT INTO grade_subjects (grade_code, subject_code, sort_order)
SELECT '6e', code, sort_order FROM subjects
WHERE code IN ('francais', 'mathematiques', 'histoire-geo', 'lv1', 'sciences-technologie', 'eps', 'arts');

INSERT INTO grade_subjects (grade_code, subject_code, sort_order)
SELECT g.code, s.code, s.sort_order
FROM (VALUES ('5e'), ('4e'), ('3e')) AS g (code)
CROSS JOIN subjects s
WHERE s.code IN ('francais', 'mathematiques', 'histoire-geo', 'lv1', 'lv2', 'svt', 'physique-chimie', 'technologie', 'eps', 'arts');

-- Lycée : tronc commun de 2nde
INSERT INTO grade_subjects (grade_code, subject_code, sort_order)
SELECT '2nde', code, sort_order FROM subjects
WHERE code IN ('francais', 'mathematiques', 'histoire-geo', 'lv1', 'lv2', 'svt', 'physique-chimie', 'ses', 'snt', 'eps');

-- 1re et Terminale : tronc commun coché par défaut...
INSERT INTO grade_subjects (grade_code, subject_code, sort_order)
SELECT '1re', code, sort_order FROM subjects
WHERE code IN ('francais', 'histoire-geo', 'lv1', 'lv2', 'enseignement-scientifique', 'eps');

INSERT INTO grade_subjects (grade_code, subject_code, sort_order)
SELECT 'terminale', code, sort_order FROM subjects
WHERE code IN ('philosophie', 'histoire-geo', 'lv1', 'lv2', 'enseignement-scientifique', 'eps');

-- ... et spécialités proposées mais à choisir par l'élève
INSERT INTO grade_subjects (grade_code, subject_code, sort_order, default_selected)
SELECT g.code, s.code, s.sort_order + 1000, false
FROM (VALUES ('1re'), ('terminale')) AS g (code)
CROSS JOIN subjects s
WHERE s.code IN ('mathematiques', 'physique-chimie', 'svt', 'ses', 'nsi', 'hggsp', 'hlp');
