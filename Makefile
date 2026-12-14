JAR := target/ourcar-shop-register-service-0.0.1-SNAPSHOT.jar
AUTH_TOOL := java -Dloader.main=com.ourcar.register.account.infrastructure.security.AuthTools -cp $(JAR) org.springframework.boot.loader.launch.PropertiesLauncher

.PHONY: auth-tools jwt-key password-hash

auth-tools:
	mvn -q -DskipTests package

jwt-key:
	@$(AUTH_TOOL) jwt-key

password-hash:
	@$(AUTH_TOOL) password-hash
