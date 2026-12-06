
package com.ufop.salao_api.database;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Comparator;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DatabaseSeedRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseSeedRunner.class);

    private static final String SEED_PATH = "classpath*:database/seeds/*.sql";

    private final DataSource dataSource;

    public DatabaseSeedRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {

        Resource[] scripts = new PathMatchingResourcePatternResolver().getResources(SEED_PATH);
        Arrays.sort(scripts, Comparator.comparing(Resource::getFilename));

        if (scripts.length == 0) {
            throw new IllegalStateException("Nenhum script de carga inicial encontrado.");
        }

        try (Connection connection = dataSource.getConnection()) {

            connection.setAutoCommit(false);

            try {

                bloquearExecucaoConcorrente(connection);
                criarTabelaHistorico(connection);

                for (Resource script : scripts) {

                    String nome = script.getFilename();

                    if (jaExecutado(connection, nome)) {
                        logger.info("Seed já executado: {}", nome);
                        continue;
                    }

                    logger.info("Executando seed: {}", nome);

                    ScriptUtils.executeSqlScript(connection, new EncodedResource(script, StandardCharsets.UTF_8));
                    registrarExecucao(connection, nome);
                }

                connection.commit();
                logger.info("Inicialização dos dados concluída.");

            } 
            catch (Exception exception) {
                connection.rollback();
                logger.error("Falha na inicialização dos dados.", exception);
                throw exception;
            }
        }
    }

    private void bloquearExecucaoConcorrente(Connection connection) throws Exception {
        try (Statement statement =connection.createStatement()) {
            statement.execute("SELECT pg_advisory_xact_lock(730521001)");
        }
    }

    private void criarTabelaHistorico(Connection connection) throws Exception {

        String sql = """
            CREATE TABLE IF NOT EXISTS seed_history (
                script_name VARCHAR(255) PRIMARY KEY,
                executed_at TIMESTAMPTZ NOT NULL
                    DEFAULT CURRENT_TIMESTAMP
            )
            """;

        try (Statement statement = connection.createStatement()) {

            statement.execute(sql);
        }
    }

    private boolean jaExecutado(Connection connection, String nome) throws Exception {

        String sql = """
            SELECT EXISTS (
                SELECT 1
                FROM seed_history
                WHERE script_name = ?
            )
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nome);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }

    private void registrarExecucao(Connection connection, String nome) throws Exception {

        String sql = """
            INSERT INTO seed_history (script_name)
            VALUES (?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, nome);
            statement.executeUpdate();
        }
    }
}
