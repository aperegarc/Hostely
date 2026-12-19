package com.platform.admin;

import com.platform.users.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;

/**
 * Demo pública (DEMO_SEED=true): al arrancar con la base vacía carga los negocios ficticios del simulador,
 * con los perfiles bar@hostely.test y distribuidor@hostely.test. Nunca toca una base con usuarios.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@ConditionalOnProperty(name = "app.demo.seed", havingValue = "true")
public class DemoSeed implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeed.class);

    private final DataSource dataSource;
    private final UserRepository userRepository;
    private final TransactionTemplate transaction;

    public DemoSeed(DataSource dataSource, UserRepository userRepository, PlatformTransactionManager transactionManager) {
        this.dataSource = dataSource;
        this.userRepository = userRepository;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Datos de demo no cargados: la base ya tiene usuarios.");
            return;
        }
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource("demo/seed.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        // Todo o nada: si una sentencia falla, la base queda vacía y el siguiente arranque lo reintenta.
        transaction.executeWithoutResult(status -> DatabasePopulatorUtils.execute(populator, dataSource));
        log.info("Datos de demo cargados: {} usuarios.", userRepository.count());
    }
}
