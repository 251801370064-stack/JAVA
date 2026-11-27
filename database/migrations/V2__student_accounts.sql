USE library_management;

DROP PROCEDURE IF EXISTS ensure_library_column;
DELIMITER $$
CREATE PROCEDURE ensure_library_column(
    IN table_name_value VARCHAR(64),
    IN column_name_value VARCHAR(64),
    IN definition_value TEXT
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = table_name_value
          AND COLUMN_NAME = column_name_value
    ) THEN
        SET @library_ddl = CONCAT(
            'ALTER TABLE `', table_name_value,
            '` ADD COLUMN `', column_name_value, '` ', definition_value
        );
        PREPARE library_statement FROM @library_ddl;
        EXECUTE library_statement;
        DEALLOCATE PREPARE library_statement;
    END IF;
END$$
DELIMITER ;

CALL ensure_library_column('students', 'gender', 'VARCHAR(30) NULL');
CALL ensure_library_column('students', 'password_hash', 'VARCHAR(100) NULL');
CALL ensure_library_column('students', 'role', 'VARCHAR(20) NOT NULL DEFAULT ''STUDENT''');
CALL ensure_library_column('students', 'account_status', 'VARCHAR(20) NOT NULL DEFAULT ''ACTIVE''');
CALL ensure_library_column('students', 'reset_token_hash', 'CHAR(64) NULL');
CALL ensure_library_column('students', 'reset_token_expires_at', 'DATETIME NULL');
CALL ensure_library_column('books', 'cover_image_url', 'VARCHAR(1000) NULL');

DROP PROCEDURE ensure_library_column;
