package io.mosip.pms.common.config;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanInstantiationException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaDialect;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.JpaVendorAdapter;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaDialect;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import io.mosip.kernel.core.dataaccess.spi.config.BaseDaoConfig;
import io.mosip.kernel.dataaccess.hibernate.constant.HibernatePersistenceConstant;
import io.mosip.kernel.dataaccess.hibernate.repository.impl.HibernateRepositoryImpl;

/**
 * Persistence beans of the <code>mosip_pms</code> database, shared by partner-management-service
 * and policy-management-service.
 *
 * <p>
 * Based on kernel's {@code io.mosip.kernel.dataaccess.hibernate.config.HibernateDaoConfig}: the same bean names
 * ({@code dataSource}, {@code entityManagerFactory}, {@code jpaVendorAdapter}, {@code jpaDialect},
 * {@code transactionManager}), the same property keys ({@code javax.persistence.jdbc.*},
 * {@code hikari.*}, {@code hibernate.*}), the same defaults and the same interceptor handling, so
 * existing configuration keeps working unchanged.
 * </p>
 *
 * <p>
 * The only difference is what is scanned. Kernel's class declares
 * {@code @EnableJpaRepositories("io.mosip.*")} and {@code setPackagesToScan("io.mosip.*")}, which
 * also reaches the JPA repositories and entities bundled in kernel-core (e.g. the kernel id
 * generators, {@code io.mosip.kernel.idgenerator.*}); two of them clash with PMS by name: the
 * {@code partnerRepository} bean and the {@code Partner} entity. This class scans
 * {@link #PMS_PACKAGE} only, i.e. PMS's own repositories and entities.
 * </p>
 *
 * <p>
 * Abstract and not a {@code @Configuration} itself, so the component scan of {@code io.mosip.pms.*}
 * does not register it: each service declares one {@code @Configuration} subclass. Spring reads
 * {@code @EnableTransactionManagement} and {@code @EnableJpaRepositories} from this superclass of
 * that configuration class.
 * </p>
 */
@EnableTransactionManagement
@EnableJpaRepositories(entityManagerFactoryRef = "entityManagerFactory", basePackages = PmsHibernateDaoConfig.PMS_PACKAGE,
		repositoryBaseClass = HibernateRepositoryImpl.class)
public abstract class PmsHibernateDaoConfig implements BaseDaoConfig {

	/** Package of PMS's own repositories and entities. */
	public static final String PMS_PACKAGE = "io.mosip.pms";

	private static final Logger LOGGER = LoggerFactory.getLogger(PmsHibernateDaoConfig.class);

	@Autowired
	private Environment environment;

	@Value("${hikari.maximumPoolSize:25}")
	private int maximumPoolSize;

	@Value("${hikari.validationTimeout:3000}")
	private int validationTimeout;

	@Value("${hikari.connectionTimeout:60000}")
	private int connectionTimeout;

	@Value("${hikari.idleTimeout:200000}")
	private int idleTimeout;

	@Value("${hikari.minimumIdle:0}")
	private int minimumIdle;

	/**
	 * HikariCP data source built from the {@code javax.persistence.jdbc.*} and {@code hikari.*}
	 * properties.
	 */
	@Override
	@Bean
	public DataSource dataSource() {
		HikariConfig hikariConfig = new HikariConfig();
		hikariConfig.setDriverClassName(environment.getProperty(HibernatePersistenceConstant.JDBC_DRIVER));
		hikariConfig.setJdbcUrl(environment.getProperty(HibernatePersistenceConstant.JDBC_URL));
		hikariConfig.setUsername(environment.getProperty(HibernatePersistenceConstant.JDBC_USER));
		hikariConfig.setPassword(environment.getProperty(HibernatePersistenceConstant.JDBC_PASS));
		if (environment.containsProperty(HibernatePersistenceConstant.JDBC_SCHEMA)) {
			hikariConfig.setSchema(environment.getProperty(HibernatePersistenceConstant.JDBC_SCHEMA));
		}
		hikariConfig.setMaximumPoolSize(maximumPoolSize);
		hikariConfig.setValidationTimeout(validationTimeout);
		hikariConfig.setConnectionTimeout(connectionTimeout);
		hikariConfig.setIdleTimeout(idleTimeout);
		hikariConfig.setMinimumIdle(minimumIdle);
		return new HikariDataSource(hikariConfig);
	}

