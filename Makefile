.PHONY: build run up

build:
	mvn -B -ntp verify

run:
	mvn spring-boot:run

up:
	docker compose up --build -d
