-- =====================================================================
--  Pi.Na MKT API  —  Script de criação do schema (MySQL 8+)
--  Gerado a partir das entidades JPA em src/main/java/.../entities
--
--  Observações:
--   * IDs são BIGINT AUTO_INCREMENT (entidades usam Long + IDENTITY).
--   * Tabelas em minúsculas, como as gera o Hibernate: no MySQL em Linux o nome
--     da tabela diferencia maiúsculas e minúsculas.
--   * `user` e `column` usam crase por serem nomes especiais no SQL.
--   * Booleans -> TINYINT(1) (1 = true, 0 = false).
--   * LocalDateTime -> DATETIME.  byte[] @Lob -> LONGBLOB.
--   * Ordem de criação respeita as dependências de chave estrangeira.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS pina
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE pina;

-- ---------------------------------------------------------------------
-- 1. ROLE
-- ---------------------------------------------------------------------
CREATE TABLE `role` (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50),
    access_key  VARCHAR(50),
    description VARCHAR(255),
    created_at  DATETIME,
    updated_at  DATETIME,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2. COMPANY
-- ---------------------------------------------------------------------
CREATE TABLE `company` (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    name               VARCHAR(100),
    slug               VARCHAR(100),
    is_active          TINYINT(1)   DEFAULT 1,
    google_calendar_id VARCHAR(255),
    created_at         DATETIME,
    updated_at         DATETIME,
    color              ENUM('GREEN','LIME','YELLOW','ORANGE','RED','PINK','PURPLE','BLUE','SKY','GRAY'), -- mesma paleta das tags
    description        VARCHAR(500),
    segment            VARCHAR(100),
    contact_name       VARCHAR(100),
    contact_email      VARCHAR(150),
    contact_phone      VARCHAR(20),
    website            VARCHAR(255),
    instagram          VARCHAR(100),
    linkedin           VARCHAR(255),
    logo_updated_at    DATETIME,       -- preenchido quando há logo em COMPANY_LOGO
    PRIMARY KEY (id),
    UNIQUE KEY uk_company_slug (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2.1 COMPANY_LOGO  (logo da empresa; tabela separada para listar empresas
--     sem carregar as imagens)
-- ---------------------------------------------------------------------
CREATE TABLE `company_logo` (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    file_data    LONGBLOB    NOT NULL,
    content_type VARCHAR(50),
    company_id   BIGINT,
    PRIMARY KEY (id),
    UNIQUE KEY uk_company_logo_company (company_id),
    CONSTRAINT fk_company_logo_company FOREIGN KEY (company_id) REFERENCES `company` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2.2 JOB_TITLE, SENIORITY e SECTOR  (cargos, senioridades e setores
--     mantidos pelo ADMIN; inativo não pode ser escolhido de novo)
-- ---------------------------------------------------------------------
CREATE TABLE `job_title` (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    is_active TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_title_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `seniority` (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    is_active TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_seniority_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `sector` (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    is_active TINYINT(1)   NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sector_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3. USER
-- ---------------------------------------------------------------------
CREATE TABLE `user` (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    name           VARCHAR(100),
    email          VARCHAR(150),
    password       VARCHAR(255),
    avatar_url     VARCHAR(500),
    photo_updated_at DATETIME,            -- preenchido quando há foto em USER_PHOTO
    is_active      TINYINT(1)   DEFAULT 1,
    created_at     DATETIME,
    updated_at     DATETIME,
    phone          VARCHAR(20),
    job_title_id   BIGINT,
    seniority_id   BIGINT,
    sector_id      BIGINT,                -- substitui o "department" do DER
    job_title      VARCHAR(255),          -- legado (texto livre): migrado para job_title_id ao subir o backend
    seniority      VARCHAR(255),          -- legado (texto livre): migrado para seniority_id ao subir o backend
    responsibility TEXT,
    bio            VARCHAR(500),
    linkedin       VARCHAR(255),
    role_id        BIGINT,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_email (email),
    CONSTRAINT fk_user_role      FOREIGN KEY (role_id)      REFERENCES `role` (id),
    CONSTRAINT fk_user_job_title FOREIGN KEY (job_title_id) REFERENCES `job_title` (id),
    CONSTRAINT fk_user_seniority FOREIGN KEY (seniority_id) REFERENCES `seniority` (id),
    CONSTRAINT fk_user_sector    FOREIGN KEY (sector_id)    REFERENCES `sector` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3.1 USER_PHOTO  (foto de perfil; tabela separada para listar usuários
--     sem carregar as imagens)
-- ---------------------------------------------------------------------
CREATE TABLE `user_photo` (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    file_data    LONGBLOB    NOT NULL,
    content_type VARCHAR(50),
    user_id      BIGINT,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_photo_user (user_id),
    CONSTRAINT fk_user_photo_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 4. BOARD
-- ---------------------------------------------------------------------
CREATE TABLE `board` (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    name             VARCHAR(100),
    description      VARCHAR(500),
    background_color VARCHAR(7),
    is_active        TINYINT(1)   DEFAULT 1,
    created_at       DATETIME,
    updated_at       DATETIME,
    company_id       BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_board_company FOREIGN KEY (company_id) REFERENCES `company` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 5. COLUMN
-- ---------------------------------------------------------------------
CREATE TABLE `column` (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(50),
    `position` INT,
    created_at DATETIME,
    updated_at DATETIME,
    board_id   BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_column_board FOREIGN KEY (board_id) REFERENCES `board` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 6. CARD
-- ---------------------------------------------------------------------
CREATE TABLE `card` (
    id                       BIGINT       NOT NULL AUTO_INCREMENT,
    title                    VARCHAR(255),
    description              TEXT,
    priority                 ENUM('LOW','MEDIUM','HIGH','CRITICAL'),
    `position`               INT,
    due_date                 DATETIME,
    is_active                TINYINT(1)   DEFAULT 1,
    completed                TINYINT(1)   DEFAULT 0,
    google_calendar_event_id VARCHAR(255),
    calendar_sync_pending    TINYINT(1)   DEFAULT 0, -- publicação na fila falhou; será reenviada
    created_at               DATETIME,
    updated_at               DATETIME,
    column_id                BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_card_column FOREIGN KEY (column_id) REFERENCES `column` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 7. ATTACHMENT
-- ---------------------------------------------------------------------
CREATE TABLE `attachment` (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    file_name      VARCHAR(255) NOT NULL,
    file_size      BIGINT,
    content_type   VARCHAR(100),
    file_data      LONGBLOB     NOT NULL,
    company_id     BIGINT       NOT NULL,
    uploaded_by_id BIGINT,
    created_at     DATETIME,
    PRIMARY KEY (id),
    CONSTRAINT fk_attachment_company FOREIGN KEY (company_id)     REFERENCES `company` (id),
    CONSTRAINT fk_attachment_user    FOREIGN KEY (uploaded_by_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 8. BOARD_USER  (N:N entre BOARD e USER)
-- ---------------------------------------------------------------------
CREATE TABLE `board_user` (
    board_id BIGINT NOT NULL,
    user_id  BIGINT NOT NULL,
    PRIMARY KEY (board_id, user_id),
    CONSTRAINT fk_board_user_board FOREIGN KEY (board_id) REFERENCES `board` (id),
    CONSTRAINT fk_board_user_user  FOREIGN KEY (user_id)  REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 9. USER_CARD  (N:N entre CARD e USER — usuários atribuídos ao card)
-- ---------------------------------------------------------------------
CREATE TABLE `user_card` (
    card_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (card_id, user_id),
    CONSTRAINT fk_user_card_card FOREIGN KEY (card_id) REFERENCES `card` (id),
    CONSTRAINT fk_user_card_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 10. TAG  (etiquetas personalizáveis; cada board tem a sua lista)
-- ---------------------------------------------------------------------
CREATE TABLE `tag` (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(30),
    color      ENUM('GREEN','LIME','YELLOW','ORANGE','RED','PINK','PURPLE','BLUE','SKY','GRAY'),
    created_at DATETIME,
    board_id   BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_tag_board FOREIGN KEY (board_id) REFERENCES `board` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 11. CARD_TAG  (N:N entre CARD e TAG — tags aplicadas ao card)
-- ---------------------------------------------------------------------
CREATE TABLE `card_tag` (
    card_id BIGINT NOT NULL,
    tag_id  BIGINT NOT NULL,
    PRIMARY KEY (card_id, tag_id),
    CONSTRAINT fk_card_tag_card FOREIGN KEY (card_id) REFERENCES `card` (id),
    CONSTRAINT fk_card_tag_tag  FOREIGN KEY (tag_id)  REFERENCES `tag` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 12. CARD_COMMENT  (comentários do card; edited_at só é preenchido quando o autor edita)
-- ---------------------------------------------------------------------
CREATE TABLE `card_comment` (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    content    TEXT,
    created_at DATETIME,
    updated_at DATETIME,
    edited_at  DATETIME,
    card_id    BIGINT,
    author_id  BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_comment_card   FOREIGN KEY (card_id)   REFERENCES `card` (id),
    CONSTRAINT fk_comment_author FOREIGN KEY (author_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 13. CARD_ACTIVITY  (histórico do card: criação, movimentação, conclusão,
--     responsáveis e tags; "detail" guarda o nome da coluna, pessoa ou tag)
-- ---------------------------------------------------------------------
CREATE TABLE `card_activity` (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    type       ENUM('CREATED','MOVED','COMPLETED','REOPENED','ASSIGNEE_ADDED','ASSIGNEE_REMOVED','TAG_ADDED','TAG_REMOVED'),
    detail     VARCHAR(255),
    created_at DATETIME,
    card_id    BIGINT,
    user_id    BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_activity_card FOREIGN KEY (card_id) REFERENCES `card` (id),
    CONSTRAINT fk_activity_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
-- (OPCIONAL) Dados iniciais.
-- O DataInitializer do backend já cria estes papéis e o admin no boot,
-- então só rode este bloco se quiser popular o banco manualmente.
-- A senha do admin abaixo é apenas placeholder; o backend grava o hash BCrypt.
-- =====================================================================
-- INSERT INTO `role` (name, access_key, description) VALUES
--     ('ADMIN',   'ROLE_ADMIN',   'Administrador do sistema'),
--     ('MANAGER', 'ROLE_MANAGER', 'Gestor de projetos'),
--     ('USER',    'ROLE_USER',    'Usuário padrão');