	/**
	 * Entity manager factory for PMS's entities ({@link #PMS_PACKAGE}); kernel's class scanned
	 * {@code io.mosip.*}.
	 */
	@Override
	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory() {
		LocalContainerEntityManagerFactoryBean entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
		entityManagerFactory.setDataSource(dataSource());
		entityManagerFactory.setPackagesToScan(PMS_PACKAGE);
		entityManagerFactory.setPersistenceUnitName(HibernatePersistenceConstant.HIBERNATE);
		entityManagerFactory.setJpaPropertyMap(jpaProperties());
		entityManagerFactory.setJpaVendorAdapter(jpaVendorAdapter());
		entityManagerFactory.setJpaDialect(jpaDialect());
		return entityManagerFactory;
	}

	@Override
	@Bean
	public JpaVendorAdapter jpaVendorAdapter() {
		HibernateJpaVendorAdapter vendorAdapter = new HibernateJpaVendorAdapter();
		vendorAdapter.setGenerateDdl(true);
		vendorAdapter.setShowSql(true);
		return vendorAdapter;
	}

	@Override
	@Bean
	public JpaDialect jpaDialect() {
		return new HibernateJpaDialect();
	}

	@Override
	@Bean
	public PlatformTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory entityManagerFactory) {
		JpaTransactionManager jpaTransactionManager = new JpaTransactionManager(entityManagerFactory);
		jpaTransactionManager.setDataSource(dataSource());
		jpaTransactionManager.setJpaDialect(jpaDialect());
		return jpaTransactionManager;
	}

	/**
	 * Hibernate properties from the environment, with the same keys and defaults as kernel's
	 * {@code HibernateDaoConfig}.
	 */
	@Override
	public Map<String, Object> jpaProperties() {
		HashMap<String, Object> jpaProperties = new HashMap<>();
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_HBM2DDL_AUTO,
				HibernatePersistenceConstant.UPDATE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_DIALECT,
				HibernatePersistenceConstant.MY_SQL5_DIALECT);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_SHOW_SQL, HibernatePersistenceConstant.TRUE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_FORMAT_SQL,
				HibernatePersistenceConstant.TRUE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_CONNECTION_CHAR_SET,
				HibernatePersistenceConstant.UTF8);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_CACHE_USE_SECOND_LEVEL_CACHE,
				HibernatePersistenceConstant.FALSE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_CACHE_USE_QUERY_CACHE,
				HibernatePersistenceConstant.FALSE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_CACHE_USE_STRUCTURED_ENTRIES,
				HibernatePersistenceConstant.FALSE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_GENERATE_STATISTICS,
				HibernatePersistenceConstant.FALSE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_NON_CONTEXTUAL_CREATION,
				HibernatePersistenceConstant.FALSE);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_CURRENT_SESSION_CONTEXT,
				HibernatePersistenceConstant.JTA);
		getProperty(jpaProperties, HibernatePersistenceConstant.HIBERNATE_EJB_INTERCEPTOR,
				HibernatePersistenceConstant.EMPTY_INTERCEPTOR);
		return jpaProperties;
	}

	/**
	 * Puts the property's configured value, or the default, into the map. For
	 * {@code hibernate.ejb.interceptor} the configured value is a class name, which is
	 * instantiated; nothing is put when it is not configured.
	 */
	private HashMap<String, Object> getProperty(HashMap<String, Object> jpaProperties, String property,
			String defaultValue) {
		if (property.equals(HibernatePersistenceConstant.HIBERNATE_EJB_INTERCEPTOR)) {
			try {
				if (environment.containsProperty(property)) {
					jpaProperties.put(property,
							BeanUtils.instantiateClass(Class.forName(environment.getProperty(property))));
				}
			} catch (BeanInstantiationException | ClassNotFoundException e) {
				LOGGER.error("Error while configuring Interceptor.");
			}
		} else {
			jpaProperties.put(property,
					environment.containsProperty(property) ? environment.getProperty(property) : defaultValue);
		}
		return jpaProperties;
	}
}
