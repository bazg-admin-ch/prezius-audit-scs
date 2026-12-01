package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class BusinessPartnersJpaAdapterIT extends ITBase {

    private static final String EXISTING_BP_ID = "1000131412";
    private static final String EXISTING_BP_NAME = "Partnerro di Businesso";

    private final BusinessPartnerRepository businessPartnerRepository;
    private final BusinessPartnersJpaAdapter adapterUnderTest;

    @BeforeEach
    void setUp() {
        businessPartnerRepository.save(BusinessPartnerGenerator.generate(
                bp -> bp.id(EXISTING_BP_ID).name(EXISTING_BP_NAME)));
    }

    @Test
    void getById_whenBpExists_thenReturnBusinessPartner() {
        assertThat(adapterUnderTest.getById(EXISTING_BP_ID))
                .get()
                .satisfies(businessPartner -> assertThat(businessPartner.getId()).isEqualTo(EXISTING_BP_ID));
    }

    @Test
    void getById_whenBpNotExists_thenReturnEmpty() {
        assertThat(adapterUnderTest.getById("not-existing-bp-id")).isEmpty();
    }

    @Test
    void store_whenCalledWithNewBp_thenBpStored() {
        final BusinessPartner newBusinessPartner = BusinessPartnerGenerator.generate(
                bp -> bp.id("1000182752"));

        adapterUnderTest.store(newBusinessPartner);

        assertThat(businessPartnerRepository.findById(newBusinessPartner.getId())).isNotEmpty();
    }

    @Test
    void storeAll_whenCalledWithNewBps_thenBpsStored() {
        final BusinessPartner newBusinessPartner1 = BusinessPartnerGenerator.generate(
                bp -> bp.id("1000714566"));
        final BusinessPartner newBusinessPartner2 = BusinessPartnerGenerator.generate(
                bp -> bp.id("1002573435"));

        adapterUnderTest.storeAll(List.of(newBusinessPartner1, newBusinessPartner2));

        assertThat(businessPartnerRepository.findById(newBusinessPartner1.getId())).isNotEmpty();
        assertThat(businessPartnerRepository.findById(newBusinessPartner2.getId())).isNotEmpty();
    }

    @Test
    void findAll_whenMultipleBusinessPartnersExist_thenReturnAll() {
        final BusinessPartner businessPartner1 = BusinessPartnerGenerator.generate(
                bp -> bp.id("1000000001").name("BP One"));
        final BusinessPartner businessPartner2 = BusinessPartnerGenerator.generate(
                bp -> bp.id("1000000002").name("BP Two"));
        businessPartnerRepository.save(businessPartner1);
        businessPartnerRepository.save(businessPartner2);

        final List<BusinessPartner> allPartners = adapterUnderTest.getAll();

        assertThat(allPartners).extracting("id").contains("1000000001", "1000000002");
        assertThat(allPartners.size()).isGreaterThanOrEqualTo(2);
    }
}
