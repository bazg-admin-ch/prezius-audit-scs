# prezius-audit-scs

Prezius Audit coordinates business-partner audits in the Swiss Federal Office for Customs and Border Security's precious-metal control system. It supports staff and business partners through audit scheduling, document exchange and case progress.

## Features

- Create, start, close and cancel audit cases.
- Propose, accept and confirm audit dates.
- Request and review documents and display audit progress.

## Build and usage

Use Java 25, Maven and Node.js 22 with npm. Run `mvn verify` from the repository root to build and test the modules. The Angular application is in `prezius-audit-scs-ui`; its `package.json` provides build, test and development-server commands.

Builds require access to the configured artifact repositories. Configure database, messaging, authentication and connected business-partner and document services before starting the executable backend JAR. The published source does not include a complete deployment environment or audit records.

## Local development

Configure the database, Kafka, schema registry, OAuth mock server and connected services expected by [`application-local.yml`](prezius-audit-scs-web/src/main/resources/application-local.yml). From the repository root, build the reactor and start the backend with the local settings and the business-partner mock:

```bash
mvn install
mvn -pl prezius-audit-scs-web spring-boot:run -Dspring-boot.run.profiles=local,datahub-mock
```

The backend runs at `http://localhost:8065/prezius-audit`. For live frontend changes, run `npm start` in `prezius-audit-scs-ui`; the development server runs at `http://localhost:4265`. The `datahub-mock` profile replaces business-partner lookup only; it does not provision infrastructure or replace Kafka notification delivery.

### Link configuration

Configure these properties for the services available in your environment. The URLs below are examples, not a supplied deployment; preserve the indicated context paths.

| Property | Purpose and example |
| --- | --- |
| `prezius-urls.input-service-root-url` | Document links; include the Input context path, for example `http://localhost:4205/prezius-input/`. |
| `adapter.chartera-output.ui-base-url` | Report frontend base URL without `/output`, for example `https://reports.example.org`. The URL must be absolute HTTP(S), without credentials, query or fragment. |
| `prezius-urls.audit-service-root-url` | Audit frontend root, for example `http://localhost:4265/prezius-audit`. Notifications append `/views/audit-case`. |

Report links open `/output/view/dossiergroup?correlationId={audit.id}`. The report publisher must use the technical audit UUID as the group correlation identifier, not the displayed audit number.

### Notifications and reminders

Scheduling notification translations are in `prezius-audit-scs-web/src/main/resources/adapter/out/kafka/notification/notifications_{de,fr,it,en}.properties`. Retain the accompanying `notifications.properties` base bundle so that the configured message source is available.

Audit date reminders use a ShedLock-protected scheduler configured through `adapter.scheduled-jobs.send-audit-date-reminder-cron-expression`. The scheduler is disabled under the `test` profile.

## Contributions

This repository is published for transparency. We do not accept contributions from the public. See [CONTRIBUTING.md](CONTRIBUTING.md) for the contribution policy.

## License

Licensed under the [Apache License 2.0](LICENSE).
See [third-party licenses](THIRD-PARTY-LICENSES.md) for dependency notices.
