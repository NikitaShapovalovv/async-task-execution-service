.PHONY: run logs stop
COMPOSE = docker compose

run: ##  infra + app
	$(COMPOSE) up -d --build

logs: ## logs for all services
	$(COMPOSE) logs -f

stop: ## Graceful shutdown of all services
	$(COMPOSE) stop
	$(COMPOSE) rm -f
