package io.mosip.pms.policy.config;

import io.mosip.pms.common.config.PmsHibernateDaoConfig;
import org.springframework.context.annotation.Configuration;

/*
 * @author Kamesh Shekhar Prasad
 *
 */

/**
 * mosip_pms persistence of policy-management-service: the beans, property keys and defaults of kernel's
 * HibernateDaoConfig, scanning only PMS's own repositories and entities. Transaction management
 * and the JPA repository scan are declared on {@link PmsHibernateDaoConfig}.
 */
@Configuration
public class PolicyManagerDataSourceConfig extends PmsHibernateDaoConfig {
}
