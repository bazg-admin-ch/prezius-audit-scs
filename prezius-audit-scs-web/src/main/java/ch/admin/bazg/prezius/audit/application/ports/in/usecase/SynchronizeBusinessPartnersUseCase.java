package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

public interface SynchronizeBusinessPartnersUseCase {

    void synchronizeAll();

    void synchronizeOne(String businessPartnerId);
}
