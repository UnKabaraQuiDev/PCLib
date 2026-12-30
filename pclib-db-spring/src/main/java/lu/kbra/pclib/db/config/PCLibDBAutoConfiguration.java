package lu.kbra.pclib.db.config;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

import com.fasterxml.jackson.databind.ObjectMapper;

import lu.kbra.pclib.db.config.provider.SpringDbmsProviders;
import lu.kbra.pclib.db.dbms.DbmsProvider;
import lu.kbra.pclib.db.registrar.ConnectorBeanRegistrar;
import lu.kbra.pclib.db.type.factory.SpringColumnTypeRegistry;
import lu.kbra.pclib.db.type.returns.cached.MonoReturnTypeMapper;
import lu.kbra.pclib.db.type.returns.streaming.SFluxReturnTypeMapper;
import lu.kbra.pclib.db.validation.ConstraintCreator;
import lu.kbra.pclib.db.validation.TableValidatorFactory;

import jakarta.validation.Validator;

@AutoConfiguration(after = PCLibDBRegistrarAutoConfiguration.class)
@ConditionalOnProperty(prefix = "pclib.db", name = "enabled", havingValue = "true", matchIfMissing = true)
@ComponentScan(basePackageClasses = { MonoReturnTypeMapper.class, SFluxReturnTypeMapper.class })
@Import(ConnectorBeanRegistrar.class)
public class PCLibDBAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean
	PCLibDBProperties pclibDBProperties(final Environment environment) {
		return PCLibDBProperties.bind(environment);
	}

	@Bean
	@ConditionalOnMissingBean
	SpringDbmsProviders springDbmsProviders(final ObjectProvider<DbmsProvider> providers) {
		return new SpringDbmsProviders(providers.stream().toList());
	}

	@Bean
	@ConditionalOnMissingBean
	SpringColumnTypeRegistry springColumnTypeRegistry(final ObjectMapper objectMapper) {
		return new SpringColumnTypeRegistry(objectMapper);
	}

	@Bean
	@ConditionalOnClass(Validator.class)
	@ConditionalOnMissingBean
	TableValidatorFactory defaultTableValidatorFactory(final List<ConstraintCreator> ccs) {
		return new TableValidatorFactory(ccs);
	}

}
